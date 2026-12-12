package net.doge.lyrics;

import java.util.List;

// 普通歌词、进度悬停和跳转使用相同的时间边界，重复时间戳取最后一句。
public final class LyricTimeline {
    public static int next(List<Statement> lines, double seconds, double offset) {
        int low = 0, high = lines.size();
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (seconds >= lines.get(mid).getTime() - offset) low = mid + 1;
            else high = mid;
        }
        return low;
    }
}
