package net.doge.ui.typography;

import com.ibm.icu.lang.UCharacter;
import com.ibm.icu.lang.UProperty;
import com.ibm.icu.text.BreakIterator;
import net.doge.util.core.text.HtmlUtil;
import net.doge.util.core.text.StringUtil;
import org.jsoup.nodes.Entities;

import javax.swing.*;
import java.awt.*;
import java.awt.font.TextAttribute;
import java.text.AttributedString;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author Doge
 * @description Swing 字形回退、宽度测量与换行
 * @date 2020/12/15
 */
public final class SwingText {
    private static final Font LOGICAL_FONT = new Font(Font.DIALOG, Font.PLAIN, 12);
    private static final Map<Locale, Map<Font, String>> SWING_FONT_FAMILIES = new ConcurrentHashMap<>();

    // 按默认空格与折行规则为纯文本应用字体回退
    public static String renderFontFallback(String text) {
        return renderFontFallback(text, false, false);
    }

    /**
     * 生成适合 Swing 的 HTML，为文本中的完整字符簇选择回退字体
     *
     * @param text       待显示的纯文本
     * @param withSpace  是否将普通空格转义为不间断空格
     * @param noAutoWrap 是否禁止自动折行，原文换行仍会显示
     * @return 转义后的 Swing HTML，空文本原样返回
     */
    public static String renderFontFallback(String text, boolean withSpace, boolean noAutoWrap) {
        if (StringUtil.isEmpty(text)) return text;
        Font defaultFont = Fonts.NORMAL != null ? Fonts.NORMAL : LOGICAL_FONT;
        Font currentFont = defaultFont;
        StringBuilder html = new StringBuilder(text.length() + 64);
        html.append("<html><div");
        appendFontStyle(html, defaultFont, noAutoWrap);
        BreakIterator breaks = BreakIterator.getCharacterInstance(Locale.ROOT);
        breaks.setText(text);
        for (int start = breaks.first(), end = breaks.next(); end != BreakIterator.DONE; start = end, end = breaks.next()) {
            if (isLineBreak(text.codePointAt(start))) {
                if (currentFont != defaultFont) html.append("</span>");
                currentFont = defaultFont;
                html.append("<br>");
                continue;
            }
            Font font = findDisplayFont(text, start, end, currentFont);
            if (font != currentFont) {
                if (currentFont != defaultFont) html.append("</span>");
                if (font != defaultFont) appendFontStyle(html.append("<span"), font, noAutoWrap);
                currentFont = font;
            }
            for (int offset = start; offset < end; ) {
                int codePoint = text.codePointAt(offset);
                appendHtmlCodePoint(html, codePoint, withSpace);
                offset += Character.charCount(codePoint);
            }
        }
        if (currentFont != defaultFont) html.append("</span>");
        return html.append("</div></html>").toString();
    }

    // 只解析本类生成的标记，恢复原文后按新字体重新选择字形回退
    public static String refreshFontFallback(String html) {
        if (html == null || !html.startsWith("<html><div style=\"font-family:'") || !html.endsWith("</div></html>"))
            return html;
        int start = html.indexOf('>', 6);
        String body = html.substring(start + 1, html.length() - "</div></html>".length());
        String plain = body.replaceAll("</?span[^>]*>", "").replace("<br>", "\n");
        boolean withSpace = body.contains("&nbsp;") && !plain.contains(" ");
        if (withSpace) plain = plain.replace("&nbsp;", " ");
        return renderFontFallback(Entities.unescape(plain), withSpace, html.substring(0, start).contains("white-space:nowrap"));
    }

    // 设置字族，字号和颜色由控件继承
    private static void appendFontStyle(StringBuilder html, Font font, boolean noAutoWrap) {
        Locale locale = Locale.getDefault();
        String family = SWING_FONT_FAMILIES.computeIfAbsent(locale, key -> new ConcurrentHashMap<>())
                .computeIfAbsent(font, key -> resolveSwingFontFamily(key, locale))
                .replace("\\", "\\\\").replace("'", "\\'");
        html.append(" style=\"font-family:'").append(HtmlUtil.escape(family).replace("\"", "&quot;")).append("';");
        if (noAutoWrap) html.append("white-space:nowrap;");
        html.append("\">");
    }

    // Swing HTML 会按名称重新查找字体，选择能解析回原字面的名称
    private static String resolveSwingFontFamily(Font font, Locale locale) {
        String family = font.getFamily(locale);
        String face = font.getFontName(Locale.ENGLISH);
        String[] candidates = {family, font.getName(), font.getFamily(Locale.ENGLISH), face};
        for (String candidate : candidates) {
            Font resolved = new Font(candidate, font.getStyle(), font.getSize());
            if (resolved.getFontName(Locale.ENGLISH).equals(face)) return candidate;
        }
        return family;
    }

    // 为画布文本按完整字素分配字体，避免拆散组合字符和表情。
    public static AttributedString attributed(String text, Font font) {
        AttributedString result = new AttributedString(text);
        if (text.isEmpty()) return result;
        result.addAttribute(TextAttribute.FONT, font);
        if (font.canDisplayUpTo(text) < 0) return result;
        BreakIterator it = BreakIterator.getCharacterInstance(Locale.ROOT);
        it.setText(text);
        // 相邻字符簇使用同一回退字体时合并属性区间，避免逐字拆分和复制长文本。
        Font primary = Fonts.NORMAL, current = primary;
        int runStart = 0;
        for (int start = it.first(), end = it.next(); end != BreakIterator.DONE; start = end, end = it.next()) {
            Font next = findDisplayFont(text, start, end, current);
            if (next == current) continue;
            if (current != primary)
                result.addAttribute(TextAttribute.FONT, current.deriveFont(font.getStyle(), font.getSize2D()), runStart, start);
            current = next;
            runStart = start;
        }
        if (current != primary)
            result.addAttribute(TextAttribute.FONT, current.deriveFont(font.getStyle(), font.getSize2D()), runStart, text.length());
        return result;
    }

    // 确认字体覆盖区间内所有需要绘制的码点。
    public static boolean canDisplay(Font font, String text, int start, int end) {
        for (int i = start; i < end; ) {
            int codePoint = text.codePointAt(i);
            if (needsGlyph(codePoint) && !font.canDisplay(codePoint)) return false;
            i += Character.charCount(codePoint);
        }
        return true;
    }

    // 优先使用能覆盖整个字符簇的字体，找不到时保留基字符的字体
    public static Font findDisplayFont(String text, int start, int end, Font currentFont) {
        int first = start;
        while (first < end) {
            int codePoint = text.codePointAt(first);
            if (needsGlyph(codePoint)) break;
            first += Character.charCount(codePoint);
        }
        if (first == end) return currentFont;

        int base = text.codePointAt(first);
        int remaining = first + Character.charCount(base);
        Font baseFont = null;
        for (Font font : Fonts.TYPES) {
            if (font == null || !font.canDisplay(base)) continue;
            if (baseFont == null) baseFont = font;
            if (canDisplay(font, text, remaining, end)) return font;
        }
        return baseFont != null ? baseFont : (Fonts.NORMAL != null ? Fonts.NORMAL : LOGICAL_FONT);
    }

    // 连接符、变体选择符和方向控制符随字符簇保留，无需各自具有字形
    private static boolean needsGlyph(int codePoint) {
        return !Character.isISOControl(codePoint)
                && !UCharacter.hasBinaryProperty(codePoint, UProperty.DEFAULT_IGNORABLE_CODE_POINT);
    }

    // 识别 Windows、Unix 和 Unicode 的显式换行
    private static boolean isLineBreak(int codePoint) {
        return codePoint == '\n' || codePoint == '\r' || codePoint == '\u000B' || codePoint == '\f'
                || codePoint == '\u0085' || codePoint == '\u2028' || codePoint == '\u2029';
    }

    // 转义纯文本中的 HTML 字符，并替换无效的 UTF-16 代理项和控制字符
    private static void appendHtmlCodePoint(StringBuilder html, int codePoint, boolean withSpace) {
        switch (codePoint) {
            case ' ':
                html.append(withSpace ? "&nbsp;" : " ");
                break;
            case '<':
                html.append("&lt;");
                break;
            case '>':
                html.append("&gt;");
                break;
            case '&':
                html.append("&amp;");
                break;
            case '"':
                html.append("&quot;");
                break;
            case '\'':
                html.append("&#39;");
                break;
            case '\t':
                html.append(withSpace ? "&nbsp;&nbsp;&nbsp;&nbsp;" : "\t");
                break;
            case '\u00A0':
                html.append("&nbsp;");
                break;
            default:
                if (Character.isISOControl(codePoint)
                        || codePoint >= Character.MIN_SURROGATE && codePoint <= Character.MAX_SURROGATE)
                    html.append('\uFFFD');
                else html.appendCodePoint(codePoint);
        }
    }

    /**
     * 按回退字体的实际宽度截断单行，并保留完整字符簇
     *
     * @param text
     * @param width
     * @param component
     * @return
     */
    public static String shortenLineToWidth(String text, int width, JComponent component) {
        if (width <= 0 || StringUtil.isEmpty(text)) return "";
        Font normal = component.getFont();
        String suffix = "...";
        int suffixWidth = component.getFontMetrics(normal).stringWidth(suffix);
        Map<Font, FontMetrics> metrics = new HashMap<>();
        Font font = Fonts.NORMAL != null ? Fonts.NORMAL : LOGICAL_FONT;
        BreakIterator clusters = BreakIterator.getCharacterInstance(Locale.ROOT);
        clusters.setText(text);
        int used = 0, cut = 0;
        for (int start = clusters.first(), end = clusters.next(); end != BreakIterator.DONE; start = end, end = clusters.next()) {
            font = findDisplayFont(text, start, end, font);
            FontMetrics fm = metrics.computeIfAbsent(font, key -> component.getFontMetrics(key.deriveFont((float) normal.getSize())));
            used += fm.stringWidth(text.substring(start, end));
            if (used <= width - suffixWidth) cut = end;
            if (used > width) return width < suffixWidth ? "" : text.substring(0, cut).trim() + suffix;
        }
        return text;
    }

    /**
     * 按默认字号测宽，在返回的纯文本中插入换行
     *
     * @param text
     * @param thresholdWidth
     * @return
     */
    public static String wrapLineByWidth(String text, int thresholdWidth) {
        return wrapLineByWidth(text, thresholdWidth, Fonts.FONT_SIZE);
    }

    /**
     * 使用与字体回退渲染相同的字符簇边界和字体顺序测宽
     *
     * @param text
     * @param thresholdWidth
     * @param fontSize
     * @return
     */
    public static String wrapLineByWidth(String text, int thresholdWidth, int fontSize) {
        return wrapLineByWidth(text, thresholdWidth, fontSize, Font.PLAIN);
    }

    // 标题使用实际字重测量，避免粗体和常规字体宽度不同导致尾字被截断。
    public static String wrapLineByWidth(String text, int thresholdWidth, int fontSize, int style) {
        if (thresholdWidth <= 0 || StringUtil.isEmpty(text)) return text;
        StringBuilder wrapped = new StringBuilder(text.length());
        int lineWidth = 0;
        int lineStart = 0;
        int breakAt = -1;
        int widthAtBreak = 0;
        JLabel label = new JLabel();
        Map<Font, FontMetrics> metrics = new HashMap<>();
        Font defaultFont = Fonts.NORMAL != null ? Fonts.NORMAL : LOGICAL_FONT;
        Font currentFont = defaultFont;
        BreakIterator breaks = BreakIterator.getCharacterInstance(Locale.ROOT);
        breaks.setText(text);
        BreakIterator lines = BreakIterator.getLineInstance(Locale.ROOT);
        lines.setText(text);
        int softBreak = lines.first();
        for (int start = breaks.first(), end = breaks.next(); end != BreakIterator.DONE; start = end, end = breaks.next()) {
            if (isLineBreak(text.codePointAt(start))) {
                wrapped.append(text, lineStart, end);
                lineStart = end;
                lineWidth = 0;
                breakAt = -1;
                currentFont = defaultFont;
                continue;
            }
            while (softBreak != BreakIterator.DONE && softBreak < start) softBreak = lines.next();
            if (softBreak == start && start > lineStart) {
                breakAt = start;
                widthAtBreak = lineWidth;
            }
            currentFont = findDisplayFont(text, start, end, currentFont);
            FontMetrics fm = metrics.computeIfAbsent(currentFont, font -> label.getFontMetrics(font.deriveFont(style, (float) fontSize)));
            int clusterWidth = fm.stringWidth(text.substring(start, end));
            if (lineWidth > 0 && lineWidth + clusterWidth > thresholdWidth) {
                int split = breakAt > lineStart && lineWidth - widthAtBreak + clusterWidth <= thresholdWidth ? breakAt : start;
                wrapped.append(text, lineStart, split).append('\n');
                lineWidth = split == start ? 0 : lineWidth - widthAtBreak;
                lineStart = split;
                breakAt = -1;
            }
            lineWidth += clusterWidth;
        }
        return wrapped.append(text, lineStart, text.length()).toString();
    }
}
