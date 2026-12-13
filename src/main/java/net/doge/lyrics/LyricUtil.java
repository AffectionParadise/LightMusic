package net.doge.lyrics;

import net.doge.util.core.text.StringUtil;

/**
 * @author Doge
 * @description 歌词工具类
 * @date 2020/12/15
 */
public class LyricUtil {
    /**
     * 去除歌词字符串中无用的字符
     *
     * @param lyricStr
     * @return
     */
    public static String cleanLyricStr(String lyricStr) {
        if (StringUtil.isEmpty(lyricStr)) return lyricStr;
        return StringUtil.trimStringWith(lyricStr.replaceAll("[\t\r\n]", ""), ' ', ' ', '　');
    }

    /**
     * 根据是否使用逐字返回合适的歌词
     *
     * @param lyricStr
     * @param verbatimTimeline
     * @return
     */
    public static String getAppropriateLyricStr(String lyricStr, boolean verbatimTimeline) {
        if (StringUtil.isEmpty(lyricStr)) return lyricStr;
        return verbatimTimeline ? lyricStr : lyricStr.replaceAll(LyricPattern.PAIR_FIND, "");
    }
}
