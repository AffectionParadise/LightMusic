package net.doge.ui.lyrics;

// 用媒体时钟的最近采样补齐相邻绘制帧，不改变播放器、进度条或歌词换行的时间轴。
public final class LyricFrameClock {
    private static final long MAX_ADVANCE = 55_000_000L;
    private long sampledAt;
    private double sample, displayed;

    // 定位、换曲及切换歌词行后立即采用新的时间基准。
    public void reset(double position, long now) {
        sample = displayed = position;
        sampledAt = now;
    }

    // 缓冲和频谱事件可能携带相同的进度，不能因此重复向前推算。
    public void accept(double position, long now) {
        if (position == sample) return;
        if (position < sample || position > sample + .25) reset(position, now);
        else {
            sample = position;
            sampledAt = now;
        }
    }

    // 播放时最多推算约一个采样周期，暂停或缓冲时只保留已经显示的进度。
    public double position(long now, double speed, boolean playing) {
        long elapsed = playing ? Math.min(MAX_ADVANCE, Math.max(0, now - sampledAt)) : 0;
        displayed = Math.max(displayed, sample + elapsed * 1e-9 * speed);
        return displayed;
    }
}
