package net.doge.playback.cache;

import net.doge.infra.log.LogUtil;
import net.doge.platform.SimplePath;

import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.Channels;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class PlaybackCache {
    private static final Map<Path, Integer> active = new HashMap<>();
    private static final Set<Path> invalid = new HashSet<>();
    private static final ExecutorService writer = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "LightMusic media cache");
        thread.setDaemon(true);
        return thread;
    });
    private static long generation;

    /**
     * 缓存路径在会话释放之前不能被淘汰或清理。
     */
    public static final class Lease implements AutoCloseable {
        public final Path path;
        private boolean released;

        private Lease(Path path) {
            this.path = path;
        }

        public void invalidate() {
            synchronized (PlaybackCache.class) {
                if (!released) invalid.add(path);
            }
        }

        @Override
        public void close() {
            synchronized (PlaybackCache.class) {
                if (released) return;
                released = true;
                active.computeIfPresent(path, (key, count) -> count == 1 ? null : count - 1);
                if (!active.containsKey(path) && invalid.remove(path)) {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException failure) {
                        invalid.add(path);
                        LogUtil.error("删除失效的媒体缓存失败", failure);
                    }
                }
            }
        }
    }

    public static synchronized Lease retain(Path file) {
        Path path;
        try {
            path = file.toRealPath();
        } catch (IOException unavailable) {
            return null;
        }
        active.merge(path, 1, Integer::sum);
        return new Lease(path);
    }

    public static synchronized Lease retainIfCached(Path file) {
        try {
            Path path = file.toRealPath();
            return path.startsWith(directory()) ? retain(path) : null;
        } catch (IOException unavailable) {
            return null;
        }
    }

    /**
     * 属于某首歌及其请求音质的完整媒体文件。
     */
    public static final class Entry {
        private final Path path;
        private final long limit, version;

        private Entry(Path path, long limit) {
            this.path = path;
            this.limit = limit;
            version = generation;
        }

        public Lease open() {
            synchronized (PlaybackCache.class) {
                if (invalid.contains(path) || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) return null;
                try {
                    Files.setLastModifiedTime(path, java.nio.file.attribute.FileTime.fromMillis(System.currentTimeMillis()));
                } catch (IOException ignored) {
                }
                return retain(path);
            }
        }

        // 只接收 GStreamer 已完整下载的文件，先打开句柄以便异步复制时会话可以正常结束
        public void store(Path downloaded) throws IOException {
            long size = Files.size(downloaded);
            if (size <= 0 || size > limit) return;
            InputStream input = Channels.newInputStream(Files.newByteChannel(downloaded, StandardOpenOption.READ));
            writer.execute(() -> {
                try (InputStream data = input) {
                    storeComplete(data, size);
                } catch (NoSuchFileException ignored) {
                    // 源管线已清理临时文件。
                } catch (IOException error) {
                    LogUtil.error("写入媒体缓存失败", error);
                }
            });
        }

        private void storeComplete(InputStream data, long size) throws IOException {
            Path temporary;
            Lease writing;
            synchronized (PlaybackCache.class) {
                if (version != generation || size <= 0 || size > limit || Files.exists(path)
                        || !trim(path.getParent(), limit - size)) return;
                temporary = Files.createTempFile(path.getParent(), "media-", ".part");
                writing = retain(temporary);
            }
            try {
                if (Files.copy(data, temporary, StandardCopyOption.REPLACE_EXISTING) != size) return;
                synchronized (PlaybackCache.class) {
                    if (version != generation || Files.exists(path)) return;
                    Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE);
                }
            } finally {
                synchronized (PlaybackCache.class) {
                    if (writing != null) writing.close();
                    Files.deleteIfExists(temporary);
                }
            }
        }
    }

    public static synchronized Entry media(String key, long limit) {
        if (key == null || limit <= 0) return null;
        try {
            Path root = directory();
            Path media = root.resolve("media");
            Files.createDirectories(media);
            if (!media.equals(media.toRealPath())) return null;
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            StringBuilder name = new StringBuilder();
            for (byte value : bytes)
                name.append(Character.forDigit((value & 0xff) >>> 4, 16)).append(Character.forDigit(value & 15, 16));
            return new Entry(media.resolve(name + ".media"), limit);
        } catch (IOException | NoSuchAlgorithmException failure) {
            LogUtil.error("读取媒体缓存目录失败", failure);
            return null;
        }
    }

    // 空间不足时优先淘汰最久未播放的完整媒体
    private static boolean trim(Path directory, long limit) throws IOException {
        Map<Path, BasicFileAttributes> entries = new HashMap<>();
        long bytes = 0;
        try (DirectoryStream<Path> list = Files.newDirectoryStream(directory, "*.media")) {
            for (Path file : list) {
                BasicFileAttributes attributes = Files.readAttributes(file, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
                if (!attributes.isRegularFile()) continue;
                entries.put(file, attributes);
                bytes += attributes.size();
            }
        }
        List<Path> oldest = new ArrayList<>(entries.keySet());
        oldest.sort(Comparator.comparing(file -> entries.get(file).lastModifiedTime()));
        for (Path file : oldest) {
            if (bytes <= limit) break;
            if (!active.containsKey(file) && Files.deleteIfExists(file)) bytes -= entries.get(file).size();
        }
        return bytes <= limit;
    }

    public static synchronized void trimMedia(long limit) throws IOException {
        generation++;
        Path media = directory().resolve("media");
        if (Files.isDirectory(media, LinkOption.NOFOLLOW_LINKS) && media.toRealPath().equals(media)) trim(media, limit);
    }

    // 确认配置指向专用缓存目录，避免清理时覆盖程序、资源或下载目录
    public static Path directory() throws IOException {
        Path directory = Paths.get(SimplePath.cachePath).toRealPath();
        Path appDirectory = Paths.get("").toRealPath();
        if (!Files.isDirectory(directory) || directory.getParent() == null || appDirectory.startsWith(directory))
            throw new IOException("无效的缓存目录 " + directory);

        String[] protectedPaths = {SimplePath.RESOURCE_PATH, SimplePath.DOWNLOAD_PATH,
                SimplePath.downloadMusicPath, SimplePath.downloadMvPath};
        for (String path : protectedPaths) {
            Path protectedDirectory = Paths.get(path).toAbsolutePath().normalize();
            if (Files.exists(protectedDirectory)) protectedDirectory = protectedDirectory.toRealPath();
            if (directory.startsWith(protectedDirectory) || protectedDirectory.startsWith(directory))
                throw new IOException("缓存目录与其他数据目录重合 " + directory);
        }
        return directory;
    }

    // 仅清理已确认的目录，保留缓存根目录和图片缓存目录
    public static synchronized boolean clear(Path confirmedDirectory) throws IOException {
        Path directory = directory();
        if (!directory.equals(confirmedDirectory)) throw new IOException("清理前缓存目录已更改");
        generation++;
        CacheCleaner cleaner = new CacheCleaner(directory);
        Files.walkFileTree(directory, cleaner);
        if (cleaner.error != null) LogUtil.error("未能清空缓存目录中的所有文件", cleaner.error);
        return cleaner.error == null;
    }

    // 复用手动清理的目录边界和占用检查，只移除达到容量上限所需的旧文件。
    public static synchronized void trimToLimit(Path confirmedDirectory, long limit) throws IOException {
        Path directory = directory();
        if (!directory.equals(confirmedDirectory)) throw new IOException("清理前缓存目录已更改");
        Map<Path, BasicFileAttributes> entries = new HashMap<>();
        CacheCleaner cleaner = new CacheCleaner(directory, entries);
        Files.walkFileTree(directory, cleaner);
        if (cleaner.error != null) throw cleaner.error;
        long bytes = entries.values().stream().mapToLong(BasicFileAttributes::size).sum();
        if (bytes <= limit) return;
        generation++;
        List<Path> oldest = new ArrayList<>(entries.keySet());
        oldest.sort(Comparator.comparing(path -> entries.get(path).lastModifiedTime()));
        for (Path file : oldest) {
            if (bytes <= limit) break;
            if (!active.containsKey(file) && Files.deleteIfExists(file)) bytes -= entries.get(file).size();
        }
    }

    private static final class CacheCleaner extends SimpleFileVisitor<Path> {
        private final Path directory;
        private final Path images;
        private IOException error;

        private final Map<Path, BasicFileAttributes> entries;

        private CacheCleaner(Path directory) {
            this(directory, null);
        }

        private CacheCleaner(Path directory, Map<Path, BasicFileAttributes> entries) {
            this.entries = entries;
            this.directory = directory;
            images = directory.resolve("img");
        }

        @Override
        public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attributes) {
            try {
                // Windows 目录联接可能被识别为目录，拒绝沿重定向路径继续遍历
                if (!dir.toRealPath().equals(dir)) {
                    visitFileFailed(dir, new IOException("缓存目录内存在重定向目录 " + dir));
                    return FileVisitResult.SKIP_SUBTREE;
                }
            } catch (IOException e) {
                visitFileFailed(dir, e);
                return FileVisitResult.SKIP_SUBTREE;
            }
            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
            if (attributes.isSymbolicLink())
                return visitFileFailed(file, new IOException("缓存目录内存在符号链接 " + file));
            if (entries != null) {
                if (attributes.isRegularFile()) entries.put(file, attributes);
            } else if (!active.containsKey(file)) delete(file);
            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult postVisitDirectory(Path dir, IOException exception) {
            if (exception != null) return visitFileFailed(dir, exception);
            if (entries == null && !dir.equals(directory) && !dir.equals(images)
                    && active.keySet().stream().noneMatch(file -> file.startsWith(dir))) delete(dir);
            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult visitFileFailed(Path file, IOException exception) {
            if (error == null && !(exception instanceof NoSuchFileException)) error = exception;
            return FileVisitResult.CONTINUE;
        }

        // 文件占用时继续清理其他文件，并报告未清完的结果
        private void delete(Path path) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException e) {
                visitFileFailed(path, e);
            }
        }
    }
}
