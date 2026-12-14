package net.doge.app.update;

import com.sun.jna.Platform;
import net.doge.infra.log.LogUtil;

import java.io.IOException;
import java.nio.file.*;
import java.util.Comparator;

// 将更新器及其运行时复制到本次事务目录，主进程退出后才能替换 Windows 已加载的 DLL。
public final class UpdateLauncher implements AutoCloseable {
    private final Path work;
    private final ProcessBuilder process;
    private boolean started, closed;

    private UpdateLauncher(Path work, Path zip, String sha) {
        this.work = work;
        process = new ProcessBuilder(work.resolve("runtime/bin/java.exe").toString(), "-jar", "Updater.jar",
                Long.toString(ProcessHandle.current().pid()), zip.toAbsolutePath().toString(), sha)
                .directory(work.toFile()).redirectErrorStream(true).redirectOutput(work.resolve("update.log").toFile());
    }

    // 源码启动、其他平台和旧版布局只提供发布页入口。
    public static boolean supported() {
        return Platform.isWindows() && Platform.isIntel() && Platform.is64Bit()
                && System.getProperty("jpackage.app-path") != null;
    }

    public static UpdateLauncher prepare(Path zip, String sha) throws IOException {
        Path root = Path.of("").toRealPath();
        Path runtime = root.resolve("runtime");
        if (!Files.isSameFile(runtime, Path.of(System.getProperty("java.home"))))
            throw new IOException("Use the installed runtime to start the updater");
        if (!Files.isRegularFile(root.resolve("LightMusic.exe")) || !Files.isRegularFile(root.resolve("Updater.jar"))
                || !Files.isRegularFile(runtime.resolve("bin/java.exe")))
            throw new IOException("Install the complete Windows distribution first");
        Path work = Files.createTempDirectory(root, ".lm-update-");
        UpdateLauncher launch = new UpdateLauncher(work, zip, sha);
        try (var paths = Files.walk(runtime)) {
            Files.copy(root.resolve("Updater.jar"), work.resolve("Updater.jar"));
            for (Path path : paths.toList()) {
                if (Thread.currentThread().isInterrupted()) throw new java.io.InterruptedIOException();
                if (Files.isSymbolicLink(path)) throw new IOException("Unexpected runtime link");
                Files.copy(path, work.resolve(root.relativize(path)));
            }
            return launch;
        } catch (IOException | RuntimeException error) {
            launch.close();
            throw error;
        }
    }

    public synchronized void start() throws IOException {
        try {
            process.start();
            started = true;
        } finally {
            if (!started) close();
        }
    }

    @Override
    public synchronized void close() {
        if (started || closed) return;
        closed = true;
        cleanup(work);
    }

    // 仅在新主窗口打开后写入就绪标记，等独立 JVM 释放文件再回收本次临时副本。
    public static void windowOpened() {
        String name = System.getenv("LIGHTMUSIC_UPDATE");
        String pid = System.getenv("LIGHTMUSIC_UPDATER_PID");
        if (name == null || !name.matches("\\.lm-update-\\d+") || pid == null || !pid.matches("\\d{1,18}")) return;
        Path work = Path.of(name);
        if (!Files.isDirectory(work, LinkOption.NOFOLLOW_LINKS)) return;
        try {
            Files.createFile(work.resolve("ready"));
            ProcessHandle.of(Long.parseLong(pid)).ifPresent(updater -> updater.onExit().thenRunAsync(() -> {
                if (Files.isRegularFile(work.resolve("complete"))) cleanup(work);
            }));
        } catch (IOException failure) {
            LogUtil.error(failure);
        }
    }

    private static void cleanup(Path work) {
        try (var paths = Files.walk(work)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        } catch (IOException failure) {
            LogUtil.error(failure);
        }
    }
}
