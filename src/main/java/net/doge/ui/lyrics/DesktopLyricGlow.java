package net.doge.ui.lyrics;

import net.doge.infra.image.GaussianBlurHelper;
import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.theme.color.ColorContrast;

import java.awt.*;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;

// 只保留当前唱点附近的光晕和高光字形，长句滚动时内存不随字数增长。
final class DesktopLyricGlow {
    private static final int STRIDE = 512;
    private static final int SCALE = 4;
    private final int radius, blur, height;
    private final BufferedImage strip, spot, mask;
    private final Color halo, core;
    private int origin = Integer.MIN_VALUE;

    // 羽化蒙版随字号生成一次，光晕强度服从主题中光辉色的透明度。
    DesktopLyricGlow(int size, int height, Color active, Color light) {
        this(size, height, active, light, true);
    }

    // 列表复用光晕时不叠加位图文字，保留原生矢量正文的清晰度。
    DesktopLyricGlow(int size, int height, Color active, Color light, boolean includeCore) {
        this.height = height;
        halo = new Color(light.getRGB());
        core = !includeCore ? null : ColorContrast.luminance(active) < .18 ? ColorContrast.mix(active, Color.BLACK, .54)
                : ColorContrast.mix(active, Color.WHITE, .68);
        radius = Math.max(1, Math.round(size * 1.08f));
        blur = Math.max(2, Math.round(size * .52f / SCALE));
        strip = new BufferedImage(STRIDE + radius * 2, height, BufferedImage.TYPE_INT_ARGB_PRE);
        spot = new BufferedImage(radius * 2, height, BufferedImage.TYPE_INT_ARGB_PRE);
        mask = new BufferedImage(radius * 2, height, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = mask.createGraphics();
        try {
            Color clear = new Color(0, true);
            Color edge = ColorContrast.alpha(Color.BLACK, .12);
            Color middle = ColorContrast.alpha(Color.BLACK, .78);
            g.setPaint(new LinearGradientPaint(0, 0, 2 * radius, 0,
                    new float[]{0, .13f, .32f, .45f, .55f, .68f, .87f, 1},
                    new Color[]{clear, edge, middle, Color.BLACK, Color.BLACK, middle, edge, clear}));
            g.fillRect(0, 0, mask.getWidth(), height);
            // 字体回退可能增大实际行高，在上下边缘提前收光，避免侵入译文区域。
            g.setComposite(AlphaComposite.DstIn);
            g.setPaint(new LinearGradientPaint(0, 0, 0, height,
                    new float[]{0, .09f, .2f, .8f, .91f, 1},
                    new Color[]{clear, clear, Color.BLACK, Color.BLACK, clear, clear}));
            g.fillRect(0, 0, mask.getWidth(), height);
        } finally {
            g.dispose();
        }
    }

    // 真实逐字的断句处短暂淡出，连续音节之间保持亮度，模拟逐字只在句首句尾收光。
    static float intensity(HighlightLyric timing, double seconds, double progress, int width, int size) {
        if (!(progress > 0 && progress < 1)) return 0;
        if (!timing.isByWord()) return (float) Math.min(1, Math.min(progress, 1 - progress) * width / (size * .38));
        long now = (long) (seconds * 1000);
        int i = timing.binarySearchWordStartIndex(now);
        if (i < 0) return 0;
        long[] starts = timing.getWordStarts(), durations = timing.getWordDurations();
        double elapsed = (double) now - starts[i], remaining = durations[i] - elapsed;
        if (remaining <= 0 || timing.getWordWidths()[i] <= 0) return 0;
        double ramp = Math.min(90, durations[i] * .3);
        double fadeIn = i == 0 || (double) starts[i] - starts[i - 1] > durations[i - 1] ? elapsed / ramp : 1;
        double fadeOut = i + 1 == starts.length || (double) starts[i + 1] - starts[i] > durations[i] ? remaining / ramp : 1;
        return (float) Math.min(1, Math.min(fadeIn, fadeOut));
    }

    // 模糊只在跨块时计算，四周额外采样一圈，防止滤镜在分块边界留下竖线。
    void prepare(TextLayout text, int padding, int baseline, int center) {
        int left = center / STRIDE * STRIDE - radius;
        if (origin == left) return;
        int margin = blur + 1;
        int w = (strip.getWidth() + SCALE - 1) / SCALE + 2 * margin;
        int h = (height + SCALE - 1) / SCALE + 2 * margin;
        BufferedImage small = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = GraphicsUtil.setup(small.createGraphics());
        try {
            g.translate(margin, margin);
            g.scale(1d / SCALE, 1d / SCALE);
            g.setColor(halo);
            text.draw(g, padding - left, baseline);
        } finally {
            g.dispose();
        }
        BufferedImage blurred = GaussianBlurHelper.blur(small, blur);
        g = GraphicsUtil.setup(strip.createGraphics());
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setComposite(AlphaComposite.Src);
            int offset = -margin * SCALE;
            g.drawImage(blurred, offset, offset, w * SCALE, h * SCALE, null);
            g.setComposite(AlphaComposite.SrcOver);
            g.drawImage(blurred, offset, offset, w * SCALE, h * SCALE, null);
            if (core != null) {
                GraphicsUtil.prepareTextLayer(g);
                GraphicsUtil.srcOver(g);
                g.setColor(core);
                text.draw(g, padding - left, baseline);
            }
            origin = left;
        } finally {
            g.dispose();
        }
    }

    // 高光与主体共用同一排版和滚动坐标，截取后再加羽化，避免整句泛光。
    void paint(Graphics2D dest, int center, int start, float intensity) {
        Graphics2D g = spot.createGraphics();
        try {
            g.setComposite(AlphaComposite.Src);
            g.drawImage(strip, origin - center + radius, 0, null);
            g.setComposite(AlphaComposite.DstIn);
            g.drawImage(mask, 0, 0, null);
        } finally {
            g.dispose();
        }
        dest.setComposite(AlphaComposite.SrcOver.derive(intensity));
        dest.drawImage(spot, center - start - radius, 0, null);
    }
}
