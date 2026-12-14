package net.doge;

import net.doge.util.os.FileUtil;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

// 所有替换都在临时安装根目录模拟，绝不操作实际用户目录。
public final class InstallationChecks {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("旧版 installation ");
        try {
            Path archive = root.resolve("invalid.zip");
            for (String name : List.of("../outside", "/absolute", "C:/file", "x\\..\\file", "app/a:ads", "app/NUL")) {
                try (var zip = new ZipOutputStream(Files.newOutputStream(archive))) {
                    zip.putNextEntry(new ZipEntry(name));
                    zip.write(1);
                }
                Path stage = root.resolve("staging");
                reject(() -> FileUtil.unzip(archive, stage));
                FileUtil.discard(stage);
            }
            if (Files.exists(root.resolve("outside"))) throw new AssertionError("Zip escape");
            Path user = Files.writeString(root.resolve("收藏.ini"), "User settings");
            build(root, "old");
            Path stage = Files.createDirectory(root.resolve("new"));
            build(stage, "new");
            Files.writeString(stage.resolve("runtime/lib/modules"), "corrupt");
            reject(() -> Installation.verify(stage));
            Files.writeString(stage.resolve("runtime/lib/modules"), "new");
            Path backup = root.resolve("backup");
            reject(() -> Installation.install(root, stage, backup, () -> { throw new IOException("Launch failed"); }));
            Installation.verify(root, false);
            if (!Files.readString(root.resolve("app/LightMusic.jar")).equals("old")) throw new AssertionError("rollback");
            FileUtil.discard(backup);
            // 在已移动两个目录后模拟旧安装不完整，必须原样还原这两个目录。
            Files.move(root.resolve("Updater.jar"), root.resolve("busy.jar"));
            reject(() -> Installation.install(root, stage, backup, () -> {}));
            Files.move(root.resolve("busy.jar"), root.resolve("Updater.jar"));
            Installation.verify(root, false);
            FileUtil.discard(backup);
            Installation.install(root, stage, backup, () -> Installation.verify(root, false));
            if (!Files.readString(root.resolve("runtime/lib/modules")).equals("new")
                    || !Files.readString(user).equals("User settings")) throw new AssertionError("upgrade");
        } finally {
            FileUtil.discard(root);
        }
    }

    private static void build(Path path, String version) throws IOException {
        StringBuilder manifest = new StringBuilder();
        for (String name : List.of("runtime/bin/java.exe", "runtime/lib/modules", "app/LightMusic.cfg",
                "app/LightMusic.jar", "Updater.jar", "LightMusic.exe")) {
            Path file = path.resolve(name);
            Files.createDirectories(file.getParent());
            Files.writeString(file, version);
            manifest.append(FileUtil.sha256(file)).append("  ").append(name).append('\n');
        }
        Files.writeString(path.resolve("files.sha256"), manifest);
    }

    private static void reject(Installation.Start operation) {
        try {
            operation.run();
            throw new AssertionError("Expected rejection");
        } catch (IOException expected) {
            // 非法包和模拟失败应终止切换。
        }
    }
}
