package net.doge.ui.background;

import net.doge.util.core.math.MathUtil;

// 使用真实经过时间，忙碌时直接跳过过期帧。
public final class BackgroundTransition {
    private long start, duration;

    public void begin(long now, int millis) {
        start = now;
        duration = millis * 1_000_000L;
    }

    public float opacity(long now) {
        if (duration <= 0) return 1;
        float t = MathUtil.clamp((now - start) / (float) duration, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
