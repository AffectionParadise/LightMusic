package net.doge.ui.theme.color;

import net.doge.util.core.math.MathUtil;

import java.awt.*;

import static net.doge.ui.theme.color.ColorContrast.linear;

// 在感知均匀的空间中过渡色相与明度
public final class OklabColor {
    private final double l, a, b;

    public OklabColor(Color c) {
        double r = linear(c.getRed()), g = linear(c.getGreen()), blue = linear(c.getBlue());
        double x = Math.cbrt(.4122214708 * r + .5363325363 * g + .0514459929 * blue);
        double y = Math.cbrt(.2119034982 * r + .6806995451 * g + .1073969566 * blue);
        double z = Math.cbrt(.0883024619 * r + .2817188376 * g + .6299787005 * blue);
        l = .2104542553 * x + .793617785 * y - .0040720468 * z;
        a = 1.9779984951 * x - 2.428592205 * y + .4505937099 * z;
        b = .0259040371 * x + .7827717662 * y - .808675766 * z;
    }

    public Color blend(OklabColor other, double t) {
        return rgb(l + t * (other.l - l), a + t * (other.a - a), b + t * (other.b - b));
    }

    public Color accent(boolean light) {
        double chroma = Math.hypot(a, b);
        double scale = Math.min(1.6, .16 / Math.max(.001, chroma));
        return rgb(light ? .51 : .79, a * scale, b * scale);
    }

    private static Color rgb(double l, double a, double b) {
        double x = cube(l + .3963377774 * a + .2158037573 * b);
        double y = cube(l - .1055613458 * a - .0638541728 * b);
        double z = cube(l - .0894841775 * a - 1.291485548 * b);
        return new Color(channel(4.0767416621 * x - 3.3077115913 * y + .2309699292 * z),
                channel(-1.2684380046 * x + 2.6097574011 * y - .3413193965 * z),
                channel(-.0041960863 * x - .7034186147 * y + 1.707614701 * z));
    }

    private static double cube(double value) {
        return value * value * value;
    }

    private static int channel(double value) {
        double x = MathUtil.clamp(value, 0, 1);
        return (int) Math.round(255 * (x <= .0031308 ? x * 12.92 : 1.055 * Math.pow(x, 1 / 2.4) - .055));
    }
}
