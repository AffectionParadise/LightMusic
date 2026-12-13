package net.doge.playback.engine;

import net.doge.util.core.math.MathUtil;

// 只判断播放状态，不读取原生对象，不改变用户的播放意图。
public final class PlaybackPolicy {
    public enum BufferAction {NONE, PAUSE, RESUME, STAY_PAUSED}

    // 等待缓冲时暂停管线，只有仍希望播放且不在恢复输出位置时才能自动恢复。
    public static BufferAction onBuffering(boolean network, boolean live, boolean waiting, int percent,
                                           boolean wantsPlayback, boolean restoring) {
        if (!network || live || waiting == (percent < 100)) return BufferAction.NONE;
        if (percent < 100) return BufferAction.PAUSE;
        return wantsPlayback && !restoring ? BufferAction.RESUME : BufferAction.STAY_PAUSED;
    }

    // 用经过的时间计算淡化曲线，调度迟到时准确落到端点。
    public static double fadeProgress(long elapsed, long duration, boolean quadratic) {
        double progress = duration <= 0 ? 1 : MathUtil.clamp(elapsed / (double) duration, 0, 1);
        return quadratic ? 1 - (1 - progress) * (1 - progress) : progress;
    }

    // 旧会话的失败不能消耗新会话的重连次数。
    public static int nextAttempt(boolean current, int used, int limit) {
        return current && used < limit ? used + 1 : 0;
    }
}
