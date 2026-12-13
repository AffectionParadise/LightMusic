package net.doge.ui.lyrics;

import net.doge.infra.image.GraphicsUtil;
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
    private final int baseline, padding;
    private final boolean rtl;
    final HighlightLyric timing;
    final int width, height;
    private Color sung, pending;
    private boolean contrast, glow;
    private double left;
    private double lastTime = Double.NaN;
    private BufferedImage viewport;

    // 主行复用字素布局和逐字时间，副行只有文本，不模拟逐字高亮。
    DesktopLyricLine(String value, Font font, Statement line) {
        LyricTextLayout layout = new LyricTextLayout(value.replace('\n', ' ').replace('\r', ' '), font);
        text = layout.singleLine();
        timing = line == null ? null : new HighlightLyric(line, font, layout);
        rtl = text != null && !text.isLeftToRight();
        padding = Math.max(scale(5), font.getSize() / 8);
        width = text == null ? 0 : (int) Math.ceil(Math.max(text.getAdvance(), text.getBounds().getMaxX()));
        baseline = text == null ? 0 : padding + (int) Math.ceil(text.getAscent());
        height = text == null ? 0 : baseline + (int) Math.ceil(text.getDescent()) + padding;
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
    void paint(Graphics2D dest, int top, int area, int alignment, Color active, Color normal,
               boolean strong, double progress, double position, double ahead, double seconds, boolean jump, boolean reduced) {
        if (text == null || area <= 2 * padding) return;
        palette(active, normal, strong, reduced);
        int visible = Math.min(width, area - 2 * padding);
        left = offset(left, width, visible, position, ahead, jump ? Double.NaN : seconds - lastTime, reduced);
        lastTime = seconds;
        int start = rtl ? width - visible - (int) Math.round(left) : (int) Math.round(left);
        int w = visible + 2 * padding;
        if (viewport == null || viewport.getWidth() != w)
            viewport = new BufferedImage(w, height, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = viewport.createGraphics();
        try {
            g.setComposite(AlphaComposite.Clear);
            g.fillRect(0, 0, w, height);
            g.setComposite(AlphaComposite.SrcOver);
            int split = padding + (int) Math.round(width * (rtl ? 1 - progress : progress)) - start;
            if (progress <= 0) split = rtl ? w : 0;
            if (progress >= 1) split = rtl ? 0 : w;
            for (int tile = start / TILE; tile <= (start + w - 1) / TILE; tile++) {
                int x = tile * TILE - start;
                drawTile(g, tile, x, 0, Math.min(w, split), !rtl);
                drawTile(g, tile, x, Math.max(0, split), w, rtl);
            }
            g.setClip(null);
            int fade = Math.min(w / 3, Math.max(scale(12), Math.min(scale(28), height / 3)));
            if (start > 0) fade(g, 0, fade);
            if (start + visible < width) fade(g, w, -fade);
        } finally {
            g.dispose();
        }
        int x = alignment == 0 ? 0 : alignment == 2 ? area - w : (area - w) / 2;
        dest.drawImage(viewport, x, top - height / 2, null);
    }

    // 字色或动态效果变化时只清除分块，不改变已测量的字形位置。
    private void palette(Color active, Color normal, boolean strong, boolean reduced) {
        boolean useGlow = !strong && !reduced;
        if (active.equals(sung) && normal.equals(pending) && contrast == strong && glow == useGlow) return;
        sung = active;
        pending = normal;
        contrast = strong;
        glow = useGlow;
        tiles.clear();
    }

    // 后台准备下一行开头的两个颜色层，首帧无须等待投影和描边。
    void warm(Color active, Color normal, boolean strong, boolean reduced) {
        if (text == null) return;
        palette(active, normal, strong, reduced);
        int index = rtl ? (width + 2 * padding - 1) / TILE : 0;
        tiles.put(index * 2, raster(index, false));
        tiles.put(index * 2 + 1, raster(index, true));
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
        g.drawImage(image, x, 0, null);
    }

    // 共用深色投影和细描边，高对比度模式加粗轮廓并取消光辉。
    private BufferedImage raster(int index, boolean played) {
        BufferedImage image = new BufferedImage(TILE, height, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = GraphicsUtil.setup(image.createGraphics());
        try {
            int x = padding - index * TILE;
            int stroke = contrast ? 2 : 1;
            if (glow && played) {
                g.setColor(new Color(sung.getRed(), sung.getGreen(), sung.getBlue(), 22));
                outline(g, x, Math.max(2, padding / 2));
            }
            Color color = played ? sung : pending;
            g.setColor(new Color(0, 0, 0, 65));
            text.draw(g, x, baseline + stroke + 1);
            g.setColor(ColorContrast.alpha(ColorContrast.readable(color), contrast ? .56 : .45));
            outline(g, x, stroke);
            g.setColor(color);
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
