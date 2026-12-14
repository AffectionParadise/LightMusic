import java.nio.file.*;
import java.util.Comparator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

// 只在独立临时目录中模拟本地构建，不打开真实发行目录。
class ReleaseRetentionChecks {
    public static void main(String[] args) throws Exception {
        // Windows 运行器的 TEMP 可能使用 8.3 短路径，先解析本次测试目录的真实路径。
        Path root = Files.createTempDirectory("lightmusic-retention-").toRealPath();
        try {
            if (ReleaseRetention.limit(null) != 3 || ReleaseRetention.limit("0") != 0)
                throw new AssertionError("Retention default");
            try {
                ReleaseRetention.limit("-1");
                throw new AssertionError("Negative limit accepted");
            } catch (IllegalArgumentException expected) {
                // 无效配置不允许触发删除。
            }
            Path pinned = build(root, 1, 0);
            Files.createFile(pinned.resolve(".keep"));
            Path changed = build(root, 2, 0);
            Files.writeString(changed.resolve("LightMusic/app/LightMusic.jar"), "custom");
            Path extra = build(root, 3, 0);
            Files.writeString(extra.resolve("LightMusic/config.lmd"), "personal");
            Path broken = build(root, 4, 0);
            Files.writeString(broken.resolve(Release.ARCHIVE), "broken");
            Path partial = Files.createDirectory(root.resolve(id(5)));
            Path manual = Files.createDirectory(root.resolve("manual"));
            Path old = build(root, 6, 0);
            Path previous = build(root, 7, 0);
            if (!Files.exists(old)) throw new AssertionError("Cleanup disabled");
            try {
                ReleaseRetention.finish(root.resolve("missing"), id(8), 1);
                throw new AssertionError("Published missing build");
            } catch (NoSuchFileException expected) {
                if (!Files.readString(root.resolve("latest.txt")).strip().equals(id(7)) || !Files.exists(old))
                    throw new AssertionError("Failed build changed history");
            }
            Path current = build(root, 8, 2);
            if (!Files.readString(root.resolve("latest.txt")).strip().equals(id(8)) || Files.exists(old))
                throw new AssertionError("Wrong release retained");
            for (Path protectedPath : new Path[]{pinned, changed, extra, broken, partial, manual, previous, current})
                if (!Files.isDirectory(protectedPath)) throw new AssertionError(protectedPath);
        } finally {
            try (var files = Files.walk(root)) {
                for (Path item : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(item);
            }
        }
        System.out.println("Release retention checks passed");
    }

    private static String id(int number) {
        return "20260101-010101-00" + number;
    }

    // 使用与便携包相同的镜像清单和 ZIP 摘要格式。
    private static Path build(Path root, int number, int limit) throws Exception {
        Path stage = Files.createTempDirectory(root, ".building-");
        Path image = stage.resolve("LightMusic");
        Files.createDirectories(image.resolve("app"));
        StringBuilder manifest = new StringBuilder();
        for (String path : new String[]{"LightMusic.exe", "Updater.jar", "app/LightMusic.jar"}) {
            Path file = Files.writeString(image.resolve(path), path);
            manifest.append(Release.hash(file)).append("  ").append(path).append('\n');
        }
        Files.writeString(image.resolve("files.sha256"), manifest);
        Path zip = stage.resolve(Release.ARCHIVE);
        try (var output = new ZipOutputStream(Files.newOutputStream(zip))) {
            for (Path file : Release.files(image)) {
                output.putNextEntry(new ZipEntry(Release.relative(image, file)));
                Files.copy(file, output);
                output.closeEntry();
            }
        }
        Files.writeString(stage.resolve(Release.ARCHIVE + ".sha256"), Release.hash(zip) + "  " + Release.ARCHIVE + "\n");
        ReleaseRetention.finish(stage, id(number), limit);
        return root.resolve(id(number));
    }
}
