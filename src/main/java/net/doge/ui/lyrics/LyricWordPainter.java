package net.doge.ui.lyrics;

import net.doge.ui.theme.ThemeManager;
import net.doge.util.core.collection.MapUtil;

import java.awt.*;
import java.awt.font.TextHitInfo;
import java.awt.font.TextLayout;
import java.awt.geom.Rectangle2D;
import java.util.Arrays;
import java.util.Map;

// 仅在当前句和正在回落的上一句保留少量行轮廓。字形和渐变在最终画布上绘制，光晕独立合成。
final class LyricWordPainter {
    private final HighlightLyric timing;
    private final Map<TextLayout, Row> rows = MapUtil.lruCache(4);
    private final int size;
    private DesktopLyricGlow glow;
    private TextLayout glowLine;
    private Color glowColor;
    private float remainingLift = 1;

    LyricWordPainter(HighlightLyric timing) {
        this.timing = timing;
        size = timing.getLabelFont().getSize();
    }

    // 退场时按换句进度收回最后一帧的位移，保留原始采样，避免逐帧相乘。
    void setRemainingLift(float remainingLift) {
        this.remainingLift = remainingLift;
    }

    // 按本行字素边界截取时间段，跨行的同一个词共用一次位移。
    private final class Row {
        final int first;
        final float[] edges;
        Shape outline;

        Row(TextLayout text, int[] offsets, int from, int to) {
            int[] clusters = timing.getWordClusters();
            int a = Arrays.binarySearch(clusters, from), b = Arrays.binarySearch(clusters, to);
            first = a >= 0 ? a : -a - 2;
            int end = b >= 0 ? b : -b - 1;
            edges = new float[end - first + 1];
            edges[edges.length - 1] = text.getAdvance();
            for (int i = 1; i < edges.length - 1; i++) {
                int index = offsets[clusters[first + i]] - offsets[from];
                float x = text.getCaretInfo(TextHitInfo.leading(index))[0];
                edges[i] = Math.clamp(text.isLeftToRight() ? x : text.getAdvance() - x, edges[i - 1], text.getAdvance());
            }
        }
    }

    // 静止文字合并绘制，只有移动中的片段使用亚像素轮廓，避免反复缩放整句位图。
    void paint(Graphics2D canvas, TextLayout text, int[] offsets, int from, int to, float left, float base,
               float played, Color highlight) {
        if (remainingLift == 0 || timing.isMixedDirections() || timing.wordDrops.length == 0) {
            text.draw(canvas, left, base);
            return;
        }
        Row row = rows.get(text);
        if (row == null) {
            row = new Row(text, offsets, from, to);
            rows.put(text, row);
        }
        float[] edges = row.edges;
        int count = edges.length - 1;
        if (remainingLift == 1) {
            for (int i = 0; i < count; i++) {
                float opacity = timing.getWordGlowOpacities()[row.first + i];
                if (opacity > 0 && played >= edges[i] && played <= edges[i + 1])
                    paintGlow(canvas, text, left, base + timing.wordDrops[row.first + i], played, highlight, opacity);
            }
        }
        for (int i = 0, end; i < count; i = end) {
            float shift = timing.wordDrops[row.first + i];
            end = i + 1;
            while (end < count && timing.wordDrops[row.first + end] == shift) end++;
            shift *= remainingLift;
            if (i == 0 && end == count && shift == 0) {
                text.draw(canvas, left, base);
                return;
            }
            float x = text.isLeftToRight() ? edges[i] : text.getAdvance() - edges[end];
            float width = edges[end] - edges[i];
            if (width <= 0) continue;
            var g = (Graphics2D) canvas.create();
            try {
                g.clip(new Rectangle2D.Float(left + x, base - text.getAscent() - size, width,
                        text.getAscent() + text.getDescent() + 2 * size));
                if (shift == 0) text.draw(g, left, base);
                else {
                    if (row.outline == null) row.outline = text.getOutline(null);
                    // 移动渐变的坐标原点时保持高亮边界在画布上的位置。
                    g.translate(left, base + shift);
                    if (canvas.getPaint() instanceof GradientPaint fade)
                        g.setPaint(new GradientPaint((float) fade.getPoint1().getX() - left, 0, fade.getColor1(),
                                (float) fade.getPoint2().getX() - left, 0, fade.getColor2()));
                    g.fill(row.outline);
                }
            } finally {
                g.dispose();
            }
        }
    }

    // 仅复用桌面歌词的羽化光层，正文始终由上层的原生字形覆盖。
    private void paintGlow(Graphics2D canvas, TextLayout text, float left, float base, float played,
                           Color highlight, float strength) {
        Color color = ThemeManager.target().glow;
        int padding = Math.round(size * .42f);
        int baseline = padding + (int) Math.ceil(text.getAscent());
        if (glowLine != text || !color.equals(glowColor)) {
            glowLine = text;
            glowColor = color;
            glow = new DesktopLyricGlow(size, baseline + (int) Math.ceil(text.getDescent()) + padding, highlight, color, false);
        }
        int center = Math.round(text.isLeftToRight() ? played : text.getAdvance() - played);
        glow.prepare(text, 0, baseline, center);
        var g = (Graphics2D) canvas.create();
        try {
            g.translate(left, base - baseline);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            float alpha = g.getComposite() instanceof AlphaComposite c ? c.getAlpha() : 1;
            glow.paint(g, center, 0, strength * alpha * color.getAlpha() / 255f);
        } finally {
            g.dispose();
        }
    }
}
