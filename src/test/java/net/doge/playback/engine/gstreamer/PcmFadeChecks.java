package net.doge.playback.engine.gstreamer;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

// 直接运行可验证跨缓冲区淡化、声道一致性、位深和中途反向。
public final class PcmFadeChecks {
    public static void main(String[] args) {
        for (String endian : new String[]{"LE", "BE"}) {
            for (String type : new String[]{"S16", "S24", "S24_32", "S32", "F32", "F64"})
                checkSample(type, endian);
        }
        checkEnvelope(44100, 1);
        checkEnvelope(48000, 2);
        checkEnvelope(96000, 6);
        if (PcmFade.create("U8", 44100, 2, 0, 1, 105, false) != null) throw new AssertionError("Unsupported caps");
        PcmFade invalid = PcmFade.create("F32LE", 48000, 2, 0, 1, 105, false);
        invalid.apply(ByteBuffer.allocate(7));
        if (!invalid.unavailable() || invalid.stop() != 0) throw new AssertionError("Partial frame");
    }

    // 每个格式处理相同的两个负样本，检查首帧衰减和尾帧归零。
    private static void checkSample(String type, String endian) {
        ByteOrder order = "LE".equals(endian) ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN;
        ByteBuffer input = ByteBuffer.allocate(16).order(order);
        ByteBuffer expected = ByteBuffer.allocate(16).order(order);
        for (int i = 0; i < 2; i++) {
            put(input, type, -1002);
            put(expected, type, i == 0 ? -501 : 0);
        }
        input.flip();
        expected.flip();
        PcmFade fade = PcmFade.create(type + endian, 1000, 1, 1, 0, 2, false);
        fade.apply(input);
        if (!expected.equals(input) || !fade.complete()) throw new AssertionError(type + endian);
    }

    private static void put(ByteBuffer bytes, String type, int value) {
        switch (type) {
            case "S16":
                bytes.putShort((short) value);
                break;
            case "S24":
                if (bytes.order() == ByteOrder.BIG_ENDIAN) bytes.put((byte) (value >> 16));
                bytes.putShort((short) value);
                if (bytes.order() == ByteOrder.LITTLE_ENDIAN) bytes.put((byte) (value >> 16));
                break;
            case "F32":
                bytes.putFloat(value / 1024f);
                break;
            case "F64":
                bytes.putDouble(value / 1024d);
                break;
            default:
                bytes.putInt(value);
        }
    }

    // 模拟不等长数据块，确认每一帧连续变化且不会提前结束。
    private static void checkEnvelope(int rate, int channels) {
        PcmFade pause = PcmFade.create("F32LE", rate, channels, 1, 0, 280, true);
        int halfway = Math.round(.14f * rate);
        pause.apply(ByteBuffer.allocate(halfway * channels * 4));
        double start = pause.stop();
        if (Math.abs(start - .25) > .00001) throw new AssertionError("Pause curve");
        PcmFade play = PcmFade.create("F32LE", rate, channels, start, 1, 105, false);
        int total = (int) Math.round(.105 * rate);
        for (int frame = 0; frame < total; frame += 257) {
            ByteBuffer data = ByteBuffer.allocate(257 * channels * 4).order(ByteOrder.LITTLE_ENDIAN);
            while (data.hasRemaining()) data.putFloat(1);
            data.flip();
            play.apply(data);
            for (int i = 0; i < 257; i++) {
                double expected = Math.min(1, start + (1 - start) * (frame + i + 1) / total);
                for (int c = 0; c < channels; c++)
                    if (Math.abs(data.getFloat() - expected) > 1e-6) throw new AssertionError("Frame " + (frame + i));
            }
        }
        if (!play.complete() || play.stop() != 1) throw new AssertionError("Final gain");
    }
}
