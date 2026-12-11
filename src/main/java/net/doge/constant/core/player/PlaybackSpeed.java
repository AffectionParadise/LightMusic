package net.doge.constant.core.player;

import net.doge.util.core.math.MathUtil;

import java.util.Locale;

/**
 * 播放速度控件使用百分比整数，传给播放器时转换为倍率。
 */
public final class PlaybackSpeed {
    public static final int MIN = 50;
    public static final int NORMAL = 100;
    public static final int MAX = 200;
    public static final int STEP = 5;

    // 将保存的倍率转换成当前控件支持的档位
    public static int toPercent(double speed) {
        if (!Double.isFinite(speed) || speed <= 0) return NORMAL;
        double percent = MathUtil.clamp(speed * 100, MIN, MAX);
        return (int) Math.round(percent / STEP) * STEP;
    }

    public static double toMultiplier(int percent) {
        return percent / 100.0;
    }

    // 统一速度控件显示的倍率格式
    public static String format(int percent) {
        int precision = percent % 10 == 0 ? 1 : 2;
        return String.format(Locale.ROOT, "%." + precision + "f×", toMultiplier(percent));
    }
}
