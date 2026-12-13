package net.doge.util.core.time;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.date.format.FastDateFormat;

import java.text.ParseException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * @author Doge
 * @description 时间转换工具类
 * @date 2020/12/15
 */
public class TimeUtil {
    // 请求线程和界面线程共用不可变的格式配置。
    private static final DateTimeFormatter STRICT_DATE = DateTimeFormatter.ofPattern("uuuu-M-d").withResolverStyle(ResolverStyle.STRICT);
    private static final FastDateFormat DATE_WITH_SECONDS = FastDateFormat.getInstance("yyyy-MM-dd HH:mm:ss");
    private static final FastDateFormat DATE_WITH_MINUTES = FastDateFormat.getInstance("yyyy-MM-dd HH:mm");
    private static final FastDateFormat DATE = FastDateFormat.getInstance("yyyy-MM-dd");
    private static final FastDateFormat MONTH_DAY = FastDateFormat.getInstance("MM-dd");
    private static final FastDateFormat MONTH_DAY_WITH_MINUTES = FastDateFormat.getInstance("MM-dd HH:mm");

    /**
     * 转换毫秒为时间短语
     *
     * @param ms 毫秒数
     * @return
     */
    public static String msToPhrase(long ms) {
        TimeUnit unit = TimeUnit.MILLISECONDS;
        long now = System.currentTimeMillis();
        long l = now - ms;

        long seconds = unit.toSeconds(l);
        if (seconds < 30) return "刚刚";
        if (seconds < 60) return seconds + "秒前";
        long minutes = unit.toMinutes(l);
        if (minutes < 60) return minutes + "分钟前";
        long hours = unit.toHours(l);
        if (hours < 24) return hours + "小时前";
        long days = unit.toDays(l);
        if (days < 7) return days + "天前";
        // 同一年份省掉年的显示
        if (msToYear(ms) == msToYear(now)) return msToShortDateShortTime(ms);
        return msToDateShortTime(ms);
    }

    /**
     * 转换时间字符串为时间短语
     *
     * @param str 时间字符串
     * @return
     */
    public static String strToPhrase(String str) {
        if (str == null) return null;
        try {
            int index = str.indexOf('-');
            if (index < 0) return str;
            // MM-dd 转为 yyyy-MM-dd
            if (index < 3) str = thisYear() + "-" + str;
            // yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd HH:mm
            FastDateFormat fmt;
            if (!str.contains(" ")) fmt = DATE;
            else if (str.split(":").length > 2) fmt = DATE_WITH_SECONDS;
            else fmt = DATE_WITH_MINUTES;
            Date date = fmt.parse(str);
            return msToPhrase(date.getTime());
        } catch (ParseException e) {
            return null;
        }
    }

    /**
     * 转换毫秒为日期时间
     *
     * @param ms 毫秒数
     * @return
     */
    public static String msToDatetime(long ms) {
        if (ms < 0) return null;
        return DATE_WITH_SECONDS.format(ms);
    }

    /**
     * 转换毫秒为日期短时间
     *
     * @param ms 毫秒数
     * @return
     */
    public static String msToDateShortTime(long ms) {
        if (ms < 0) return null;
        return DATE_WITH_MINUTES.format(ms);
    }

    /**
     * 转换毫秒为日期
     *
     * @param ms 毫秒数
     * @return
     */
    public static String msToDate(long ms) {
        if (ms < 0) return null;
        return DATE.format(ms);
    }

    /**
     * 转换日期为毫秒
     *
     * @param dt 日期字符串
     * @return
     */
    public static long dateToMs(String dt) {
        if (dt == null) return -1;
        try {
            return LocalDate.parse(dt.trim(), STRICT_DATE).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        } catch (DateTimeException e) {
            return -1;
        }
    }

    /**
     * 转换毫秒为短日期
     *
     * @param ms 毫秒数
     * @return
     */
    public static String msToShortDate(long ms) {
        if (ms < 0) return null;
        return MONTH_DAY.format(ms);
    }

    /**
     * 转换毫秒为短日期短时间
     *
     * @param ms 毫秒数
     * @return
     */
    public static String msToShortDateShortTime(long ms) {
        if (ms < 0) return null;
        return MONTH_DAY_WITH_MINUTES.format(ms);
    }

    /**
     * 转换毫秒为天数
     *
     * @param ms 毫秒数
     * @return
     */
    public static long msToDay(long ms) {
        return TimeUnit.MILLISECONDS.toDays(ms);
    }

    /**
     * 转换毫秒为年
     *
     * @param ms 毫秒数
     * @return
     */
    public static long msToYear(long ms) {
        return DateUtil.year(new Date(ms));
    }

    /**
     * 获取当前年份
     *
     * @param
     * @return
     */
    public static int thisYear() {
        return DateUtil.thisYear();
    }

    /**
     * 获取当前月份
     *
     * @param
     * @return
     */
    public static int thisMonth() {
        return DateUtil.thisMonth() + 1;
    }

    /**
     * 转换年为 xx 后
     *
     * @param year 年
     * @return
     */
    public static String yearToAge(int year) {
        int i = year % 100 / 5 * 5;
        return "（" + (i < 10 ? "0" + i : i) + " 后）";
    }

    /**
     * 月日转换为星座
     *
     * @param month 月
     * @param day   日
     * @return
     */
    public static String getConstellation(int month, int day) {
        return DateUtil.getZodiac(month - 1, day);
    }

    /**
     * 获取号龄字符串
     *
     * @param ms
     * @return
     */
    public static String getAccAge(long ms) {
        if (ms < 0 || ms > System.currentTimeMillis()) return "";
        long day = msToDay(System.currentTimeMillis() - ms);
        return (day < 365 ? day + " 天" : day / 365 + " 年") + "（" + msToDate(ms) + " 注册）";
    }
}
