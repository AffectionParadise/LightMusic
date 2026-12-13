package net.doge.playback.audio;

// 一次 GStreamer 采样，发布后不再修改频带数据。
public final class SpectrumFrame {
    public final long generation, receivedNanos;
    public final int rate;
    private final float[] levels;

    public SpectrumFrame(long generation, long receivedNanos, int rate, float[] levels) {
        this.generation = generation;
        this.receivedNanos = receivedNanos;
        this.rate = rate;
        this.levels = levels.clone();
        for (int i = 0; i < levels.length; i++)
            if (!Float.isFinite(levels[i]) || levels[i] < SpectrumConstants.THRESHOLD)
                this.levels[i] = SpectrumConstants.THRESHOLD;
    }

    public float[] magnitudes() {
        return levels.clone();
    }

    // 将淡出轨按频率对齐，在功率域合成两条轨道的实际增益。
    public float[] mix(double gain, SpectrumFrame other, double otherGain) {
        if (other == null || otherGain <= 0 || other.rate <= 0 || rate <= 0
                || Math.abs(other.receivedNanos - receivedNanos) > 150_000_000L) return magnitudes();
        float[] result = new float[levels.length];
        double ratio = (double) rate / other.rate * other.levels.length / levels.length;
        for (int i = 0; i < result.length; i++) {
            int bin = (int) ((i + .5) * ratio);
            double power = gain * gain * power(levels[i]);
            if (bin < other.levels.length) power += otherGain * otherGain * power(other.levels[bin]);
            result[i] = power <= 1e-8 ? SpectrumConstants.THRESHOLD : (float) Math.min(0, 10 * Math.log10(power));
        }
        return result;
    }

    private static double power(float db) {
        return db <= SpectrumConstants.THRESHOLD ? 0 : Math.pow(10, db * .1);
    }
}
