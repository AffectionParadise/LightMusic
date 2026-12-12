package net.doge.util.core.text;

import net.doge.util.core.StringUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Entities;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

/**
 * @author Doge
 * @description HTML 工具类
 * @date 2020/12/15
 */
public class HtmlUtil {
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
}
