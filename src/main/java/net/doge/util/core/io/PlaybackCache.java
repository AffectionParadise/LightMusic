package net.doge.util.core.io;

import net.doge.constant.core.os.SimplePath;
import net.doge.util.core.log.LogUtil;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;

public final class PlaybackCache {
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
        CacheCleaner cleaner = new CacheCleaner(directory);
        Files.walkFileTree(directory, cleaner);
        if (cleaner.error != null) LogUtil.error("未能清空缓存目录中的所有文件", cleaner.error);
        return cleaner.error == null;
    }

    private static final class CacheCleaner extends SimpleFileVisitor<Path> {
        private final Path directory;
        private final Path images;
        private IOException error;

        private CacheCleaner(Path directory) {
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
            delete(file);
            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult postVisitDirectory(Path dir, IOException exception) {
            if (exception != null) return visitFileFailed(dir, exception);
            if (!dir.equals(directory) && !dir.equals(images)) delete(dir);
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
