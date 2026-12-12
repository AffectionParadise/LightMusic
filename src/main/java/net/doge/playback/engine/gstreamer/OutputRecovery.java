package net.doge.playback.engine.gstreamer;

import java.util.Locale;
import java.util.concurrent.TimeUnit;

// 只由媒体线程维护设备丢失窗口。原生管线的停止和重建仍由会话串行执行。
final class OutputRecovery {
    private static final int MAX_ATTEMPTS = 3;
    private static final long WINDOW = TimeUnit.SECONDS.toNanos(4);
    private long lastLoss;
    private int attempts;

    static boolean deviceLost(String message) {
        String diagnostic = message.toUpperCase(Locale.ROOT);
        return diagnostic.contains("AUDCLNT_E_DEVICE_INVALIDATED") || diagnostic.contains("88890004");
    }

    boolean recent(long now) {
        return attempts > 0 && now - lastLoss < WINDOW;
    }

    boolean begin(long now) {
        if (now - lastLoss > WINDOW) reset();
        lastLoss = now;
        return ++attempts <= MAX_ATTEMPTS;
    }

    void reset() {
        attempts = 0;
    }

    long delayMillis() {
        return attempts * 100L;
    }

    boolean retrySelected() {
        return attempts == 1;
    }

    boolean useAutomatic() {
        return attempts == MAX_ATTEMPTS;
    }
}
