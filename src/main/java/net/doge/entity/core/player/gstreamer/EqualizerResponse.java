package net.doge.entity.core.player.gstreamer;

import net.doge.entity.core.player.gstreamer.AudioEffectSettings.Equalizer;

import java.util.ArrayList;
import java.util.List;

/**
 * 计算 GStreamer 均衡器在 44.1 kHz 下的频率响应。
 */
public final class EqualizerResponse {
    static final int SAMPLE_RATE = 44100;
    private static final double MIN_FREQUENCY = 20;
    private static final double FREQUENCY_RANGE = 1000;
    private static final double GRAPHIC_STEP = Math.pow(FREQUENCY_RANGE, 1.0 / AudioEffectSettings.GRAPHIC_FREQUENCIES.length);

    private final List<Band> bands = new ArrayList<>();

    public EqualizerResponse(Equalizer equalizer, boolean parametric) {
        if (parametric) {
            for (int i = 0; i < equalizer.parametricGains.length; i++)
                add(equalizer.frequencies[i], equalizer.bandwidths[i], equalizer.parametricGains[i], 0);
        } else {
            double edge = MIN_FREQUENCY;
            for (int i = 0; i < equalizer.gains.length; i++) {
                double next = edge * GRAPHIC_STEP;
                int shelf = i == 0 ? -1 : i == equalizer.gains.length - 1 ? 1 : 0;
                add((edge + next) / 2, next - edge, equalizer.gains[i], shelf);
                edge = next;
            }
        }
    }

    private void add(double frequency, double width, double gain, int shelf) {
        if (gain != 0) bands.add(new Band(frequency, width, gain, shelf));
    }

    // 在对数横轴的位置取得对应频率
    public static double frequencyAt(double fraction) {
        return MIN_FREQUENCY * Math.pow(FREQUENCY_RANGE, fraction);
    }

    // 合并各级双二阶滤波器的增益
    public double gainAt(double frequency) {
        double omega = 2 * Math.PI * frequency / SAMPLE_RATE;
        double cos = Math.cos(omega), sin = Math.sin(omega);
        double gain = 0;
        for (Band band : bands) gain += band.gainAt(cos, sin);
        return gain;
    }

    // 扫描频响并纳入窄带中心频率，以预留频段叠加的峰值空间
    double peakBoost() {
        if (bands.isEmpty()) return 0;
        double max = Math.max(0, Math.max(gainAt(0), gainAt(SAMPLE_RATE / 2.0)));
        for (int i = 0; i <= 240; i++) max = Math.max(max, gainAt(frequencyAt(i / 240.0)));
        for (Band band : bands) max = Math.max(max, gainAt(band.frequency));
        return max;
    }

    // 采用 GStreamer 的带宽定义计算峰形和搁架滤波器的系数
    private static final class Band {
        final double frequency;
        final double n0, n1, n2, d0, d1, d2;

        Band(double frequency, double width, double db, int shelf) {
            this.frequency = frequency;
            double a = Math.pow(10, db / 40);
            double center = Math.cos(2 * Math.PI * frequency / SAMPLE_RATE);
            double alpha = Math.tan(Math.PI * width / SAMPLE_RATE);
            if (shelf == 0) {
                n0 = 1 + alpha * a;
                n1 = d1 = -2 * center;
                n2 = 1 - alpha * a;
                d0 = 1 + alpha / a;
                d2 = 1 - alpha / a;
            } else {
                double sum = a + 1, diff = a - 1;
                double delta = 2 * Math.sqrt(a) * alpha;
                double numerator = sum + shelf * diff * center;
                double denominator = sum - shelf * diff * center;
                n0 = a * (numerator + delta);
                n1 = -2 * a * (shelf * diff + sum * center);
                n2 = a * (numerator - delta);
                d0 = denominator + delta;
                d1 = 2 * (shelf * diff - sum * center);
                d2 = denominator - delta;
            }
        }

        double gainAt(double cos, double sin) {
            double realN = n1 + (n0 + n2) * cos, imagN = (n0 - n2) * sin;
            double realD = d1 + (d0 + d2) * cos, imagD = (d0 - d2) * sin;
            return 10 * Math.log10((realN * realN + imagN * imagN) / (realD * realD + imagD * imagD));
        }
    }
}
