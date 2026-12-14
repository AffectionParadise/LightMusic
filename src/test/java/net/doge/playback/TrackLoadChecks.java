package net.doge.playback;

import net.doge.infra.http.HttpRequest;
import net.doge.infra.http.constant.Method;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

// 以本地慢响应和不可中断的第三方查询复现快速切歌，不依赖外部音源。
public final class TrackLoadChecks {
    public static void main(String[] args) throws Exception {
        slowSource();
        consecutiveSkips();
    }

    // 服务端只发送部分响应，曲目切换必须中止读操作，不能等到 HTTP 超时。
    private static void slowSource() throws Exception {
        try (var server = new ServerSocket()) {
            server.bind(new InetSocketAddress("127.0.0.1", 0));
            server.setSoTimeout(5000);
            var stopped = new CountDownLatch(1);
            var load = new TrackLoad();
            load.start(() -> {
                try {
                    HttpRequest.createRequest(Method.GET, "http://127.0.0.1:" + server.getLocalPort()).executeAsStr();
                } catch (RuntimeException expected) {
                    if (!load.isActive()) stopped.countDown();
                }
            });
            try (var socket = server.accept()) {
                socket.setSoTimeout(2000);
                var input = socket.getInputStream();
                int end = 0;
                while (end != 0x0d0a0d0a) {
                    int b = input.read();
                    if (b < 0) throw new IOException("Incomplete request");
                    end = end << 8 | b;
                }
                socket.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 200\r\n\r\nbody".getBytes(StandardCharsets.US_ASCII));
                load.cancel();
                if (!stopped.await(2, TimeUnit.SECONDS) || input.read() != -1)
                    throw new AssertionError("HTTP read outlived track change");
            } finally {
                load.cancel();
            }
        }
    }

    // 前一首即使忽略中断也不阻塞新任务，歌词任务及取消后才提交的重连任务一并失效。
    private static void consecutiveSkips() throws Exception {
        var entered = new CountDownLatch(2);
        var release = new CountDownLatch(1);
        var stopped = new CountDownLatch(2);
        var stale = new AtomicBoolean();
        var old = new TrackLoad();
        old.start(() -> {
            entered.countDown();
            while (release.getCount() > 0) {
                try {
                    release.await();
                } catch (InterruptedException ignored) {
                    // 模拟无法主动取消的原生查询。
                }
            }
            if (old.isActive()) stale.set(true);
            stopped.countDown();
        });
        old.start(() -> {
            entered.countDown();
            try {
                release.await();
                stale.set(true);
            } catch (InterruptedException expected) {
                stopped.countDown();
            }
        });
        if (!entered.await(3, TimeUnit.SECONDS)) throw new AssertionError("parallel startup");
        old.cancel();
        old.start(() -> stale.set(true));
        var newest = new CountDownLatch(1);
        for (int i = 0; i < 30; i++) {
            var skipped = new TrackLoad();
            skipped.start(() -> {});
            skipped.cancel();
        }
        new TrackLoad().start(newest::countDown);
        if (!newest.await(2, TimeUnit.SECONDS)) throw new AssertionError("new request queued behind old source");
        release.countDown();
        if (!stopped.await(2, TimeUnit.SECONDS) || stale.get()) throw new AssertionError("cancelled result escaped");
    }
}
