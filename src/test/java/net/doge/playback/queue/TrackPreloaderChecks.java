package net.doge.playback.queue;

// 检查倍速、短曲和播放结束对交叉淡化接管时机的影响。
public final class TrackPreloaderChecks {
    public static void main(String[] args) {
        if (!TrackPreloader.canOverlap(60, 54, 50, 2, 3)
                || TrackPreloader.canOverlap(60, 54, 50, 1, 3)
                || TrackPreloader.canOverlap(60, 57, 4, 1, 4)
                || !TrackPreloader.canOverlap(60, 58, 4, 1, 4)
                || TrackPreloader.canOverlap(4, 1, 6, 1, 8)
                || TrackPreloader.canOverlap(4, 4, 6, 1, 8))
            throw new AssertionError("crossfade timing");
    }
}
