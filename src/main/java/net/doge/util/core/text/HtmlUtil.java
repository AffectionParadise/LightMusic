package net.doge.util.core.text;

import com.ibm.icu.lang.UCharacter;
import com.ibm.icu.lang.UProperty;
import com.ibm.icu.text.BreakIterator;
import net.doge.constant.core.ui.Fonts;
import net.doge.util.core.StringUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Entities;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author Doge
 * @description HTML 工具类
 * @date 2020/12/15
 */
public class HtmlUtil {
    private static final Font LOGICAL_FONT = new Font(Font.DIALOG, Font.PLAIN, 12);
    private static final Map<Locale, Map<Font, String>> SWING_FONT_FAMILIES = new ConcurrentHashMap<>();

    /**
     * 从元素提取文本，替换 <br><li><p><dd> 为 \n
     *
     * @param parentElement
     * @return
     */
    public static String getPrettyText(Element parentElement) {
        if (parentElement == null) return "";
        StringBuilder sb = new StringBuilder();
        for (Node child : parentElement.childNodes()) {
            if (child instanceof TextNode) {
                sb.append(((TextNode) child).text());
            } else if (child instanceof Element) {
                Element childElement = (Element) child;
                sb.append(getPrettyText(childElement));
                String s = childElement.tag().getName().toLowerCase();
                if ("br".equals(s) || "li".equals(s) || "p".equals(s) || "dd".equals(s)) sb.append("\n");
            }
        }
        return sb.toString();
    }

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

    // 设置字族，字号和颜色由控件继承
    private static void appendFontStyle(StringBuilder html, Font font, boolean noAutoWrap) {
        Locale locale = Locale.getDefault();
        String family = SWING_FONT_FAMILIES.computeIfAbsent(locale, key -> new ConcurrentHashMap<>())
                .computeIfAbsent(font, key -> resolveSwingFontFamily(key, locale))
                .replace("\\", "\\\\").replace("'", "\\'");
        html.append(" style=\"font-family:'").append(escape(family).replace("\"", "&quot;")).append("';");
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

    // 优先使用能覆盖整个字符簇的字体，找不到时保留基字符的字体
    private static Font findDisplayFont(String text, int start, int end, Font currentFont) {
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
            int offset = remaining;
            while (offset < end) {
                int codePoint = text.codePointAt(offset);
                if (needsGlyph(codePoint) && !font.canDisplay(codePoint)) break;
                offset += Character.charCount(codePoint);
            }
            if (offset == end) return font;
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
     * 去掉字符串中所有 HTML 标签，并将转义后的符号还原
     *
     * @param html
     * @return
     */
    public static String strip(String html) {
        if (StringUtil.isEmpty(html)) return html;
        StringBuilder result = new StringBuilder();
        appendText(Jsoup.parseBodyFragment(html).body(), result);
        return result.toString();
    }

    private static void appendText(Node node, StringBuilder result) {
        if (node instanceof TextNode) {
            // Jsoup 已解码 &amp;、&lt;、&#39; 等实体，另将 &nbsp; 转为普通空格
            result.append(((TextNode) node).getWholeText().replace('\u00A0', ' '));
            return;
        }
        // 支持 <br>、<br/>、<br />、<BR> 以及带属性的 <br>
        if (node instanceof Element && "br".equalsIgnoreCase(((Element) node).tagName())) {
            result.append('\n');
            return;
        }
        for (Node child : node.childNodes()) {
            appendText(child, result);
        }
    }

    /**
     * 转义 HTML 特殊字符
     *
     * @param text
     * @return
     */
    public static String escape(String text) {
        if (StringUtil.isEmpty(text)) return text;
        return Entities.escape(text);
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
            FontMetrics fm = metrics.computeIfAbsent(currentFont, font -> label.getFontMetrics(font.deriveFont((float) fontSize)));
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
