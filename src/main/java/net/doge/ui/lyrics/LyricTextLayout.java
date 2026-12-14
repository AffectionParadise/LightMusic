package net.doge.ui.lyrics;

import com.ibm.icu.text.BreakIterator;
import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;

import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.text.AttributedString;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.*;

/**
 * 按字素簇选字和换行，宽度变化时复用已测量的文本。
 */
public final class LyricTextLayout {
    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
    private static final Map<String, Font> FALLBACK_FONTS = new ConcurrentHashMap<>();
    private final String text;
    private final int[] offsets;
    private final Font[] fonts;
    private final float[] advances;
    private final boolean[] softBreaks;
    private final int baseline;
    private final int lineHeight;
    private TextLayout single;
    private int wrapWidth;
    private int[] lineEnds;
    private WrappedIcon icon;
    private int iconAlignment;

    // 回退字体的优先级取决于当前界面字体
    public static void clearFontCache() {
        FALLBACK_FONTS.clear();
    }

    public LyricTextLayout(String text, Font primary) {
        this.text = text;
        int length = text.length();
        BreakIterator graphemes = BreakIterator.getCharacterInstance(Locale.ROOT);
        graphemes.setText(text);
        int[] boundaries = new int[length + 1];
        int count = 0;
        for (int end = graphemes.next(); end != BreakIterator.DONE; end = graphemes.next()) boundaries[++count] = end;
        offsets = Arrays.copyOf(boundaries, count + 1);
        fonts = new Font[count];
        advances = new float[count + 1];
        softBreaks = new boolean[count + 1];
        BreakIterator breaks = BreakIterator.getLineInstance(Locale.ROOT);
        breaks.setText(text);
        int softBreak = breaks.first();
        Map<Font, Font> sizedFallbacks = new HashMap<>();
        float ascent = primary.getLineMetrics("Ag", FRC).getAscent();
        float descent = primary.getLineMetrics("Ag", FRC).getDescent();
        for (int i = 0; i < count; i++) {
            int start = offsets[i], end = offsets[i + 1];
            while (softBreak != BreakIterator.DONE && softBreak < end) softBreak = breaks.next();
            softBreaks[i + 1] = softBreak == end;
            Font font = primary;
            if (!SwingText.canDisplay(primary, text, start, end)) {
                Font fallback = fallbackFont(text.substring(start, end));
                font = sizedFallbacks.computeIfAbsent(fallback, face -> face.deriveFont(primary.getSize2D()));
            }
            fonts[i] = font;
            advances[i + 1] = advances[i] + (hardBreak(i) ? 0 : (float) font.getStringBounds(text, start, end, FRC).getWidth());
        }
        for (Font font : sizedFallbacks.values()) {
            ascent = Math.max(ascent, font.getLineMetrics("Ag", FRC).getAscent());
            descent = Math.max(descent, font.getLineMetrics("Ag", FRC).getDescent());
        }
        baseline = (int) Math.ceil(ascent);
        lineHeight = baseline + (int) Math.ceil(descent);
    }

    private static Font fallbackFont(String cluster) {
        if (FALLBACK_FONTS.size() >= 4096) FALLBACK_FONTS.clear();
        return FALLBACK_FONTS.computeIfAbsent(cluster, text ->
                SwingText.findDisplayFont(text, 0, text.length(), Fonts.NORMAL));
    }

    private boolean hardBreak(int index) {
        char c = text.charAt(offsets[index]);
        return c == '\r' || c == '\n' || c == '\u000B' || c == '\f' || c == '\u0085' || c == '\u2028' || c == '\u2029';
    }

    public int clusterCount() {
        return fonts.length;
    }

    // 时间标记落入字素簇内部时，将整个字形留给前一个时间段
    public int clusterAtOrAfter(int textOffset) {
        int index = Arrays.binarySearch(offsets, textOffset);
        return index >= 0 ? index : -index - 1;
    }

    public TextLayout singleLine() {
        if (single == null) single = shape(0, fonts.length);
        return single;
    }

    public int[] caretPositions(TextLayout layout) {
        int[] position = new int[offsets.length];
        float advance = layout.getAdvance();
        position[fonts.length] = Math.round(advance);
        boolean ordered = true;
        for (int i = 1; i < fonts.length; i++) {
            float x = layout.getCaretInfo(java.awt.font.TextHitInfo.leading(offsets[i]))[0];
            position[i] = Math.round(layout.isLeftToRight() ? x : advance - x);
            ordered &= position[i] >= position[i - 1] && position[i] <= position[fonts.length];
        }
        if (!ordered && advances[fonts.length] > 0) {
            for (int i = 1; i < fonts.length; i++)
                position[i] = Math.round(advance * (advances[i] / advances[fonts.length]));
        }
        return position;
    }

    private TextLayout shape(int first, int last) {
        if (first == last) return null;
        int start = offsets[first];
        AttributedString line = new AttributedString(text.substring(start, offsets[last]));
        for (int i = first, j = first + 1; i < last; i = j, j++) {
            while (j < last && fonts[i].equals(fonts[j])) j++;
            line.addAttribute(TextAttribute.FONT, fonts[i], offsets[i] - start, offsets[j] - start);
        }
        return new TextLayout(line.getIterator(), FRC);
    }

    private void wrap(int width) {
        if (lineEnds != null && wrapWidth == width) return;
        wrapWidth = width;
        icon = null;
        int count = fonts.length;
        int[] ends = new int[count + 1];
        int rows = 0, start = 0;
        while (start < count) {
            int i = start, breakAt = start;
            while (i < count && !hardBreak(i) && (i == start || advances[i + 1] - advances[start] <= width)) {
                i++;
                if (softBreaks[i]) breakAt = i;
            }
            if (i < count && hardBreak(i)) i++;
            else if (i < count && breakAt > start) i = breakAt;
            ends[rows++] = i;
            start = i;
        }
        if (count > 0 && hardBreak(count - 1)) ends[rows++] = count;
        lineEnds = Arrays.copyOf(ends, rows);
    }

    // 桌面副行只在自然断点换一次，剩余超宽部分交给独立视口。
    String[] subtitleLines(int width) {
        if (singleLine() == null || singleLine().getAdvance() <= width) return new String[]{text};
        int best = 0;
        for (int i = 1; i < fonts.length && advances[i] <= width; i++) {
            if (softBreaks[i]) best = offsets[i];
        }
        return best == 0 ? new String[]{text} : new String[]{text.substring(0, best).trim(), text.substring(best).trim()};
    }

    public int getWrappedHeight(int width) {
        wrap(width);
        return lineEnds.length * lineHeight;
    }

    // 缩放期间沿用最大字号确定的断行
    public boolean wrapsAt(int width) {
        wrap(width);
        return lineEnds.length > 1;
    }

    // 只有进入可见区域的歌词才生成实际绘制所需的行布局
    public Icon getIcon(int width, int alignment) {
        return getWrappedIcon(width, alignment);
    }

    // 在已排版的多行上延续同一条逐字高亮进度
    public Icon getHighlightedIcon(int width, int alignment, Color highlight, Color unplayed, double progress) {
        return getHighlightedIcon(width, alignment, highlight, unplayed, progress, null);
    }

    // 复用普通行的原生排版，动效只改变绘制位置，不改变断行和占位。
    Icon getHighlightedIcon(int width, int alignment, Color highlight, Color unplayed, double progress, LyricWordPainter words) {
        WrappedIcon layout = getWrappedIcon(width, alignment);
        return new Icon() {
            @Override
            public int getIconWidth() {
                return layout.getIconWidth();
            }

            @Override
            public int getIconHeight() {
                return layout.getIconHeight();
            }

            @Override
            public void paintIcon(Component component, Graphics g, int x, int y) {
                layout.paint(g, x, y, highlight, unplayed, progress, words);
            }
        };
    }

    private WrappedIcon getWrappedIcon(int width, int alignment) {
        wrap(width);
        if (icon != null && iconAlignment == alignment) return icon;
        TextLayout[] lines = new TextLayout[lineEnds.length];
        int first = 0, visibleWidth = 0;
        for (int i = 0; i < lines.length; i++) {
            int end = lineEnds[i];
            int last = end > first && hardBreak(end - 1) ? end - 1 : end;
            lines[i] = first == 0 && last == fonts.length ? singleLine() : shape(first, last);
            if (lines[i] != null) visibleWidth = Math.max(visibleWidth, (int) Math.ceil(lines[i].getAdvance()));
            first = end;
        }
        iconAlignment = alignment;
        return icon = new WrappedIcon(lines, Math.min(width, visibleWidth), alignment);
    }

    private final class WrappedIcon implements Icon {
        private final TextLayout[] lines;
        private final int[] ends = lineEnds;
        private final float[] lineAdvances;
        private final int width, alignment;

        WrappedIcon(TextLayout[] lines, int width, int alignment) {
            this.lines = lines;
            this.width = width;
            this.alignment = alignment;
            lineAdvances = new float[lines.length + 1];
            for (int i = 0; i < lines.length; i++) {
                lineAdvances[i + 1] = lineAdvances[i] + (lines[i] == null ? 0 : lines[i].getAdvance());
            }
        }

        @Override
        public int getIconWidth() {
            return width;
        }

        @Override
        public int getIconHeight() {
            return lines.length * lineHeight;
        }

        @Override
        public void paintIcon(Component component, Graphics g, int x, int y) {
            paint(g, x, y, component.getForeground(), component.getForeground(), 0, null);
        }

        private void paint(Graphics g, int x, int y, Color highlight, Color unplayed, double progress, LyricWordPainter words) {
            Graphics2D canvas = GraphicsUtil.setup(g.create());
            canvas.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            int margin = words == null ? 0 : lineHeight / 2;
            canvas.clipRect(x, y - margin, width, getIconHeight() + margin * 2);
            double played = progress * lineAdvances[lines.length];
            for (int i = 0; i < lines.length; i++) {
                TextLayout line = lines[i];
                if (line == null) continue;
                float advance = line.getAdvance(), remaining = Math.max(0, width - advance);
                float offset = alignment == SwingConstants.RIGHT ? remaining : alignment == SwingConstants.CENTER ? remaining / 2 : 0;
                float left = x + offset, top = y + i * lineHeight;
                if (played >= lineAdvances[i + 1]) canvas.setColor(highlight);
                else if (played <= lineAdvances[i]) canvas.setColor(unplayed);
                else {
                    float amount = (float) (played - lineAdvances[i]);
                    float edge = line.isLeftToRight() ? left + amount : left + advance - amount;
                    float fade = Math.max(1, lineHeight / 2f);
                    canvas.setPaint(new GradientPaint(edge, 0, highlight,
                            edge + (line.isLeftToRight() ? fade : -fade), 0, unplayed));
                }
                if (words == null) line.draw(canvas, left, top + baseline);
                else {
                    int start = i == 0 ? 0 : ends[i - 1], end = ends[i];
                    if (end > start && hardBreak(end - 1)) end--;
                    words.paint(canvas, line, offsets, start, end, left, top + baseline,
                            (float) (played - lineAdvances[i]), highlight);
                }
            }
            canvas.dispose();
        }
    }
}
