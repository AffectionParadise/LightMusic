import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardCopyOption.*;

// 保留最近的本地打包结果。只识别 release.cmd 生成的时间目录，不访问 GitHub 和工具链。
final class ReleaseRetention {
    private static final Pattern ID = Pattern.compile("[0-9]{8}-[0-9]{6}-[0-9]{3}");

    // 设置为 0 时完全关闭旧版本清理，错误配置在开始打包前报告。
    static int limit(String value) {
        if (value == null || value.isBlank()) return 3;
        int limit = Integer.parseInt(value.strip());
        if (limit < 0) throw new IllegalArgumentException("LIGHTMUSIC_KEEP_RELEASES must be non-negative");
        return limit;
    }

    // 先发布经验证的完整目录，再原子替换 latest.txt。指针写入失败时不处理历史版本。
    static void finish(Path staging, String id, int keep) throws IOException {
        if (!ID.matcher(id).matches() || keep < 0) throw new IllegalArgumentException(id);
        Path root = staging.getParent();
        Path current = root.resolve(id);
        Files.move(staging, current);
        Path pointer = Files.createTempFile(root, ".latest-", ".tmp");
        try {
            Files.writeString(pointer, id + "\n");
            Files.move(pointer, root.resolve("latest.txt"), ATOMIC_MOVE, REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(pointer);
        }
        if (keep > 0) {
            try {
                if (root.toRealPath().equals(root.toAbsolutePath().normalize())) prune(root, id, keep);
                else System.err.println("Skipping cleanup of redirected release folder: " + root);
            } catch (IOException | UncheckedIOException e) {
                System.err.println("Skipping release cleanup: " + e.getMessage());
            }
        }
    }

    // 当前版本计入保留数。固定、未知、被使用或修改过的版本只跳过，不影响新包发布。
    private static void prune(Path root, String id, int keep) throws IOException {
        try (var children = Files.list(root)) {
            var earlier = children.filter(path -> {
                String name = path.getFileName().toString();
                return ID.matcher(name).matches() && name.compareTo(id) < 0
                        && Files.isDirectory(path, NOFOLLOW_LINKS);
            }).sorted(Comparator.reverseOrder()).toList();
            for (Path dir : earlier) {
                try {
                    if (Files.readAttributes(dir, BasicFileAttributes.class, NOFOLLOW_LINKS).isOther()
                            || Files.exists(dir.resolve(".keep"), NOFOLLOW_LINKS) || !shape(dir)) continue;
                    if (keep > 1) {
                        keep--;
                        continue;
                    }
                    var verified = new ArrayList<Path>();
                    if (!unchanged(dir, verified)) {
                        System.out.println("Keeping modified release: " + dir);
                        continue;
                    }
                    if (!Files.readString(root.resolve("latest.txt")).strip().equals(id)) return;
                    if (!shape(dir) || inUse(dir)) continue;
                    // 只处理逐项核验过的路径。核验后新出现的文件不会被递归清理。
                    for (Path path : verified.reversed()) Files.delete(path);
                    Files.delete(dir.resolve(Release.ARCHIVE));
                    Files.delete(dir.resolve(Release.ARCHIVE + ".sha256"));
                    Files.delete(dir);
                    System.out.println("Removed old release: " + dir);
                } catch (Exception e) {
                    System.err.println("Keeping old release " + dir + ": " + e.getMessage());
                }
            }
        }
    }

    // 运行中的便携版可能暂时还没有生成用户数据，仍然保留。
    private static boolean inUse(Path dir) {
        try (var processes = ProcessHandle.allProcesses()) {
            return processes.anyMatch(p -> p.info().command().map(command -> Path.of(command).startsWith(dir)).orElse(false));
        }
    }

    private static boolean shape(Path dir) throws IOException {
        try (var paths = Files.list(dir)) {
            if (paths.count() != 3) return false;
        }
        return Files.isRegularFile(dir.resolve(Release.ARCHIVE), NOFOLLOW_LINKS)
                && Files.isRegularFile(dir.resolve(Release.ARCHIVE + ".sha256"), NOFOLLOW_LINKS)
                && Files.isDirectory(dir.resolve("LightMusic"), NOFOLLOW_LINKS);
    }

    // 先拒绝链接、挂载点及额外内容，再以 ZIP 内的校验清单逐项核对，保护解压后新增的配置和下载。
    static boolean unchanged(Path dir, List<Path> verified) throws Exception {
        Path image = dir.resolve("LightMusic");
        var files = new HashMap<String, Path>();
        var folders = new HashSet<Path>();
        try (var paths = Files.walk(image)) {
            for (Path file : (Iterable<Path>) paths::iterator) {
                var attr = Files.readAttributes(file, BasicFileAttributes.class, NOFOLLOW_LINKS);
                if (attr.isOther() || attr.isSymbolicLink()) return false;
                verified.add(file);
                if (attr.isDirectory()) folders.add(file);
                else if (attr.isRegularFile()) files.put(Release.relative(image, file), file);
                else return false;
            }
        }
        if (!files.keySet().containsAll(List.of("LightMusic.exe", "Updater.jar", "app/LightMusic.jar", "files.sha256")))
            return false;
        for (var file : files.values()) {
            for (Path parent = file.getParent(); parent.startsWith(image); parent = parent.getParent())
                folders.remove(parent);
        }
        if (!folders.isEmpty()) return false;
        Path archive = dir.resolve(Release.ARCHIVE);
        if (!Files.readString(dir.resolve(Release.ARCHIVE + ".sha256")).strip()
                .equals(Release.hash(archive) + "  " + Release.ARCHIVE)) return false;
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            var entry = zip.getEntry("files.sha256");
            if (entry == null || zip.size() != files.size()) return false;
            Path manifest = files.remove("files.sha256");
            try (var content = zip.getInputStream(entry)) {
                if (!Arrays.equals(content.readAllBytes(), Files.readAllBytes(manifest))) return false;
            }
            for (String line : Files.readAllLines(manifest)) {
                if (line.length() < 67 || !line.startsWith("  ", 64)) return false;
                String name = line.substring(66);
                Path file = files.remove(name);
                if (file == null || zip.getEntry(name) == null || !line.startsWith(Release.hash(file))) return false;
            }
        }
        return files.isEmpty();
    }
}
