package net.doge;

import net.doge.constant.meta.SoftInfo;
import net.doge.util.os.FileUtil;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;

// 从独立运行时启动，避免 Windows 锁住待替换的 JRE 和更新器本身。
public final class App {
    public static void main(String[] args) throws Exception {
        if (args.length == 3 && args[0].equals("--check-archive")) {
            Path source = Path.of(args[1]).toAbsolutePath();
            if (!FileUtil.sha256(source).equals(args[2])) throw new IOException("Archive SHA-256 mismatch");
            Path work = Files.createTempDirectory(source.getParent(), "发行包 check ");
            try {
                Path stage = work.resolve("stage");
                FileUtil.unzip(source, stage);
                Installation.verify(stage);
            } finally {
                FileUtil.discard(work);
            }
            return;
        }
        if (args.length == 2 && args[0].equals("--verify")) {
            Installation.verify(Path.of(args[1]).toRealPath(), false);
            return;
        }
        if (args.length != 3 || !args[2].matches("[a-f0-9]{64}"))
            throw new IllegalArgumentException("Start updates through LightMusic");
        Path work = Path.of("").toRealPath();
        Path root = work.getParent();
        if (!work.getFileName().toString().matches("\\.lm-update-\\d+") ||
                !Files.isSameFile(work.resolve("runtime"), Path.of(System.getProperty("java.home"))))
            throw new IOException("Not running from a private updater runtime");
        Path source = Path.of(args[1]);
        if (!source.getFileName().toString().equals(SoftInfo.PACKAGE_FILE_NAME))
            throw new IOException("Wrong update package");
        long pid = Long.parseLong(args[0]);
        var parent = ProcessHandle.of(pid);
        if (parent.isPresent()) parent.get().onExit().get(90, TimeUnit.SECONDS);
        Path backup = work.resolve("backup");
        Path stage = work.resolve("stage");
        Path copy = work.resolve("package.zip");
        try (var channel = FileChannel.open(root.resolve(".lm-update.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var lock = channel.tryLock()) {
            if (lock == null) throw new IOException("Another update is running");
            try {
                // 校验实际解压的私有副本，避免共享下载缓存被并发替换。
                Files.copy(source, copy);
                if (!args[2].equals(FileUtil.sha256(copy))) throw new IOException("Package SHA-256 mismatch");
                FileUtil.unzip(copy, stage);
                Installation.install(root, stage, backup, () -> restart(root, work));
            } catch (IOException | RuntimeException failure) {
                failure.printStackTrace();
                if (failure.getSuppressed().length == 0)
                    new ProcessBuilder(root.resolve("LightMusic.exe").toString()).directory(root.toFile()).start();
                throw failure;
            } finally {
                Files.deleteIfExists(copy);
            }
            FileUtil.discard(backup);
            FileUtil.discard(stage);
            Files.createFile(work.resolve("complete"));
        }
    }

    // 主窗口实际打开才确认更新。超时先释放新进程的文件锁，再让安装事务回滚。
    private static void restart(Path root, Path work) throws IOException {
        ProcessBuilder launch = new ProcessBuilder(root.resolve("LightMusic.exe").toString()).directory(root.toFile());
        launch.environment().put("LIGHTMUSIC_UPDATE", work.getFileName().toString());
        launch.environment().put("LIGHTMUSIC_UPDATER_PID", Long.toString(ProcessHandle.current().pid()));
        Process process = launch.start();
        try {
            for (int i = 0; i < 600 && !process.waitFor(100, TimeUnit.MILLISECONDS); i++)
                if (Files.isRegularFile(work.resolve("ready"))) return;
            if (process.isAlive()) process.destroyForcibly().waitFor(10, TimeUnit.SECONDS);
            throw new IOException("New player did not open its main window");
        } catch (InterruptedException interrupted) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException(interrupted);
        }
    }
}
