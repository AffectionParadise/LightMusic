package net.doge.download;

import com.alibaba.fastjson2.JSONObject;
import com.sun.net.httpserver.HttpServer;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.config.DownloadConfig;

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
    private static void lyrics(Path dir) throws Exception {
        Path original = dir.resolve("song.lrc");
        Files.write(original, new byte[]{42});
        require(!DownloadLyrics.save(original, "ignored", file -> false), "skip existing lyric");
        require(DownloadLyrics.save(original, "new", file -> true) && Files.exists(dir.resolve("song (1).lrc")),
                "rename standalone lyric");
        NetMusicInfo music = new NetMusicInfo();
        music.setName("song");
        Task task = new Task(null, TaskType.MUSIC, music);
        task.setDest(dir.resolve("song.mp3").toString());
        task.restoreStatus(TaskStatus.FINISHED);
        DownloadLyrics.accompany(task, "do not replace", false);
        require(Files.readAllBytes(original)[0] == 42 && DownloadLyrics.ownedFile(task) == null, "keep unowned lyric");
        DownloadLyrics.accompany(task, "created", true);
        JSONObject saved = new JSONObject();
        DownloadConfig.save(saved, java.util.Collections.singletonList(task));
        java.util.List<Task> restored = new java.util.ArrayList<>();
        DownloadConfig.load(saved, restored, item -> new Task(null, TaskType.MUSIC, item), item -> null);
        require(restored.size() == 1 && dir.resolve("song.lml").toFile().equals(DownloadLyrics.ownedFile(restored.get(0))),
                "only delete the lyric created by this task");
        task.setLyricFormat("../song.lrc");
        require(DownloadLyrics.ownedFile(task) == null, "invalid lyric format");
    }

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
            CountDownLatch named = new CountDownLatch(1);
            Task custom = new Task((t, changed) -> {
                if (changed && t.isFinished()) named.countDown();
            }, TaskType.MV, video);
            custom.start(pool, dir, () -> video, DownloadNaming.from("{artist} [{title}]"));
            require(named.await(10, TimeUnit.SECONDS), "custom download completed");
            Path customFile = dir.resolve("artist [test]." + video.getDownFormat());
            require(customFile.toString().equals(custom.getDest()) && Arrays.equals(body, Files.readAllBytes(customFile)),
                    "custom file name and contents");
            CountDownLatch skipped = new CountDownLatch(1);
            Task skip = new Task((t, changed) -> {
                if (changed && t.getStatus() == TaskStatus.SKIPPED) skipped.countDown();
            }, TaskType.MV, video);
            skip.start(pool, dir, () -> video, DownloadNaming.DEFAULT, path -> false);
            require(skipped.await(5, TimeUnit.SECONDS) && !skip.isFinished(), "existing file skipped");
            skip.restoreStatus(skip.snapshot().status);
            require(skip.getStatus() == TaskStatus.SKIPPED, "saved skipped status");

            CountDownLatch confirmed = new CountDownLatch(1);
            Task ask = new Task((t, changed) -> {
                if (changed && t.isFinished()) confirmed.countDown();
            }, TaskType.MV, video);
            ask.start(pool, dir, () -> video, DownloadNaming.DEFAULT, original::equals);
            require(confirmed.await(5, TimeUnit.SECONDS) && !ask.getDest().equals(task.getDest()), "ask then rename");

            CountDownLatch late = new CountDownLatch(1);
            Path other = dir.resolve("late test." + video.getDownFormat());
            Task race = new Task((t, changed) -> {
                if (changed && t.isRunning()) {
                    try {
                        Files.write(other, new byte[]{8});
                    } catch (IOException ex) {
                        throw new AssertionError(ex);
                    }
                }
                if (changed && t.getStatus() == TaskStatus.SKIPPED) late.countDown();
            }, TaskType.MV, video);
            race.start(pool, dir, () -> video, DownloadNaming.from("late {title}"), path -> false);
            require(late.await(5, TimeUnit.SECONDS) && Files.readAllBytes(other)[0] == 8, "late conflict");
            pool.shutdown();
            require(pool.awaitTermination(5, TimeUnit.SECONDS), "termination");
            Path result = java.nio.file.Paths.get(task.getDest());
            require(!result.equals(original) && Files.readAllBytes(original)[0] == 7, "old file");
            require(Arrays.equals(body, Files.readAllBytes(result)) && task.getPercent() == 100, "complete file");
            require(task.getTotal() == body.length, "unknown content length");
            try (Stream<Path> files = Files.list(dir)) {
                require(files.count() == 5, "stale resolver or part file");
            }
            lyrics(dir);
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
