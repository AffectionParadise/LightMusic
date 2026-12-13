package net.doge.download;

import com.sun.net.httpserver.HttpServer;
import net.doge.catalog.model.NetMvInfo;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

// 本地响应覆盖未知长度、错误正文、重名保护与取消后迟到的解析结果。
public final class DownloadChecks {
    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("download-checks");
        ExecutorService pool = Executors.newFixedThreadPool(2);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        byte[] body = {11, 12, 13, 14};
        server.createContext("/media", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "video/mp4");
            exchange.sendResponseHeaders(200, 0);
            try {
                exchange.getResponseBody().write(body);
            } finally {
                exchange.close();
            }
        });
        server.createContext("/error", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "text/html");
            exchange.sendResponseHeaders(200, 0);
            exchange.close();
        });
        server.start();
        CountDownLatch release = new CountDownLatch(1);
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            NetMvInfo video = new NetMvInfo();
            video.setName("test");
            video.setArtist("artist");
            video.setDownUrl(base + "/media");
            Path original = dir.resolve(video.toDownloadFileName());
            Files.write(original, new byte[]{7});
            CountDownLatch resolving = new CountDownLatch(1);
            CountDownLatch finished = new CountDownLatch(1);
            Task task = new Task((t, changed) -> {
                if (changed && t.isFinished()) finished.countDown();
            }, TaskType.MV, video);
            task.start(pool, dir, () -> {
                resolving.countDown();
                // 旧解析器可能忽略中断，直到新任务完成才返回。
                for (; ; )
                    try {
                        release.await();
                        return video;
                    } catch (InterruptedException ignored) {
                    }
            });
            require(resolving.await(4, TimeUnit.SECONDS), "resolver started");
            require(task.snapshot().status == TaskStatus.INTERRUPTED, "restart persisted state");
            task.stop();
            require(task.isInterrupted(), "cancel");
            task.start(pool, dir, () -> video);
            require(finished.await(10, TimeUnit.SECONDS), "restart completed");
            release.countDown();
            pool.shutdown();
            require(pool.awaitTermination(5, TimeUnit.SECONDS), "termination");
            Path result = java.nio.file.Paths.get(task.getDest());
            require(!result.equals(original) && Files.readAllBytes(original)[0] == 7, "old file");
            require(Arrays.equals(body, Files.readAllBytes(result)) && task.getPercent() == 100, "complete file");
            require(task.getTotal() == body.length, "unknown content length");
            try (Stream<Path> files = Files.list(dir)) {
                require(files.count() == 2, "stale resolver or part file");
            }
            Path rejected = dir.resolve("rejected.part");
            try {
                new DownloadTransfer().copy(base + "/error", null, rejected, (a, b) -> {
                });
                throw new AssertionError("accepted HTML");
            } catch (IOException expected) {
                require(!Files.exists(rejected), "HTML written");
            }
        } finally {
            release.countDown();
            server.stop(0);
            pool.shutdownNow();
            pool.awaitTermination(3, TimeUnit.SECONDS);
            try (Stream<Path> files = Files.list(dir)) {
                for (Path path : (Iterable<Path>) files::iterator) Files.deleteIfExists(path);
            }
            Files.deleteIfExists(dir);
        }
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
