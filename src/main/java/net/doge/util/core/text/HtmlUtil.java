package net.doge.util.core.text;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Entities;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.NodeTraversor;
import org.jsoup.select.NodeVisitor;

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
        return collectText(parentElement, true);
    }

    /**
     * 去掉字符串中所有 HTML 标签，并将转义后的符号还原
     *
     * @param html
     * @return
     */
    public static String strip(String html) {
        if (StringUtil.isEmpty(html)) return html;
        return collectText(Jsoup.parseBodyFragment(html).body(), false);
    }

    // 迭代遍历节点，深层嵌套也只构建一次结果字符串。
    private static String collectText(Element root, boolean pretty) {
        StringBuilder result = new StringBuilder();
        NodeTraversor.traverse(new NodeVisitor() {
            @Override
            public void head(Node node, int depth) {
                if (!(node instanceof TextNode)) return;
                TextNode text = (TextNode) node;
                result.append(pretty ? text.text() : text.getWholeText().replace('\u00A0', ' '));
            }

            @Override
            public void tail(Node node, int depth) {
                if (depth == 0 || !(node instanceof Element)) return;
                String name = ((Element) node).normalName();
                if ("br".equals(name) || pretty && ("li".equals(name) || "p".equals(name) || "dd".equals(name)))
                    result.append('\n');
            }
        }, root);
        return result.toString();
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
