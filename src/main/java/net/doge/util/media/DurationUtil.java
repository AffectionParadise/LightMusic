package net.doge.util.media;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Doge
 * @description 时长转换工具类
 * @date 2020/12/15
 */
public class DurationUtil {
    // 标准歌词时间正则
    private static final Pattern CLOCK = Pattern.compile("(?:(\\d+):)?(?:(\\d+):)?(\\d+(?:\\.\\d+)?)");
    private static final Pattern UNITS = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(小时|时|分钟|分|秒钟|秒)");
    private static final Pattern LYRIC_TIME = Pattern.compile("(\\d+):(\\d+)(?:[.:](\\d+))?");

    /**
     * 转换秒为 mm:ss 格式
     *
     * @param seconds
     * @return
     */
    public static String format(double seconds) {
        long total = Double.isFinite(seconds) && seconds > 0 ? (long) seconds : 0;
        long minutes = total / 60, rest = total % 60;
        return (minutes < 10 ? "0" : "") + minutes + (rest < 10 ? ":0" : ":") + rest;
    }

    /**
     * 转换 hh:mm:ss / hh 时 mm 分 ss 秒 等格式为秒
     *
     * @param s
     * @return
     */
    public static double toSeconds(String s) {
        if (s == null) return 0;
        String text = s.trim().replace('：', ':').replaceFirst("^时长\\s*:\\s*", "");
        Matcher clock = CLOCK.matcher(text);
        if (!clock.matches()) return chineseToSeconds(text);
        double value = 0;
        for (int i = 1; i <= clock.groupCount(); i++)
            if (clock.group(i) != null) value = value * 60 + Double.parseDouble(clock.group(i));
        return Double.isFinite(value) ? value : 0;
    }

    /**
     * 转换 hh 时 mm 分 ss 秒 / hh 时 ss 秒 / hh 时 mm 分 等中文格式为秒
     *
     * @param s
     * @return
     */
    public static double chineseToSeconds(String s) {
        if (s == null) return 0;
        Matcher matcher = UNITS.matcher(s);
        double value = 0;
        while (matcher.find()) {
            String unit = matcher.group(2);
            int factor = unit.endsWith("时") ? 3600 : unit.startsWith("分") ? 60 : 1;
            value += Double.parseDouble(matcher.group(1)) * factor;
        }
        return Double.isFinite(value) ? value : 0;
    }

    /**
     * 转换秒为 [mm:ss.xx(ms)] 标准歌词时间格式
     *
     * @param seconds
     * @return
     */
    public static String formatToLyricTime(Double seconds) {
        if (seconds == null || !Double.isFinite(seconds)) return "";
        String decimal = BigDecimal.valueOf(Math.max(0, seconds)).stripTrailingZeros().toPlainString();
        int dot = decimal.indexOf('.');
        String fraction = dot < 0 ? "00" : decimal.substring(dot + 1);
        return "[" + format(seconds) + "." + fraction + (fraction.length() == 1 ? "0]" : "]");
    }

    /**
     * 转换标准歌词时间 mm:ss.xx(ms) 为秒
     *
     * @param s
     * @return
     */
    public static double lyricTimeToSeconds(String s) {
        if (s == null) return 0;
        String text = s.trim();
        if (text.startsWith("[") && text.endsWith("]")) text = text.substring(1, text.length() - 1);
        Matcher time = LYRIC_TIME.matcher(text);
        if (!time.matches()) return 0;
        double value = Double.parseDouble(time.group(1)) * 60 + Double.parseDouble(time.group(2));
        if (time.group(3) != null) value += Double.parseDouble("0." + time.group(3));
        return Double.isFinite(value) ? value : 0;
    }
}
