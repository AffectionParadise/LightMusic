package net.doge.ui.playback;

import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.color.ColorContrast;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

import static net.doge.infra.image.ScaleUtil.scale;
import static net.doge.playback.audio.SpectrumConstants.*;

// 主视图和样式预览共用绘制器。输入是归一化的频带高度。
final class SpectrumPainter {
    private final Path2D.Double path = new Path2D.Double();
    private final RoundRectangle2D.Double bar = new RoundRectangle2D.Double();
    private final Stroke stroke = new BasicStroke(scale(2), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private Paint pigment;
    private Color start, end;
    private int lastWidth, lastHeight;
    private boolean lastMirror, lastFade;

    // 按频带覆盖面积重采样，缩窄时仍包含高频部分。
    static void resample(double[] source, int length, double[] output, int count) {
        if (count <= 0 || length == 0) return;
        double step = (double) length / count;
        for (int i = 0; i < count; i++) {
            double left = i * step, right = (i + 1) * step, total = 0;
            for (int j = (int) left; j < length && j < right; j++)
                total += source[j] * (Math.min(right, j + 1) - Math.max(left, j));
            output[i] = total / step;
        }
    }

    static Color primary() {
        ThemeColors colors = ThemeManager.colors();
        Color album = ThemeManager.albumColor();
        if (ThemeManager.spectrum == 1 && album != null)
            return ColorContrast.ensure(album, colors.background, 3);
        return ThemeManager.spectrum == 3 ? colors.text : colors.spectrum;
    }

    // 先做横向双色，再以独立透明蒙版处理垂直方向。
    private Paint paint(int w, int h, Color a, boolean mirror, boolean fade) {
        Color b = ThemeManager.spectrum == 2 ? ThemeManager.colors().favorite : a;
        if (w == lastWidth && h == lastHeight && a.equals(start) && b.equals(end)
                && mirror == lastMirror && fade == lastFade) return pigment;
        lastWidth = w;
        lastHeight = h;
        start = a;
        end = b;
        lastMirror = mirror;
        lastFade = fade;
        Paint base = a.equals(b) ? a : new GradientPaint(0, 0, a, w, 0, b);
        if (!fade) return pigment = base;
        Color clear = ColorUtil.deriveAlpha(a, .12f);
        Paint mask = mirror ? new LinearGradientPaint(0, 0, 0, h, new float[]{0, .5f, 1}, new Color[]{a, clear, a})
                : new GradientPaint(0, 0, a, 0, h, clear);
        if (a.equals(b)) return pigment = mask;
        BufferedImage tile = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = tile.createGraphics();
        try {
            g.setPaint(base);
            g.fillRect(0, 0, w, h);
            g.setComposite(AlphaComposite.DstIn);
            g.setPaint(mask);
            g.fillRect(0, 0, w, h);
        } finally {
            g.dispose();
        }
        return pigment = new TexturePaint(tile, new Rectangle(0, 0, w, h));
    }

    void draw(Graphics2D g, double[] levels, int n, int width, int height, int style,
              Color color, boolean fade, float alpha) {
        if (n < 2 || width < n || height < 2 || alpha <= 0) return;
        boolean mirror = style == ABOVE || style == SYM_HILL || style == SYM_WAVE;
        boolean fill = style >= HILL;
        boolean smooth = style == CURVE || style == WAVE || style == SYM_WAVE;
        double step = width / (double) n;
        double bw = Math.max(1, Math.min(step - 1, step * BAR_WIDTH / (BAR_WIDTH + BAR_GAP)));
        double dy = Math.max(1, height - 2) * (mirror ? .5 : 1);
        double base = mirror ? height * .5 : height - 1;
        double max = 0;
        for (int i = 0; i < n; i++) max = Math.max(max, levels[i]);
        if (max * height < .35) return;
        GraphicsUtil.srcOver(g, alpha * (float) Math.min(1, max * 14));
        g.setPaint(paint(width, height, color, mirror, fade));
        if (style == GROUND || style == ABOVE) {
            for (int i = 0; i < n; i++) {
                double h = levels[i] * (height - 1);
                if (h < .65) continue;
                double arc = Math.min(h, bw);
                bar.setRoundRect((i + .5) * step - bw * .5, (height - h) * (mirror ? .5 : 1), bw, h, arc, arc);
                g.fill(bar);
            }
            return;
        }
        path.reset();
        path.moveTo(step * .5, previousY = base - dy * levels[0]);
        for (int i = 1; i < n; i++) point((i + .5) * step, base - dy * levels[i], smooth, step);
        if (fill) {
            if (mirror) {
                path.lineTo(width - step * .5, previousY = base + dy * levels[n - 1]);
                for (int i = n - 2; i >= 0; i--) point((i + .5) * step, base + dy * levels[i], smooth, -step);
            } else {
                path.lineTo(width - step * .5, height);
                path.lineTo(step * .5, height);
            }
            path.closePath();
            g.fill(path);
        } else {
            g.setStroke(stroke);
            g.draw(path);
        }
    }

    private double previousY;

    private void point(double x, double y, boolean smooth, double step) {
        if (smooth) {
            double mid = x - step * .5;
            path.curveTo(mid, previousY, mid, y, x, y);
        } else path.lineTo(x, y);
        previousY = y;
    }
}
