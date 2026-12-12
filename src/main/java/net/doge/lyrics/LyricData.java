package net.doge.lyrics;

import lombok.Data;

import java.util.Iterator;
import java.util.List;

/**
 * @author Doge
 * @description 歌词数据
 * @date 2020/12/7
 */
@Data
public class LyricData {
    // 歌词状态
    private int lyricState = LyricState.OK;
    // 子歌词状态
    private int subLyricState = LyricState.OK;
    // 整合后的歌词
    private List<Statement> statements;
    // lrc 文件内容
    private String lyricStr;
    // 偏移
    private double offset;

    public LyricData(String lyricStr) {
        initData(lyricStr, null);
    }

    public LyricData(String lyricStr, String subLyricStr) {
        initData(lyricStr, subLyricStr);
    }

    public boolean isEmpty() {
        return statements.isEmpty();
    }

    // 初始化歌词数据
    private void initData(String lyricStr, String subLyricStr) {
        this.lyricStr = lyricStr;
        LyricParser original = LyricParser.parse(lyricStr, null);
        LyricParser subLyric = LyricParser.parse(subLyricStr, original);
        statements = original.statements;
        lyricState = original.state;
        subLyricState = subLyric.state;
        offset = subLyric.offset;
        List<Statement> subLyricStmts = subLyric.statements;
        if (lyricState == LyricState.OK && subLyricState == LyricState.OK) {
            LyricAlignment.align(statements, subLyricStmts);
        }
        // 缺少时间轴且行数一致时，按行合并
        else if (statements.size() == subLyricStmts.size()) {
            Iterator<Statement> subLyrics = subLyricStmts.iterator();
            for (Statement stmt : statements) stmt.setSubLyric(subLyrics.next().getLyric());
        }
        // 添加歌词排头的呼吸点
        if (!statements.isEmpty() && statements.get(0).getTime() >= 3) statements.add(0, new Statement(0, "···"));
    }
}
