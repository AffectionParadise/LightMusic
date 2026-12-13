package net.doge.util.core.text;

/**
 * @author Doge
 * @description 字符工具类
 * @date 2020/12/15
 */
public class CharUtil {
    // 判断目标字符是否在给定的字符集合中。
    public static boolean in(char[] chars, char ch) {
        if (chars != null) for (char value : chars) if (value == ch) return true;
        return false;
    }

    /**
     * 判断是否为中文字符
     *
     * @param c
     * @return
     */
    public static boolean isChineseCharacter(char c) {
        return isChineseCharacter((int) c);
    }

    // 按码点识别扩展汉字，保留原有的中日韩标点范围。
    public static boolean isChineseCharacter(int codePoint) {
        return Character.isValidCodePoint(codePoint) && (Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.HAN
                || Character.UnicodeBlock.of(codePoint) == Character.UnicodeBlock.CJK_SYMBOLS_AND_PUNCTUATION);
    }
}
