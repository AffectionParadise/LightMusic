package net.doge.lyrics;

import java.util.List;

// 同时覆盖 LRC 解析、时间轴偏移、无时间轴回退、逐字标记及整体错行校正。
public final class LyricDataChecks {
    public static void main(String[] args) {
        LyricData plain = new LyricData("one\ntwo", "一\n二");
        if (plain.getLyricState() != LyricState.BAD_FORMAT || !plain.getStatements().get(1).getSubLyric().equals("二"))
            throw new AssertionError("line fallback");
        LyricData timed = new LyricData("[offset:125]\n[00:01.251]test\n[00:02.005]\n[00:03.100][00:06.101]again",
                "[00:01.255]<0,50>甲\n[00:06.110]乙");
        List<Statement> lines = timed.getStatements();
        if (lines.size() != 3 || Math.abs(lines.get(0).getTime() - 1.126) > 1e-6
                || Math.abs(lines.get(0).getEndTime() - 1.88) > 1e-6 || !"甲".equals(lines.get(0).getSubLyric())
                || lines.get(1).hasSubLyric() || !"乙".equals(lines.get(2).getSubLyric()))
            throw new AssertionError("timeline");
        LyricData delayed = new LyricData("[00:05]hello there\n[00:08]sample phrase\n[00:11]last",
                "[00:05]\n[00:08]你好\n[00:11]这是 sample phrase");
        lines = delayed.getStatements();
        if (lines.size() != 4 || !"你好".equals(lines.get(1).getSubLyric())
                || !"这是 sample phrase".equals(lines.get(2).getSubLyric()) || lines.get(3).hasSubLyric())
            throw new AssertionError("one-line delay");
        LyricData missing = new LyricData("[00:01]first\n[00:03]second\n[00:05]third",
                "[00:01]\n[00:03]第二句\n[00:05]第三句");
        if (missing.getStatements().get(0).hasSubLyric() || !"第二句".equals(missing.getStatements().get(1).getSubLyric()))
            throw new AssertionError("missing first translation");
    }
}
