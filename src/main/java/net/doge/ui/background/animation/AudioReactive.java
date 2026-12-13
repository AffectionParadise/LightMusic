package net.doge.ui.background.animation;

import net.doge.playback.audio.SpectrumConstants;
import net.doge.util.core.math.MathUtil;

// 复用播放管线的 dB 频谱，即使频谱视图隐藏也能响应音乐。
public final class AudioReactive {
    private volatile Sample sample = new Sample();
    private double bass, lowMid, mid, high, pulse, level;

    public void accept(float[] magnitudes, int rate) {
        if (magnitudes == null || magnitudes.length == 0 || rate <= 0) return;
        Sample next = new Sample();
        double sum = 0;
        for (int i = 0; i < magnitudes.length; i++) {
            double hz = (i + .5) * rate / (2d * magnitudes.length);
            double db = magnitudes[i];
            if (!Double.isFinite(db)) continue;
            double power = MathUtil.clamp(1 - db / SpectrumConstants.THRESHOLD, 0, 1);
            sum += power * power;
            if (hz < 160) next.bass = Math.max(next.bass, power);
            else if (hz < 600) next.lowMid = Math.max(next.lowMid, power);
            else if (hz < 4000) next.mid = Math.max(next.mid, power);
            else next.high = Math.max(next.high, power);
        }
        next.level = Math.sqrt(sum / magnitudes.length);
        sample = next;
    }

    // 快速响应，缓慢回落，过期采样自动归零。
    void advance(long now, double dt, boolean playing) {
        Sample s = sample;
        boolean active = playing && now - s.time < 350_000_000L;
        double target = active ? s.bass : 0;
        pulse = Math.max(pulse * Math.exp(-dt * 5), Math.max(0, target - bass));
        bass = smooth(bass, target, dt);
        lowMid = smooth(lowMid, active ? s.lowMid : 0, dt);
        mid = smooth(mid, active ? s.mid : 0, dt);
        high = smooth(high, active ? s.high : 0, dt);
        level = smooth(level, active ? s.level : 0, dt);
    }

    private double smooth(double value, double target, double dt) {
        return value + (target - value) * (1 - Math.exp(-dt * (target > value ? 11 : 3.8)));
    }

    double speed() {
        return .55 + lowMid;
    }

    BackgroundAnimator.Pose pose(double intensity) {
        double amount = intensity * (.5 + .5 * level);
        return new BackgroundAnimator.Pose(1 + .055 * bass * amount, 0, 0, 0,
                .09 * mid * amount, (.24 * pulse + .10 * high) * amount);
    }

    private static final class Sample {
        final long time = System.nanoTime();
        double bass, lowMid, mid, high, level;
    }
}
