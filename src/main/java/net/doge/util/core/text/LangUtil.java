package net.doge.util.core.text;

import com.github.houbb.opencc4j.util.ZhConverterUtil;
import net.doge.util.core.text.comparator.NameComparator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Doge
 * @description 语言工具类
 * @date 2020/12/15
 */
public class LangUtil {
    private static final Pattern COUNT = Pattern.compile("([+-]?(?:\\d{1,3}(?:,\\d{3})+|\\d+)(?:\\.\\d+)?)\\s*([kKwW千万亿]?)\\+?");
    private static final Pattern COMPARISON_PUNCTUATION =
            Pattern.compile("[\\s\\p{Pd}'‘’.,，&\"“”、()（）`~<>|/\\[\\]!！]", Pattern.UNICODE_CHARACTER_CLASS);

    /**
     * 按照 UCA/CLDR 标准比较两个名称字符串大小，通常用于按名称排序
     *
     * @param s1
     * @param s2
     * @return
     */
    public static int compareName(String s1, String s2) {
        if (s1 == s2) return 0;
        if (s1 == null) return -1;
        if (s2 == null) return 1;
        return NameComparator.getInstance().compare(s1, s2);
    }

    /**
     * 简体转为繁体
     *
     * @param s
     * @return
     */
    public static String toTraditionalChinese(String s) {
        return ZhConverterUtil.toTraditional(s);
    }

    /**
     * 繁体转为简体
     *
     * @param s
     * @return
     */
    public static String toSimplifiedChinese(String s) {
        return ZhConverterUtil.toSimple(s);
    }

    /**
     * 格式化数字使其带中文单位(万、亿等)
     *
     * @param n
     * @return
     */
    public static String formatNumber(long n) {
        if (n < 10000) return String.valueOf(n);
        boolean large = n >= 100000000;
        String number = BigDecimal.valueOf(n, large ? 8 : 4).setScale(1, RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString();
        return number + (large ? " 亿" : " 万");
    }

    /**
     * 解析数字（关键词：k、w、千、万、亿）例如 7.6万 -> 76000，1.25k -> 1250
     *
     * @param s
     * @return
     */
    public static long parseNumber(String s) {
        if (StringUtil.isEmpty(s)) return 0;
        Matcher match = COUNT.matcher(s.trim().replace('，', ','));
        if (!match.matches()) return 0;
        String unit = match.group(2);
        int power = unit.isEmpty() ? 0 : "亿".equals(unit) ? 8 : "kK千".contains(unit) ? 3 : 4;
        try {
            return new BigDecimal(match.group(1).replace(",", "")).movePointRight(power)
                    .setScale(0, RoundingMode.DOWN).longValueExact();
        } catch (ArithmeticException e) {
            return 0;
        }
    }

    /**
     * 生成评分星星字符串
     *
     * @param n
     * @return
     */
    public static String genStar(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            if (i < n) sb.append('★');
            else sb.append('☆');
        }
        return sb.toString();
    }

    /**
     * 过滤名称中标点符号等影响字符串比较的字符
     *
     * @param s
     * @return
     */
    public static String filterPunctuation(String s) {
        if (StringUtil.isEmpty(s)) return s;
        return COMPARISON_PUNCTUATION.matcher(s).replaceAll("");
    }

    /**
     * 规范化字符串，兼容分解：①→1、ﬁ→fi、全角→半角
     *
     * @param s
     * @return
     */
    public static String normalize(String s) {
        if (StringUtil.isEmpty(s)) return s;
        return Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).trim();
    }
}
