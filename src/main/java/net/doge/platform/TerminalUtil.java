package net.doge.platform;

import net.doge.infra.io.IoUtil;
import net.doge.infra.log.LogUtil;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

// 进程输出与网络请求互不占用对方的线程。长时间运行的外部应用独立于播放器。
public final class TerminalUtil {
    private static final ExecutorService IO = Executors.newCachedThreadPool(task -> {
        Thread worker = new Thread(task, "process-output");
        worker.setDaemon(true);
        return worker;
    });

    // 本地转码允许较长执行时间，丢弃输出时不保留额外字节。
    public static void exec(String... commands) {
        run(false, 1800, commands);
    }

    // 等操作系统确认子进程已启动，更新器就绪后主程序才能退出。
    public static boolean launch(String... commands) {
        try {
            new ProcessBuilder(commands).inheritIO().start();
            return true;
        } catch (IOException ex) {
            LogUtil.error("启动外部应用失败", ex);
            return false;
        }
    }

    // 打开文件管理器和编辑器时无需等待。
    public static void execAsync(String... commands) {
        IO.execute(() -> launch(commands));
    }

    public static String execAsStr(String... commands) {
        return run(true, 60, commands);
    }

    // 同时读取两条管道，只有标准输出进入返回值。
    static String run(boolean capture, int timeoutSeconds, String... commands) {
        Process process = null;
        Future<?> stdout = null, stderr = null;
        ByteArrayOutputStream bytes = capture ? new ByteArrayOutputStream() : null;
        try {
            process = new ProcessBuilder(commands).start();
            process.getOutputStream().close();
            stdout = read(process.getInputStream(), bytes);
            stderr = read(process.getErrorStream(), null);
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) throw new TimeoutException();
            stdout.get(5, TimeUnit.SECONDS);
            stderr.get(5, TimeUnit.SECONDS);
            if (process.exitValue() != 0) throw new IllegalStateException("外部程序退出码 " + process.exitValue());
            return capture ? new String(bytes.toByteArray(), StandardCharsets.UTF_8) : "";
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new CancellationException();
        } catch (IOException | ExecutionException | TimeoutException ex) {
            throw new IllegalStateException("外部程序执行失败", ex);
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
            if (stdout != null) stdout.cancel(true);
            if (stderr != null) stderr.cancel(true);
        }
    }

    private static Future<?> read(InputStream stream, OutputStream out) {
        return IO.submit(() -> {
            try (InputStream input = stream) {
                IoUtil.copy(input, out);
            }
            return null;
        });
    }

    public static void shutdown() {
        IO.shutdownNow();
    }
}
