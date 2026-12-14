package net.doge.ui.lyrics;

// 单位为毫秒和逻辑像素。每段衔接处速度、加速度都归零，快字的回落可以和下一字的上浮重叠。
final class LyricWordMotion {
    // 相邻字提前接力，长音在唱响后继续缓升，落下时停在基线，避免连续短音上下弹跳。
    static float offset(double elapsed, long duration, float fontSize, boolean timed) {
        if (duration <= 0 || elapsed <= -110 || elapsed >= duration + 350d) return 0;
        double sustain = ease((duration - 120) / 920d);
        double lead = timed ? 68 + 38 * sustain : 48;
        if (elapsed <= -lead) return 0;
        double lift = fontSize * (.075 + .059 * sustain) * (timed ? 1 : .65);
        double attack = Math.min(240, 106 + .22 * duration);
        double release = Math.max(attack, duration - 50 - 65 * sustain);
        double end = Math.max(attack + 210, duration + 270 + 76 * sustain);
        if (elapsed >= end) return 0;
        double rise = ease((elapsed + lead) / (attack + lead));
        if (release > attack) {
            double drift = .22 * sustain * ease((release - attack) / 300);
            rise *= 1 - drift + drift * ease((elapsed - attack) / (release - attack));
        }
        return (float) (-lift * rise * (1 - ease((elapsed - release) / (end - release))));
    }

    // 光晕只在持续音上柔和地起落，和文字位移使用同一播放时钟。
    static float glow(double elapsed, long duration) {
        if (duration < 1000 || elapsed <= 0 || elapsed >= duration) return 0;
        return (float) (ease(elapsed / Math.min(320, duration * .3)) * ease((duration - elapsed) / 240));
    }

    // 五次平滑插值，越过区间端点时稳定在目标值。
    static double ease(double t) {
        if (t <= 0) return 0;
        if (t >= 1) return 1;
        return t * t * t * (10 + t * (6 * t - 15));
    }
}
