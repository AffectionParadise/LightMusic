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
    private final Map<String, TextLayout> cache = MapUtil.lruCache(512);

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
        String key = width + "/" + font.getName() + "/" + font.getStyle() + "/" + font.getSize2D() + "/" + text;
        TextLayout line = cache.get(key);
        if (line != null) return line;
        text = text.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ');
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
