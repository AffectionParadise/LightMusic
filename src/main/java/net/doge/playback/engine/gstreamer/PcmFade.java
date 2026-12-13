package net.doge.playback.engine.gstreamer;

import net.doge.playback.engine.PlaybackPolicy;
import org.freedesktop.gstreamer.*;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * 在输出端按 PCM 帧连续调整增益，所有声道使用同一个包络。
 */
final class PcmFade implements Pad.PROBE {
    private enum Sample {
        S16(2), S24(3), S24_32(4), S32(4), F32(4), F64(8);

        final int bytes;

        Sample(int bytes) {
            this.bytes = bytes;
        }
    }

    private final String format;
    private final Sample sample;
    private final ByteOrder order;
    private final int rate, channels;
    private final long frames;
    private final double from, target;
    private final boolean quadratic;
    private long position;
    private volatile double gain;
    private volatile boolean unavailable;
    private boolean stopped;

    private PcmFade(String format, Sample sample, int rate, int channels, double from, double target, long millis, boolean quadratic) {
        this.format = format;
        this.sample = sample;
        this.rate = rate;
        this.channels = channels;
        order = format.endsWith("LE") ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN;
        frames = Math.max(1, Math.round(millis * (double) rate / 1000));
        this.from = gain = from;
        this.target = target;
        this.quadratic = quadratic;
    }

    // 只处理已协商的交错 PCM，未知格式保留原有音量控制路径。
    static PcmFade create(String format, int rate, int channels, double from, double target, long millis, boolean quadratic) {
        if (rate <= 0 || channels <= 0 || channels > 64 || format == null || !(format.endsWith("LE") || format.endsWith("BE")))
            return null;
        String name = format.substring(0, format.length() - 2);
        for (Sample type : Sample.values()) {
            if (name.equals(type.name()))
                return new PcmFade(format, type, rate, channels, from, target, millis, quadratic);
        }
        return null;
    }

    static PcmFade forPad(Pad pad, double from, double target, long millis, boolean quadratic) {
        Caps caps = pad.getCurrentCaps();
        if (caps == null) return null;
        try {
            if (!caps.isFixed()) return null;
            Structure pcm = caps.getStructure(0);
            if (!pcm.hasName("audio/x-raw") || !"interleaved".equals(pcm.getString("layout"))) return null;
            return create(pcm.getString("format"), pcm.getInteger("rate"), pcm.getInteger("channels"),
                    from, target, millis, quadratic);
        } finally {
            caps.dispose();
        }
    }

    // 重新协商或遇到共享缓冲区时不写入，交还媒体线程继续淡化。
    @Override
    public synchronized PadProbeReturn probeCallback(Pad pad, PadProbeInfo info) {
        if (stopped || unavailable || gain == target && target == 1) return PadProbeReturn.OK;
        try {
            Buffer buffer = info.getBuffer();
            if (!matches(pad) || !buffer.isWritable()) {
                unavailable = true;
                return PadProbeReturn.OK;
            }
            ByteBuffer samples = buffer.map(true);
            if (samples == null) unavailable = true;
            else try {
                apply(samples);
            } finally {
                buffer.unmap();
            }
        } catch (RuntimeException e) {
            unavailable = true;
        }
        return PadProbeReturn.OK;
    }

    private boolean matches(Pad pad) {
        Caps caps = pad.getCurrentCaps();
        if (caps == null) return false;
        try {
            if (!caps.isFixed()) return false;
            Structure pcm = caps.getStructure(0);
            return pcm.hasName("audio/x-raw") && format.equals(pcm.getString("format"))
                    && "interleaved".equals(pcm.getString("layout"))
                    && rate == pcm.getInteger("rate") && channels == pcm.getInteger("channels");
        } finally {
            caps.dispose();
        }
    }

    // 连续跨过缓冲区边界，末帧严格落在目标增益上。
    void apply(ByteBuffer data) {
        int stride = channels * sample.bytes;
        if (data.remaining() % stride != 0) {
            unavailable = true;
            return;
        }
        data.order(order);
        int start = data.position();
        double next = gain;
        for (int i = start; i < data.limit(); i += stride) {
            if (position == frames && target == 1) break;
            if (position < frames) position++;
            next = position == frames ? target : from + (target - from) * PlaybackPolicy.fadeProgress(position, frames, quadratic);
            if (next == 0) {
                // 静音尾部直接清零，同时消除浮点负零。
                for (int offset = i; offset < data.limit(); offset++) data.put(offset, (byte) 0);
                break;
            }
            for (int offset = i; offset < i + stride; offset += sample.bytes) scale(data, offset, next);
        }
        gain = next;
    }

    // 对整数样本舍入并保持原位深，24 位紧凑格式先展开符号位。
    private void scale(ByteBuffer data, int i, double value) {
        switch (sample) {
            case F32:
                data.putFloat(i, (float) (data.getFloat(i) * value));
                break;
            case F64:
                data.putDouble(i, data.getDouble(i) * value);
                break;
            case S16:
                data.putShort(i, (short) Math.round(data.getShort(i) * value));
                break;
            case S24:
                int high = order == ByteOrder.BIG_ENDIAN ? i : i + 2;
                int low = order == ByteOrder.BIG_ENDIAN ? i + 2 : i;
                int raw = data.get(high) << 16 | (data.get(i + 1) & 255) << 8 | (data.get(low) & 255);
                int scaled = (int) Math.round(raw * value);
                data.put(high, (byte) (scaled >> 16));
                data.put(i + 1, (byte) (scaled >> 8));
                data.put(low, (byte) scaled);
                break;
            case S24_32:
            case S32:
                data.putInt(i, (int) Math.round(data.getInt(i) * value));
                break;
        }
    }

    // 频谱混合需要逐样本淡化包络的当前增益。
    double currentGain() {
        return gain;
    }

    // 包络生效期间上游只应用用户音量，结束后才交还静音控制。
    double volumeFactor() {
        return complete() ? target : 1;
    }

    boolean complete() {
        return gain == target;
    }

    boolean unavailable() {
        return unavailable;
    }

    // 快速反向操作时，从最后实际处理的增益继续。
    synchronized double stop() {
        stopped = true;
        return gain;
    }
}
