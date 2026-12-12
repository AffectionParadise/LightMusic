package net.doge.ui.lyrics.folia;

import net.doge.ui.theme.ThemeManager;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ibm.icu.text.BreakIterator;
import net.doge.lyrics.LyricType;
import net.doge.ui.lyrics.LyricListStyle;
import net.doge.lyrics.Statement;

import java.awt.*;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 将 LightMusic 的歌词和子歌词转换为 Folia 渲染时间轴
final class FoliaTimeline {
    private static final Pattern WORD_TIME = Pattern.compile("<(-?\\d+),(-?\\d+)>");

    // 将 LightMusic 的歌词和主题映射到 Folia 浏览器源协议
    static JSONObject config(LyricListStyle style, List<Statement> statements, LyricType lyricType, double songDuration, String trackId,
                             String title, String artist, String album, String language,
                             Color foreground, Color accent) {
        // Folia 为罗马音提供独立字幕轨，翻译和繁体都使用通用译文轨
        String subtitleTrack = lyricType == LyricType.ROMA ? "romanization" : "translation";
        JSONArray lines = new JSONArray(statements.size());
        boolean wordByWord = false;
        boolean hasSubLyrics = false;
        for (int i = 0; i < statements.size(); i++) {
            Statement line = statements.get(i);
            double start = line.getTime();
            if (!Double.isFinite(start)) continue;
            double end = line.getEndTime();
            JSONArray words = timedWords(line.getLyric(), start);
            if (!words.isEmpty()) {
                wordByWord = true;
                for (int j = 0; j < words.size(); j++)
                    end = Math.max(end, words.getJSONObject(j).getDoubleValue("endTime"));
            }
            if (!(end > start) || !Double.isFinite(end)) {
                double next = i + 1 < statements.size() ? statements.get(i + 1).getTime() : songDuration;
                end = next > start && Double.isFinite(next) ? next : start + 0.1;
            }
            if (words.isEmpty()) words = untimedWords(line.getPlainLyric(), start, end);
            JSONObject entry = JSONObject.of("id", String.valueOf(i), "startTime", start, "endTime", end,
                    "fullText", line.getPlainLyric(), "words", words);
            if (line.hasSubLyric()) {
                String subtitle = WORD_TIME.matcher(line.getSubLyric()).replaceAll("").trim();
                if (!subtitle.isEmpty()) {
                    entry.put(subtitleTrack, subtitle);
                    hasSubLyrics = true;
                }
            }
            lines.add(entry);
        }
        boolean daylight = (foreground.getRed() * 3 + foreground.getGreen() * 6 + foreground.getBlue()) < 1280;
        JSONObject theme = JSONObject.of("name", "LightMusic", "backgroundColor", ThemeManager.folia == 0 ? "#14141c" : rgb(ThemeManager.target().background),
                "primaryColor", rgb(foreground), "secondaryColor", rgb(ThemeManager.folia == 0 ? foreground : ThemeManager.target().subLyric), "accentColor", rgb(accent),
                "fontStyle", "sans", "fontFamily", FoliaObsSource.UI_FONT_FAMILY, "animationIntensity", "normal");
        // 整首歌没有子歌词时才使用原生预览，避免个别缺译行在底部闪出后续歌词
        String subtitleLayout = hasSubLyrics ? subtitleTrack + "|only" : subtitleTrack;
        return JSONObject.of("activePlaybackContext", "main", "hasTrack", !statements.isEmpty() || style == LyricListStyle.RINGS_52HZ,
                "song", JSONObject.of("id", trackId, "name", title), "songArtist", artist, "songAlbum", album,
                "visualizerMode", style.getId(), "lyrics", JSONObject.of("lines", lines, "isWordByWord", wordByWord),
                "theme", theme, "isDaylight", daylight, "lyricsFontScale", 1, "visualizerOpacity", 1,
                "subtitleContentMode", subtitleTrack, "subtitleOverlayLayout", subtitleLayout,
                "staticMode", false, "seed", trackId,
                "background", JSONObject.of("transparent", true), "language", language);
    }

    // 将 LML 的行内毫秒偏移转成 Folia 使用的歌曲绝对秒数
    private static JSONArray timedWords(String lyric, double lineTime) {
        Matcher matcher = WORD_TIME.matcher(lyric);
        JSONArray words = new JSONArray();
        int textStart = 0;
        double start = lineTime, end = lineTime;
        while (matcher.find()) {
            if (matcher.start() > textStart) words.add(word(lyric.substring(textStart, matcher.start()), start, end));
            start = lineTime + Double.parseDouble(matcher.group(1)) / 1000;
            end = start + Math.max(0, Double.parseDouble(matcher.group(2)) / 1000);
            textStart = matcher.end();
        }
        if (textStart == 0) return words;
        if (textStart < lyric.length()) words.add(word(lyric.substring(textStart), start, end));
        return words;
    }

    // 普通 LRC 按自然分词在该行的时间范围内补出入场时间
    private static JSONArray untimedWords(String text, double start, double end) {
        JSONArray words = new JSONArray();
        if (text.trim().isEmpty()) return words;
        BreakIterator breaks = BreakIterator.getWordInstance();
        breaks.setText(text);
        for (int a = breaks.first(), b = breaks.next(); b != BreakIterator.DONE; a = b, b = breaks.next()) {
            words.add(word(text.substring(a, b), start + (end - start) * a / text.length(),
                    start + (end - start) * b / text.length()));
        }
        return words;
    }

    // 为一个文本片段记录内容和起止时间
    private static JSONObject word(String text, double start, double end) {
        return JSONObject.of("text", text, "startTime", start, "endTime", end);
    }

    // 将 Swing 颜色转换为渲染器需要的六位十六进制 RGB 值
    private static String rgb(Color color) {
        return String.format("#%06x", color.getRGB() & 0xffffff);
    }
}
