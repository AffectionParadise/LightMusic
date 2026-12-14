package net.doge.ui.widget.list.renderer.base;

import com.ibm.icu.text.BreakIterator;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.util.core.collection.MapUtil;

import java.awt.*;
import java.awt.font.*;
import java.text.AttributedString;
import java.util.Locale;
import java.util.Map;

// 原生文本排版，按字符簇回退字体，缓存当前视口附近的排版结果
public final class ListText {
    private Font primary;
    private FontRenderContext lastContext;
    // 不在每次绘制时拼接文本与字体属性，Font 也保留变换及字形属性。
    private record Key(int width, Font font, String text) {}

    private final Map<Key, TextLayout> cache = MapUtil.lruCache(768);

    // 按可见像素截断，保留完整的 Unicode 字符，不解析 HTML 特殊字符
    TextLayout fit(Graphics2D g, String text, Font font, int width) {
        if (width <= 0 || text == null || text.isEmpty()) return null;
        // 同字号也可能更换了字族，只清理与排版相关的缓存
        FontRenderContext context = g.getFontRenderContext();
        if (primary != Fonts.NORMAL || !context.equals(lastContext)) {
            lastContext = context;
            primary = Fonts.NORMAL;
            cache.clear();
        }
        Key key = new Key(width, font, text);
        TextLayout line = cache.get(key);
        if (line != null) return line;
        text = text.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ');
        // 单一字体且能完整显示时不创建 TextMeasurer 及字符属性区间。
        if (font.canDisplayUpTo(text) < 0) {
            line = new TextLayout(text, font, context);
            if (line.getAdvance() <= width) {
                cache.put(key, line);
                return line;
            }
        }
        AttributedString value = SwingText.attributed(text, font);
        TextMeasurer tm = new TextMeasurer(value.getIterator(), context);
        int end = tm.getLineBreakIndex(0, width);
        if (end < text.length()) {
            float dots = new TextLayout("...", font, context).getAdvance();
            if (width < dots) return null;
            end = tm.getLineBreakIndex(0, width - dots);
            BreakIterator it = BreakIterator.getCharacterInstance(Locale.ROOT);
            it.setText(text);
            if (!it.isBoundary(end)) end = it.preceding(end);
            line = new TextLayout(SwingText.attributed(text.substring(0, end) + "...", font).getIterator(), context);
        } else line = tm.getLayout(0, end);
        cache.put(key, line);
        return line;
    }
}
