package net.doge.ui.lyrics;

import net.doge.lyrics.Statement;

import java.util.List;

// 一帧只应用一次时间偏移，两个视图分别按实际字宽换算已唱比例。
public final class LyricProgress {
    final Statement line, next;
    final double elapsed, duration;
    final boolean seek;

    // 尚未开唱时保留首行，进度为零。
    LyricProgress(Statement line, Statement next, double elapsed, double duration, boolean seek) {
        this.line = line;
        this.next = next;
        this.elapsed = elapsed;
        this.duration = duration;
        this.seek = seek;
    }

    // 优先使用显式结束时间，其次使用下一行或歌曲结尾。
    public static LyricProgress at(List<Statement> lines, int index, double time, double offset, double end, boolean seek) {
        int row = Math.max(0, index);
        Statement line = lines.get(row);
        Statement next = row + 1 < lines.size() ? lines.get(row + 1) : null;
        double until = line.hasEndTime() ? line.getEndTime() : next != null ? next.getTime() : end + offset;
        return new LyricProgress(line, next, time + offset - line.getTime(), until - line.getTime(), seek);
    }

    // 无可用行尾时整句点亮；译文的水平移动只依赖行时间。
    double fraction(double seconds) {
        if (seconds < 0) return 0;
        return duration > 0 && Double.isFinite(duration) ? Math.min(1, seconds / duration) : 1;
    }

    // 真实逐字时间优先于普通歌词的模拟开关。
    double ratio(HighlightLyric timing, boolean simulate, double ahead) {
        double seconds = elapsed + ahead;
        if (seconds < 0) return 0;
        return timing != null && timing.isByWord() ? timing.computeRatio(seconds, 0) : simulate ? fraction(seconds) : 1;
    }
}
