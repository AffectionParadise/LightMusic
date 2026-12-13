package net.doge.lyrics;

import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.collection.ArrayUtil;
import net.doge.util.media.DurationUtil;

import java.util.ArrayList;
import java.util.List;

// 单轨解析结果保留格式状态与偏移，空时间行留给对齐阶段判断。
final class LyricParser {
    final List<Statement> statements;
    final int state;
    final double offset;

    private LyricParser(List<Statement> statements, int state, double offset) {
        this.statements = statements;
        this.state = state;
        this.offset = offset;
    }

    // 子歌词沿用原词偏移，直到遇到自己的 offset 标签。
    static LyricParser parse(String lyricStr, LyricParser original) {
        boolean isSubLyric = original != null;
        double offset = isSubLyric ? original.offset : 0;
        int state = LyricState.OK;
        List<Statement> stmts = new ArrayList<>();
        if (StringUtil.isEmpty(lyricStr)) return new LyricParser(stmts, LyricState.NOT_EXISTS, offset);
        // 子歌词过滤掉逐字时间轴
        if (isSubLyric) lyricStr = lyricStr.replaceAll(LyricPattern.PAIR_FIND, "");
        // 解析完整的歌词
        String[] lyricArray = ArrayUtil.removeLastEmpty(lyricStr.split("\\R", -1));
        for (String line : lyricArray) {
            line = LyricUtil.cleanLyricStr(line);
            if (StringUtil.isEmpty(line)) continue;

            // 解析 offset
            String offsetStr = RegexUtil.getGroup1("\\[offset:(-?\\d+)\\]", line);
            if (StringUtil.notEmpty(offsetStr)) offset = Double.parseDouble(offsetStr) / 1000;

            List<String> timeStrList = RegexUtil.findAllGroup1("\\[(\\d+:\\d+(?:[.:]\\d+)?)\\]", line);
            int lineLyricStart = line.lastIndexOf(']') + 1;
            String lineLyric = lineLyricStart < line.length() ? StringUtil.shortenBlank(line.substring(lineLyricStart).trim()) : "";
            // 循环是为了处理歌词复用情况
            for (String timeStr : timeStrList) {
                double time = DurationUtil.lyricTimeToSeconds(timeStr) - offset;
                stmts.add(new Statement(time, lineLyric));
            }
        }
        // 匹配带时间轴的原词时，保留子歌词的空时间行作为判断错位的线索
        if (!isSubLyric || original.state != LyricState.OK) clean(stmts);
        else if (stmts.stream().allMatch(Statement::isEmpty)) stmts.clear();
        // 将读取的歌词按时间排序
        stmts.sort(null);
        // 解析之后若 Statement 列表为空，则为不支持滚动，直接读取整行作为歌词
        if (stmts.isEmpty()) {
            for (String line : lyricArray) {
                // 没有时间轴信息时，翻译的空行需要保留
                if (!isSubLyric) {
                    line = LyricUtil.cleanLyricStr(line);
                    if (StringUtil.isEmpty(line)) continue;
                }
                stmts.add(new Statement(line));
            }
            state = LyricState.BAD_FORMAT;
        }
        return new LyricParser(stmts, state, offset);
    }

    // 清洗歌词，移除空行并设置结束时间
    private static void clean(List<Statement> stmts) {
        int count = 0;
        Statement previous = null;
        for (Statement stmt : stmts) {
            if (stmt.notEmpty()) {
                stmts.set(count++, stmt);
                previous = stmt;
            } else if (previous != null && !previous.hasEndTime()) {
                previous.setEndTime(stmt.getTime());
            }
        }
        // subList 返回原数据的视图，因此可操作原数据
        stmts.subList(count, stmts.size()).clear();
    }
}
