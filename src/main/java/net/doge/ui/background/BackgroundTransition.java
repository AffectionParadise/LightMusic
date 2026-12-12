package net.doge.ui.background;

// 使用真实经过时间，忙碌时直接跳过过期帧。
public final class BackgroundTransition {
    private long start, duration;

    public void begin(long now, int millis) {
        start = now;
        duration = millis * 1_000_000L;
    }

    public float opacity(long now) {
        if (duration <= 0) return 1;
        float t = Math.min(1, Math.max(0, (now - start) / (float) duration));
        return t * t * (3 - 2 * t);
    }
}
