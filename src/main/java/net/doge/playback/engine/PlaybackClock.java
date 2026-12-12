package net.doge.playback.engine;

// 所有时间均为媒体秒数，变速不改变时间轴单位。
public interface PlaybackClock {
    double getPositionSeconds();

    double getDurationSeconds();

    // 不提供缓冲数据的时钟不显示缓存区间。
    default BufferedRange getBufferedRange() {
        return BufferedRange.EMPTY;
    }

    boolean isPlaying();

    boolean isPlayRequested();

    boolean isNetworkLoading();

    boolean canSeek();

    void seek(double seconds);
}
