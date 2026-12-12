package net.doge.lyrics;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 完整保留原词顺序，各行子歌词至多使用一次。输入是解析阶段新建的两条轨道。
final class LyricAlignment {
    private static final double MAX_TIME_DIFF_SECONDS = 2.5;
    private static final double SAME_TIMESTAMP_SECONDS = 0.001;
    private static final Pattern LATIN_WORD = Pattern.compile("\\p{IsLatin}[\\p{IsLatin}\\p{M}]*");
    private static final byte SKIP_LYRIC = 0;
    private static final byte SKIP_SUB_LYRIC = 1;
    private static final byte MATCH = 2;

    // 子歌词支持滚动时，根据时间轴查找匹配的歌词
    static void align(List<Statement> lyrics, List<Statement> subLyrics) {
        correctOneLineDelay(lyrics, subLyrics);
        subLyrics.removeIf(Statement::isEmpty);
        int lyricsSize = lyrics.size(), subLyricsSize = subLyrics.size();
        byte[][] choices = new byte[lyricsSize + 1][subLyricsSize + 1];
        double[] previous = new double[subLyricsSize + 1], current = new double[subLyricsSize + 1];

        // 比较两边前 i、j 行的匹配方案。匹配得分为容差减去时间差，跳过任一行不得分
        for (int i = 1; i <= lyricsSize; i++) {
            double lyricTime = lyrics.get(i - 1).getTime();
            for (int j = 1; j <= subLyricsSize; j++) {
                double score = previous[j];
                byte choice = SKIP_LYRIC;
                if (current[j - 1] > score) {
                    score = current[j - 1];
                    choice = SKIP_SUB_LYRIC;
                }
                double timeDiff = Math.abs(lyricTime - subLyrics.get(j - 1).getTime());
                if (timeDiff <= MAX_TIME_DIFF_SECONDS) {
                    double matchScore = previous[j - 1] + (MAX_TIME_DIFF_SECONDS - timeDiff);
                    if (matchScore >= score) {
                        score = matchScore;
                        choice = MATCH;
                    }
                }
                choices[i][j] = choice;
                current[j] = score;
            }
            double[] temp = previous;
            previous = current;
            current = temp;
        }

        // 回溯得分最高的方案，每行最多使用一次
        for (int i = lyricsSize, j = subLyricsSize; i > 0 && j > 0; ) {
            byte choice = choices[i][j];
            if (choice == MATCH) {
                lyrics.get(i - 1).setSubLyric(subLyrics.get(j - 1).getLyric());
                i--;
                j--;
            } else if (choice == SKIP_LYRIC) i--;
            else j--;
        }
    }

    // 确认子歌词整体晚一行后，将其时间戳移到上一句原词
    private static void correctOneLineDelay(List<Statement> lyrics, List<Statement> subLyrics) {
        int size = subLyrics.size();
        if (size < 3 || subLyrics.get(0).notEmpty() || subLyrics.get(1).isEmpty()) return;

        double firstTime = subLyrics.get(0).getTime();
        int start = 0;
        while (start < lyrics.size() && lyrics.get(start).getTime() < firstTime - SAME_TIMESTAMP_SECONDS) start++;
        if (size > lyrics.size() - start) return;

        // 只处理复制了原词时间轴、首行留空的情况
        for (int i = 0; i < size; i++) {
            double time = lyrics.get(start + i).getTime();
            if (Math.abs(time - subLyrics.get(i).getTime()) > SAME_TIMESTAMP_SECONDS) return;
            if (i > 0 && time - lyrics.get(start + i - 1).getTime() <= SAME_TIMESTAMP_SECONDS) return;
        }

        if (!hasOneLineDelayEvidence(lyrics, subLyrics, start)) return;
        for (int i = 1; i < size; i++) subLyrics.get(i).setTime(lyrics.get(start + i - 1).getTime());
    }

    // 根据共用短语或重复译文判断子歌词是否更符合上一句原词
    private static boolean hasOneLineDelayEvidence(List<Statement> lyrics, List<Statement> subLyrics, int start) {
        Set<String> previous = latinWordPairs(lyrics.get(start).getPlainLyric());
        boolean matchesPrevious = false;
        for (int i = 1; i < subLyrics.size(); i++) {
            Set<String> current = latinWordPairs(lyrics.get(start + i).getPlainLyric());
            Set<String> translated = latinWordPairs(subLyrics.get(i).getPlainLyric());
            boolean previousMatch = !Collections.disjoint(translated, previous);
            boolean currentMatch = !Collections.disjoint(translated, current);
            if (currentMatch && !previousMatch) return false;
            if (previousMatch && !currentMatch) matchesPrevious = true;
            previous = current;
        }
        if (matchesPrevious) return true;

        // 没有跨语言共用短语时，比较不同对齐下重复译文是否回到同一句原词
        return consistentRepeatCount(lyrics, subLyrics, start) >= consistentRepeatCount(lyrics, subLyrics, start + 1) + 2;
    }

    // 提取相邻的拉丁词对，用于识别原词和译文的共用短语
    private static Set<String> latinWordPairs(String text) {
        Set<String> pairs = new HashSet<>();
        String normalized = text.toLowerCase(Locale.ROOT);
        Matcher matcher = LATIN_WORD.matcher(normalized);
        String previous = "";
        int previousEnd = 0;
        while (matcher.find()) {
            String word = matcher.group();
            if (previous.length() >= 3 && word.length() >= 3
                    && normalized.substring(previousEnd, matcher.start()).trim().isEmpty())
                pairs.add(previous + " " + word);
            previous = word;
            previousEnd = matcher.end();
        }
        return pairs;
    }

    // 统计当前对齐方案中始终对应同一原句的重复译文种类数
    private static int consistentRepeatCount(List<Statement> lyrics, List<Statement> subLyrics, int firstOriginal) {
        Map<String, String> originalsByTranslation = new HashMap<>();
        Set<String> repeated = new HashSet<>(), conflicts = new HashSet<>();
        for (int i = 1; i < subLyrics.size(); i++) {
            String translated = subLyrics.get(i).getPlainLyric();
            if (translated.isEmpty()) continue;
            String original = lyrics.get(firstOriginal + i - 1).getPlainLyric();
            String first = originalsByTranslation.putIfAbsent(translated, original);
            if (first == null) continue;
            if (first.equals(original)) repeated.add(translated);
            else conflicts.add(translated);
        }
        repeated.removeAll(conflicts);
        return repeated.size();
    }
}
