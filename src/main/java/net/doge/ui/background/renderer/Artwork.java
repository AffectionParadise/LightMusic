package net.doge.ui.background.renderer;

import net.doge.infra.image.FbmHelper;
import net.doge.infra.image.FluidHelper;
import net.doge.infra.image.PaletteHelper;
import net.doge.ui.background.BackgroundStyle;
import net.doge.ui.theme.color.ColorContrast;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.List;

// 对同一素材仅取色一次，静态样式和动态帧共用取色结果。
public final class Artwork {
    private static final java.util.concurrent.atomic.AtomicLong IDS = new java.util.concurrent.atomic.AtomicLong();
    public final long id = IDS.incrementAndGet();
    public final boolean fallback;
    private final BufferedImage source;
    private final Color dominant, first, second;
    private final FluidHelper fluid;
    private final FbmHelper fbm;

    public Artwork(BufferedImage source, boolean fallback) {
        this.fallback = fallback;
        this.source = source;
        int w = source.getWidth(), h = source.getHeight();
        double ratio = Math.min(1, 64d / Math.max(w, h));
        BufferedImage sample = cover(source, Math.max(1, (int) (w * ratio)), Math.max(1, (int) (h * ratio)), 1);
        fluid = FluidHelper.from(sample);
        fbm = FbmHelper.fromPalette(fluid.getPalette());
        dominant = fluid.getPalette().get(0);
        List<Color> pair = PaletteHelper.extractPairVisualAppeal(sample);
        first = pair.get(0);
        second = pair.get(1);
    }

    // 每次生成独立的 RGB 帧，后续滤镜可原地修改，不接触原始封面。
    public static BufferedImage cover(BufferedImage source, int w, int h, double zoom) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        double scale = zoom * Math.max(w / (double) source.getWidth(), h / (double) source.getHeight());
        int dw = (int) Math.ceil(source.getWidth() * scale), dh = (int) Math.ceil(source.getHeight() * scale);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(source, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
        g.dispose();
        return image;
    }

    public BackgroundRenderer renderer(BackgroundStyle style) {
        switch (style) {
            case FLUID:
                return fluid::render;
            case FBM:
                return fbm::render;
            case CLOUD:
                return this::cloud;
            case ORIGINAL:
                return (w, h, t) -> cover(source, w, h, 1);
            default:
                return (w, h, t) -> paint(style, w, h, t);
        }
    }

    // 让水雾沿着浅色区域缓慢移动。
    private BufferedImage cloud(int w, int h, double seconds) {
        BufferedImage image = fbm.render(w, h, seconds * .55);
        Graphics2D g = image.createGraphics();
        g.scale(w, h);
        glow(g, .4 + .25 * Math.sin(seconds * .09), .32, .9, Color.WHITE, 134);
        glow(g, .8, .7 + .15 * Math.cos(seconds * .13), .75, first, 156);
        g.dispose();
        return image;
    }

    private BufferedImage paint(BackgroundStyle style, int w, int h, double t) {
        BufferedImage image = style == BackgroundStyle.SOFT_LIGHT ? cover(source, w, h, 1)
                : new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(w, h);
        if (style != BackgroundStyle.SOFT_LIGHT) {
            g.setPaint(style == BackgroundStyle.SOLID ? dominant : new GradientPaint(0, 0, first, 1, 1, second));
            g.fillRect(0, 0, 1, 1);
        }
        switch (style) {
            case RADIAL:
                g.setColor(second);
                g.fillRect(0, 0, 1, 1);
                glow(g, .36, .33, .86, first, 255);
                break;
            case SOFT_LIGHT:
                glow(g, .18, .26, .82, ColorContrast.mix(first, Color.WHITE, .45), 170);
                glow(g, .8, .77, .76, second, 155);
                break;
            case MESH:
                glow(g, .25 + .2 * Math.sin(.16 * t), .72, .75, second, 240);
                glow(g, .7, .32 + .24 * Math.cos(.21 * t), .76, first, 235);
                glow(g, .5 + .25 * Math.cos(.2 * t), .5, .48, dominant, 210);
                break;
            case AURORA:
                g.setColor(new Color(4, 9, 26, 135));
                g.fillRect(0, 0, 1, 1);
                aurora(g, first, t, 0);
                aurora(g, second, t * .75, 2.7);
                break;
            case VINYL:
                g.scale(1d / w, 1d / h);
                double r = Math.max(w, h) * .65, cx = w * .35, cy = h * .48;
                g.setColor(new Color(0, 0, 0, 100));
                g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
                g.setStroke(new BasicStroke(Math.max(.5f, w / 1800f)));
                g.setColor(new Color(255, 255, 255, 32));
                for (int i = 0; i < 102; i++) {
                    double radius = r * (.34 + .0064 * i);
                    g.draw(new Ellipse2D.Double(cx - radius, cy - radius, 2 * radius, 2 * radius));
                }
                g.setColor(dominant);
                g.fill(new Ellipse2D.Double(cx - .32 * r, cy - .32 * r, .64 * r, .64 * r));
                g.setColor(second);
                g.fill(new Ellipse2D.Double(cx - .025 * r, cy - .025 * r, .05 * r, .05 * r));
                break;
            default:
                break;
        }
        g.dispose();
        return image;
    }

    private static void glow(Graphics2D g, double x, double y, double radius, Color ink, int alpha) {
        g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) radius, new float[]{0, 1},
                new Color[]{ColorContrast.alpha(ink, alpha / 255d), ColorContrast.alpha(ink, 0)}));
        g.fillRect(0, 0, 1, 1);
    }

    // 叠加渐变的曲线光带，保持帧之间的相位连续。
    private static void aurora(Graphics2D g, Color ink, double t, double offset) {
        Color light = ColorContrast.mix(ink, Color.WHITE, .32);
        g.setStroke(new BasicStroke(.026f));
        double a = .34 + .26 * Math.sin(.26 * t + offset), b = .65 + .18 * Math.cos(.16 * t + offset);
        for (int i = 0; i < 32; i++) {
            double y = i * .014;
            g.setColor(ColorContrast.alpha(light, .09 * Math.pow(1 - i / 32d, 2)));
            g.draw(new CubicCurve2D.Double(-.1, b - y, .43, a - .55 - y, .53, b + .35 - y, 1.1, a - y));
        }
    }
}
