package net.doge.util.core.text;

import cn.hutool.core.util.StrUtil;
import com.ibm.icu.text.BreakIterator;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * @author Doge
 * @description 字符串工具类
 * @date 2020/12/15
 */
public class StringUtil {
    private static final Pattern WHITESPACE = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);
    private static final String ELLIPSIS = "...";

    /**
     * 判断字符串是否为 null 或 ""
     *
     * @param s
     * @return
     */
    public static boolean isEmpty(String s) {
        return s == null || s.isEmpty();
    }

    /**
     * 判断字符串是否不为 null 和 ""
     *
     * @param s
     * @return
     */
    public static boolean notEmpty(String s) {
        return !isEmpty(s);
    }

    /**
     * 从某位置插入
     *
     * @param s
     * @return
     */
    public static String insert(String s, int index, String content) {
        StringBuilder sb = new StringBuilder(s);
        sb.insert(index, content);
        return sb.toString();
    }

    /**
     * 替换某范围内的字符串为新串
     *
     * @param s
     * @param start
     * @param len
     * @param content
     * @return
     */
    public static String replace(String s, int start, int len, String content) {
        StringBuilder sb = new StringBuilder(s);
        sb.replace(start, start + len, content);
        return sb.toString();
    }

    /**
     * 将字符串截断到指定的 UTF-16 长度，尾部三点计入长度且不会拆开完整字形
     *
     * @param s 原字符串，允许为 null
     * @param maxLen 最大长度，不足三位时只显示能容纳的点
     * @return 原字符串或截断后的字符串
     */
    public static String shorten(String s, int maxLen) {
        if (isEmpty(s)) return s;
        if (maxLen <= 0) return "";
        if (s.length() <= maxLen) return s;
        if (maxLen <= ELLIPSIS.length()) return ELLIPSIS.substring(0, maxLen);

        int end = maxLen - ELLIPSIS.length();
        BreakIterator characters = BreakIterator.getCharacterInstance(Locale.ROOT);
        characters.setText(s);
        if (!characters.isBoundary(end)) end = characters.preceding(end);
        return s.substring(0, end) + ELLIPSIS;
    }

    /**
     * 缩短字符串中所有连续空格
     *
     * @param s
     * @return
     */
    public static String shortenBlank(String s) {
        if (s == null) return null;
        return WHITESPACE.matcher(s).replaceAll(" ");
    }

    /**
     * 判断字符串是否为纯数字
     *
     * @param s
     * @return
     */
    public static boolean isNumber(String s) {
        return StrUtil.isNumeric(s);
    }

    /**
     * 转为数字
     *
     * @param s
     * @return
     */
    public static int toNumber(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * 返回 s1 与 s2 相似度
     *
     * @param s1
     * @param s2
     * @return
     */
    public static double similar(String s1, String s2) {
        if (s1 == null || s2 == null) return 0;
        return StrUtil.similar(s1, s2);
    }

    /**
     * 去除字符串前后指定字符
     *
     * @param str
     * @param cs
     * @return
     */
    public static String trimStringWith(String str, char... cs) {
        if (str == null) return null;
        int start = 0, end = str.length();
        while (start < end && CharUtil.in(cs, str.charAt(start))) start++;
        while (start < end && CharUtil.in(cs, str.charAt(end - 1))) end--;
        return str.substring(start, end);
    }

    /**
     * 用 padStr 左填充字符串 str 到指定长度
     *
     * @param str
     * @param len
     * @param padStr
     * @return
     */
    public static String padPre(String str, int len, String padStr) {
        return StrUtil.padPre(str, len, padStr);
    }

    /**
     * 用字符右填充字符串 str 到指定长度
     *
     * @param str
     * @param len
     * @param padChar
     * @return
     */
    public static String padAfter(String str, int len, char padChar) {
        // hutool 自带的 padAfter 会在 len 参数小于 str 本身长度时截断，而此处跳过此操作
        if (str == null || str.length() >= len) return str;
        return StrUtil.padAfter(str, len, padChar);
    }

    /**
     * 修复字符串正确编码后的结果
     *
     * @param s
     * @return
     */
    public static String fixEncoding(String s) {
        if (isEmpty(s) || isReadableText(s)) return s;
        // 常见的编码尝试
        if (!StandardCharsets.ISO_8859_1.newEncoder().canEncode(s)) return s;
        byte[] bytes = s.getBytes(StandardCharsets.ISO_8859_1);
        for (String encoding : new String[]{"UTF-8", "GBK", "Big5", "Shift_JIS"}) {
            try {
                if (!Charset.isSupported(encoding)) continue;
                String decoded = Charset.forName(encoding).newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
                if (isReadableText(decoded)) return decoded;
            } catch (CharacterCodingException ignored) {
                // 当前编码不能无损解码，尝试下一种编码。
            }
        }
        return s;
    }

    // 判断是否为可读文本
    private static boolean isReadableText(String text) {
        if (isEmpty(text)) return false;
        // 检查是否包含大量可读字符
        int count = 0, readable = 0;
        for (int i = 0; i < text.length(); count++) {
            int ch = text.codePointAt(i);
            i += Character.charCount(ch);
            if (Character.isLetterOrDigit(ch) || Character.isWhitespace(ch) || CharUtil.isChineseCharacter(ch))
                readable++;
        }
        return (double) readable / count > 0.7;
    }
}
