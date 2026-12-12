package net.doge.playback.engine;

/**
 * 播放位置所在的连续缓冲区间，以整段媒体的比例表示。
 */
public final class BufferedRange {
    public static final BufferedRange EMPTY = new BufferedRange(0, 0);
    private final double start;
    private final double end;

    public BufferedRange(double start, double end) {
        this.start = start;
        this.end = end;
    }

    public double getStart() {
        return start;
    }

    public double getEnd() {
        return end;
    }

    public boolean contains(double progress) {
        return start <= progress && progress <= end;
    }
}
