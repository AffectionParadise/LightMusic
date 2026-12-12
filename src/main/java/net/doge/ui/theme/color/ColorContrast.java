package net.doge.ui.theme.color;

import java.awt.*;

public final class ColorContrast {
    public static double linear(int channel) {
        double x = channel / 255d;
        return x <= .04045 ? x / 12.92 : Math.pow((x + .055) / 1.055, 2.4);
    }

    public static double luminance(Color c) {
        return .2126 * linear(c.getRed()) + .7152 * linear(c.getGreen()) + .0722 * linear(c.getBlue());
    }

    public static double ratio(Color a, Color b) {
        double x = luminance(a), y = luminance(b);
        return (Math.max(x, y) + .05) / (Math.min(x, y) + .05);
    }

    public static Color mix(Color a, Color b, double t) {
        return new Color(channel(a.getRed(), b.getRed(), t), channel(a.getGreen(), b.getGreen(), t),
                channel(a.getBlue(), b.getBlue(), t), channel(a.getAlpha(), b.getAlpha(), t));
    }

    private static int channel(int a, int b, double t) {
        return (int) Math.round(a + (b - a) * t);
    }

    public static Color composite(Color ink, Color surface) {
        return mix(surface, new Color(ink.getRGB()), ink.getAlpha() / 255d);
    }

    public static Color alpha(Color color, double opacity) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) Math.round(255 * opacity));
    }

    public static Color readable(Color surface) {
        return luminance(surface) > .179 ? Color.BLACK : Color.WHITE;
    }

    // 在原色和可读的极值之间寻找满足目标对比度的最小改动
    public static Color ensure(Color ink, Color surface, double minimum) {
        if (ratio(composite(ink, surface), surface) >= minimum) return ink;
        Color end = readable(surface);
        double low = 0, high = 1;
        for (int i = 0; i < 10; i++) {
            double middle = (low + high) / 2;
            if (ratio(composite(mix(ink, end, middle), surface), surface) < minimum) low = middle;
            else high = middle;
        }
        return mix(ink, end, high);
    }

    public static String hex(Color color) {
        return String.format("#%06X", color.getRGB() & 0xffffff);
    }

    public static Color parse(String value, Color fallback) {
        return value != null && value.matches("#?[a-fA-F0-9]{6}") ?
                new Color(Integer.parseInt(value.replace("#", ""), 16)) : fallback;
    }
}
