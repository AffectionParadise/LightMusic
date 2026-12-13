package net.doge.ui.catalog;

import net.doge.i18n.I18n;

// 列表与详情只展示有效统计值，数字单位随当前界面语言切换。
public final class CatalogText {
    // 兼容音源和历史收藏中的性别写法，保密或未声明时不显示标识。
    public static String genderIcon(String value) {
        if (value == null) return null;
        String gender = value.trim();
        if (gender.startsWith("♂") || "男".equals(gender) || "male".equalsIgnoreCase(gender)) return "social.male";
        if (gender.startsWith("♀") || "女".equals(gender) || "female".equalsIgnoreCase(gender)) return "social.female";
        return null;
    }

    // 英文数量用单复数，中文沿用统一单位。
    public static String count(Number value, String unit) {
        if (value == null || value.longValue() <= 0) return "";
        long n = value.longValue();
        return number(n) + " " + I18n.getText(n == 1 ? unit + ".one" : unit);
    }

    // 播放量徽标使用短单位，避免大数占满封面。
    public static String number(long n) {
        if (n <= 0) return "";
        boolean chinese = I18n.getConfiguredLanguageTag().startsWith("zh");
        if (chinese) {
            if (n >= 100_000_000) return abbreviated(n, 100_000_000, "亿");
            if (n >= 10_000) return abbreviated(n, 10_000, "万");
        } else {
            if (n >= 1_000_000_000) return abbreviated(n, 1_000_000_000, "B");
            if (n >= 1_000_000) return abbreviated(n, 1_000_000, "M");
            if (n >= 1000) return abbreviated(n, 1000, "K");
        }
        return Long.toString(n);
    }

    // 最多保留一位小数，整值省略小数点。
    private static String abbreviated(long n, int divisor, String suffix) {
        long tenths = Math.round(n / (divisor / 10.0));
        return (tenths % 10 == 0 ? Long.toString(tenths / 10) : tenths / 10 + "." + tenths % 10) + suffix;
    }
}
