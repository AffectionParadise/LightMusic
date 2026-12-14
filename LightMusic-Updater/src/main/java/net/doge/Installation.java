package net.doge;

import net.doge.util.os.FileUtil;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

// 事务只管理发行包拥有的路径。配置、主题、缓存和下载目录始终原地保留。
final class Installation {
    static final List<String> OWNED = List.of("runtime", "app", "Updater.jar", "LightMusic.exe", "files.sha256");

    interface Start {
        void run() throws IOException;
    }

    // 验证所有发行文件，包括依赖 JAR、JRE 和启动器配置。
    static void verify(Path stage) throws IOException {
        verify(stage, true);
    }

    // 新解压目录必须只包含清单文件。安装目录另有用户数据、缓存和更新锁。
    static void verify(Path stage, boolean strict) throws IOException {
        for (String name : List.of("runtime/bin/java.exe", "runtime/lib/modules", "app/LightMusic.cfg",
                "app/LightMusic.jar", "Updater.jar", "LightMusic.exe", "files.sha256"))
            if (!Files.isRegularFile(stage.resolve(name)) || Files.size(stage.resolve(name)) == 0)
                throw new IOException("Missing release file: " + name);
        Path manifest = stage.resolve("files.sha256");
        if (Files.size(manifest) > 4_000_000) throw new IOException("Oversized manifest");
        Set<Path> expected = new HashSet<>();
        for (String line : Files.readAllLines(manifest)) {
            if (!line.matches("[0-9a-f]{64}  .+")) throw new IOException("Malformed release manifest");
            Path file = FileUtil.resolve(stage, line.substring(66));
            if (!expected.add(file) || !FileUtil.sha256(file).equals(line.substring(0, 64)))
                throw new IOException("Damaged release file: " + file);
        }
        for (String name : OWNED) {
            Path entry = stage.resolve(name);
            if (!Files.isDirectory(entry) && !entry.equals(manifest) && !expected.contains(entry))
                throw new IOException("Missing manifest entry: " + name);
        }
        if (!strict) {
            for (String name : List.of("app", "runtime")) {
                try (var files = Files.walk(stage.resolve(name))) {
                    if (files.anyMatch(path -> Files.isRegularFile(path) && !expected.contains(path)))
                        throw new IOException("Unexpected file in " + name);
                }
            }
            return;
        }
        try (var files = Files.walk(stage)) {
            for (Path path : files.toList()) {
                if (path.equals(stage)) continue;
                if (!OWNED.contains(stage.relativize(path).getName(0).toString()))
                    throw new IOException("Unexpected top-level path: " + path);
                if (Files.isRegularFile(path) && !path.equals(manifest) && !expected.contains(path))
                    throw new IOException("File missing from manifest: " + path);
            }
        }
    }

    // 所有重命名位于同一卷，逆序撤回已完成的操作，回滚不完整时保留备份。
    static void install(Path root, Path stage, Path backup, Start start) throws IOException {
        verify(stage);
        Files.createDirectory(backup);
        List<String> saved = new ArrayList<>(), installed = new ArrayList<>();
        try {
            for (String name : OWNED) {
                Files.move(root.resolve(name), backup.resolve(name));
                saved.add(name);
                Files.move(stage.resolve(name), root.resolve(name));
                installed.add(name);
            }
            start.run();
        } catch (IOException | RuntimeException failure) {
            for (String name : saved.reversed()) {
                try {
                    if (installed.contains(name)) Files.move(root.resolve(name), stage.resolve(name));
                    Files.move(backup.resolve(name), root.resolve(name));
                } catch (IOException restore) {
                    failure.addSuppressed(restore);
                }
            }
            throw failure;
        }
    }
}
