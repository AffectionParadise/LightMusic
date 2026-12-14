package net.doge.ui.playback;

import net.doge.playback.queue.PlayMode;

import javax.swing.*;
import java.util.function.BooleanSupplier;

// 在事件线程上等待失败提示显示完毕。同一次失败只安排一个可撤销的跳过任务。
public final class FailedTrackSkip {
    private final int delay;
    private Timer pending;
    private int consecutive;

    public FailedTrackSkip() {
        this(2000);
    }

    FailedTrackSkip(int delay) {
        this.delay = delay;
    }

    public void cancel() {
        if (pending != null) pending.stop();
        pending = null;
    }

    public void reset() {
        cancel();
        consecutive = 0;
    }

    public boolean allowed(PlayMode mode, int index, int count, int limit) {
        return consecutive < Math.min(limit, count - 1) && mode.canAdvance(index, count);
    }

    // 延迟到期时重新核对请求身份、设置及队列，禁止旧歌回调切走新歌。
    public void schedule(BooleanSupplier valid, Runnable advance) {
        if (pending != null || !valid.getAsBoolean()) return;
        pending = new Timer(delay, event -> {
            if (event.getSource() != pending) return;
            pending = null;
            if (!valid.getAsBoolean()) return;
            consecutive++;
            advance.run();
        });
        pending.setRepeats(false);
        pending.start();
    }
}
