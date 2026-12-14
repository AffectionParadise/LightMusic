package net.doge.ui.lyrics;

import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ImageSampling;
import net.doge.lyrics.Statement;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.util.core.collection.MapUtil;

import java.awt.*;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;
import java.util.Map;

import static net.doge.infra.image.ScaleUtil.scale;

// 只缓存阅读区附近的文字分块，整首长句不分配等宽的多层位图。
final class DesktopLyricLine {
    private static final int TILE = 512;
    private final Map<Integer, BufferedImage> tiles = MapUtil.lruCache(10);
    private final TextLayout text;
    private final int baseline, padding, size;
    private final boolean rtl;
    final HighlightLyric timing;
    final int width, height;
    private Color sung, pending, light;
    private boolean contrast;
    private DesktopLyricGlow glow;
    private double left;
    private double lastTime = Double.NaN;
    private BufferedImage viewport;
    private double density = 1;

    // 跨屏时只更新像素缓存，沿用逻辑字宽、播放进度和滚动位置。
    void setDensity(double scale) {
        if (density == scale) return;
        density = scale;
        viewport = null;
        tiles.clear();
        glow = null;
    }

    // 主行复用字素布局和逐字时间，副行只有文本，不模拟逐字高亮。
    DesktopLyricLine(String value, Font font, Statement line) {
        LyricTextLayout layout = new LyricTextLayout(value.replace('\n', ' ').replace('\r', ' '), font);
        text = layout.singleLine();
        timing = line == null ? null : new HighlightLyric(line, font, layout);
        rtl = text != null && !text.isLeftToRight();
        size = font.getSize();
        padding = padding(size, line != null);
        width = text == null ? 0 : (int) Math.ceil(Math.max(text.getAdvance(), text.getBounds().getMaxX()));
        baseline = text == null ? 0 : padding + (int) Math.ceil(text.getAscent());
        height = text == null ? 0 : baseline + (int) Math.ceil(text.getDescent()) + padding;
    }

    // 主行给光晕让出边距，副行只需容纳细描边和投影。
    static int padding(int size, boolean primary) {
        return primary ? Math.max(scale(8), Math.round(size * .42f)) : Math.max(scale(4), size / 6);
    }

    // 已唱点保持在阅读区；定位直接落位，减少动态效果时按重叠区间翻页。
    static double offset(double current, int width, int visible, double ratio, double lookAhead,
                         double delta, boolean reduced) {
        int max = width - visible;
        if (max <= 0) return 0;
        double x = width * ratio;
        if (reduced) {
            double page = Math.max(1, visible * .8);
            return Math.max(0, Math.min(max, Math.floor(x / page) * page));
        }
        double target = Math.max(0, Math.min(max, Math.max(x - visible * .61,
                Math.min(width * lookAhead - visible * .57, x - visible * .35))));
        if (!Double.isFinite(delta) || delta < 0 || delta > .32) return target;
        double step = Math.min(visible * 1.6 * delta, Math.max(0, target - current) * (1 - Math.exp(-delta * 16)));
        return Math.min(max, Math.max(x - visible * .75, current + step));
    }

    // 复用裁剪缓冲区，只有仍被遮住的边缘参与淡出。
    void paint(Graphics2D dest, int top, int area, DesktopLyricOptions options, Color active, Color normal, Color light,
               LyricProgress frame, boolean jump, boolean reduced) {
        if (text == null || area <= 2 * padding) return;
        boolean strong = options.background == DesktopLyricOptions.CONTRAST;
        palette(active, normal, light, strong);
        double position = frame.ratio(timing, true, 0);
        double ahead = frame.ratio(timing, true, .12);
        double progress = timing == null ? 0 : options.simulate || timing.isByWord() ? position : frame.ratio(timing, false, 0);
        int visible = Math.min(width, area - 2 * padding);
        left = offset(left, width, visible, position, ahead, jump ? Double.NaN : frame.elapsed - lastTime, reduced);
        lastTime = frame.elapsed;
        int start = rtl ? width - visible - (int) Math.round(left) : (int) Math.round(left);
        int w = visible + 2 * padding;
        setDensity(dest.getTransform().getScaleX());
        int pixels = ImageSampling.pixels(w, density);
        if (viewport == null || viewport.getWidth() != pixels)
            viewport = new BufferedImage(pixels, ImageSampling.pixels(height, density), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = viewport.createGraphics();
        try {
            g.setComposite(AlphaComposite.Clear);
            g.fillRect(0, 0, pixels, viewport.getHeight());
            g.setComposite(AlphaComposite.SrcOver);
            g.scale(density, density);
            int split = padding + (int) Math.round(width * (rtl ? 1 - progress : progress)) - start;
            if (progress <= 0) split = rtl ? w : 0;
            if (progress >= 1) split = rtl ? 0 : w;
            for (int tile = start / TILE; tile <= (start + w - 1) / TILE; tile++) {
                int x = tile * TILE - start;
                drawTile(g, tile, x, 0, Math.min(w, split), !rtl);
                drawTile(g, tile, x, Math.max(0, split), w, rtl);
            }
            g.setClip(null);
            if (!strong && !reduced && timing != null && light.getAlpha() > 0) {
                float intensity = DesktopLyricGlow.intensity(timing, frame.elapsed, progress, width, size);
                if (intensity > 0) {
                    int center = start + split;
                    prepareGlow(center);
                    glow.paint(g, center, start, intensity * light.getAlpha() / 255f);
                }
            }
            int fade = Math.min(w / 3, Math.max(scale(12), Math.min(scale(28), height / 3)));
            if (start > 0) fade(g, 0, fade);
            if (start + visible < width) fade(g, w, -fade);
        } finally {
            g.dispose();
        }
        int x = options.alignment == 0 ? 0 : options.alignment == 2 ? area - w : (area - w) / 2;
        ImageSampling.draw(dest, viewport, x, top - height / 2, w, height);
    }

    // 字色或动态效果变化时只清除分块，不改变已测量的字形位置。
    private void palette(Color active, Color normal, Color halo, boolean strong) {
        if (!active.equals(sung) || !halo.equals(light)) glow = null;
        light = halo;
        if (active.equals(sung) && normal.equals(pending) && contrast == strong) return;
        sung = active;
        pending = normal;
        contrast = strong;
        tiles.clear();
    }

    // 初次高亮或切换主题时才创建局部光辉层。
    private void prepareGlow(int center) {
        if (glow == null) glow = new DesktopLyricGlow(size, height, sung, light, density == 1);
        glow.prepare(text, padding, baseline, center);
    }

    // 后台准备下一行开头的两个颜色层，首帧无须等待投影和描边。
    void warm(Color active, Color normal, Color light, boolean strong, boolean animate) {
        if (text == null) return;
        palette(active, normal, light, strong);
        int index = rtl ? (width + 2 * padding - 1) / TILE : 0;
        tiles.put(index * 2, raster(index, false));
        tiles.put(index * 2 + 1, raster(index, true));
        if (animate && !strong && light.getAlpha() > 0) prepareGlow(padding + (rtl ? width : 0));
    }

    // 不同颜色的字形仅在首次进入视口时生成。
    private void drawTile(Graphics2D g, int index, int x, int a, int b, boolean played) {
        if (a >= b || x >= b || x + TILE <= a) return;
        int key = index * 2 + (played ? 1 : 0);
        BufferedImage image = tiles.get(key);
        if (image == null) {
            image = raster(index, played);
            tiles.put(key, image);
        }
        g.setClip(a, 0, b - a, height);
        ImageSampling.draw(g, image, x, 0, TILE, height);
    }

    // 渐变沿整行坐标取色，跨过分块时保持色相连续。副行与高对比度模式使用纯色。
    private Paint ink(Color color, int x, boolean played) {
        if (contrast || timing == null) return color;
        Color sheen = ColorContrast.mix(color, Color.WHITE, .17);
        if (!played) return new GradientPaint(x, baseline - size, sheen, x, baseline, color);
        Color start = ColorUtil.rotate(sheen, 22);
        return new GradientPaint(x + (rtl ? width : 0), baseline - size, start,
                x + (rtl ? 0 : width), baseline, color);
    }

    // 细轮廓随文字亮度反转，保留轻微的下投影以适应复杂桌面背景。
    private BufferedImage raster(int index, boolean played) {
        BufferedImage image = new BufferedImage(ImageSampling.pixels(TILE, density),
                ImageSampling.pixels(height, density), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = GraphicsUtil.setup(image.createGraphics());
        try {
            g.scale(density, density);
            int x = padding - index * TILE;
            Color color = played ? sung : pending;
            g.setColor(new Color(0, 0, 0, 55));
            text.draw(g, x, baseline + Math.max(1, Math.round(size * .025f)));
            g.setColor(ColorContrast.alpha(ColorContrast.readable(color), contrast ? .56 : .28));
            outline(g, x, contrast ? 2 : 1);
            GraphicsUtil.prepareTextLayer(g);
            GraphicsUtil.srcOver(g);
            g.setPaint(ink(color, x, played));
            text.draw(g, x, baseline);
        } finally {
            g.dispose();
        }
        return image;
    }

    // 平移栅格化字形，避免为超长歌词创建整行矢量轮廓。
    private void outline(Graphics2D g, int x, int distance) {
        text.draw(g, x - distance, baseline);
        text.draw(g, x + distance, baseline);
        text.draw(g, x, baseline - distance);
        text.draw(g, x, baseline + distance);
        if (distance > 1) {
            float diagonal = distance * .7071f;
            text.draw(g, x - diagonal, baseline - diagonal);
            text.draw(g, x + diagonal, baseline - diagonal);
            text.draw(g, x - diagonal, baseline + diagonal);
            text.draw(g, x + diagonal, baseline + diagonal);
        }
    }

    // 在当前行的独立缓冲中衰减透明度，不擦除底衬或其他行。
    private void fade(Graphics2D g, int edge, int delta) {
        g.setComposite(AlphaComposite.DstIn);
        g.setPaint(new GradientPaint(edge, 0, new Color(0, true), edge + delta, 0, Color.BLACK));
        g.fillRect(Math.min(edge, edge + delta), 0, Math.abs(delta), height);
    }
}
