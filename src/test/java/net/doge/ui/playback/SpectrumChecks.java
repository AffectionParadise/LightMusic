package net.doge.ui.playback;

import net.doge.playback.audio.SpectrumFrame;
import net.doge.playback.audio.VisualSpectrumProcessor;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.theme.ThemeManager;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import static net.doge.playback.audio.SpectrumConstants.*;

// 验证频谱帧隔离、频率映射、缩放与八种样式的离屏绘制。
public final class SpectrumChecks {
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        snapshots();
        for (int rate : new int[]{44100, 48000, 96000}) sweep(rate);
        SwingUtilities.invokeAndWait(SpectrumChecks::paint);
    }

    // 不允许生产者、消费者或过期的淡出轨污染当前帧。
    private static void snapshots() {
        float[] raw = {Float.NaN, Float.NEGATIVE_INFINITY, -20, -100};
        SpectrumFrame frame = new SpectrumFrame(7, 0, 48000, raw);
        raw[2] = 0;
        frame.magnitudes()[2] = 0;
        check(Arrays.equals(frame.magnitudes(), new float[]{THRESHOLD, THRESHOLD, -20, THRESHOLD}), "snapshot");
        float[] mixed = frame.mix(.5, frame, .5);
        check(Math.abs(mixed[2] + 23.0103) < .001, "power mixing");
        SpectrumFrame stale = new SpectrumFrame(1, 200_000_000, 44100, raw);
        check(Arrays.equals(frame.mix(1, stale, 1), frame.magnitudes()), "stale tail");
    }

    // 不同采样率的同一频率应落入对应 Mel 频带，静音后应回落到零。
    private static void sweep(int rate) {
        VisualSpectrumProcessor processor = new VisualSpectrumProcessor(ANALYSIS_BANDS, 1, rate);
        float[] bins = new float[NUM_BANDS];
        int previous = -1;
        for (int hz : new int[]{110, 440, 1000, 4000, 8000}) {
            Arrays.fill(bins, THRESHOLD);
            bins[2 * hz * NUM_BANDS / rate] = -3;
            processor.reset();
            double[] values = processor.process(bins, UPDATE_INTERVAL);
            int peak = 0;
            for (int i = 0; i < values.length; i++) {
                check(values[i] >= 0 && values[i] <= 1, "invalid level");
                if (values[i] > values[peak]) peak = i;
            }
            check(values[peak] > 0 && peak > previous, "peak " + hz + " at " + rate);
            previous = peak;
        }
        Arrays.fill(bins, Float.NaN);
        for (int i = 0; i < 60; i++) processor.process(bins, UPDATE_INTERVAL);
        check(Arrays.equals(new double[ANALYSIS_BANDS], processor.process(bins, UPDATE_INTERVAL)), "silence");
        Arrays.fill(bins, -25);
        double last = 0;
        for (int mode = 0; mode < 3; mode++) {
            processor.reset();
            processor.configure(mode, false, 10000);
            double start = processor.process(bins, UPDATE_INTERVAL)[0];
            check(start > last, "attack");
            last = start;
        }
    }

    // 窄窗重采样保持整段能量，所有颜色与样式都能绘制，旧索引仍可读取。
    private static void paint() {
        double[] input = new double[ANALYSIS_BANDS];
        for (int i = 0; i < input.length; i++) input[i] = .5 + Math.sin(i * .25) * .4;
        SpectrumPainter painter = new SpectrumPainter();
        int original = ThemeManager.spectrum;
        try {
            for (int n : new int[]{13, 45, 96, 67}) {
                double[] sampled = new double[n];
                SpectrumPainter.resample(input, input.length, sampled, n);
                check(Math.abs(Arrays.stream(input).average().getAsDouble()
                        - Arrays.stream(sampled).average().getAsDouble()) < 1e-8, "area");
                for (int style = 0; style < STYLE_IDS.length; style++) {
                    check(styleIndex(style) == style && styleIndex(STYLE_IDS[style]) == style, "style migration");
                    for (int palette = 0; palette < 4; palette++) {
                        ThemeManager.spectrum = palette;
                        BufferedImage image = new BufferedImage(n * 6, 38, BufferedImage.TYPE_INT_ARGB);
                        Graphics2D g = image.createGraphics();
                        try {
                            painter.draw(g, sampled, n, image.getWidth(), image.getHeight(), style,
                                    SpectrumPainter.primary(), true, .8f);
                        } finally {
                            g.dispose();
                        }
                        int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
                        check(Arrays.stream(pixels).anyMatch(pixel -> (pixel >>> 24) > 0), "empty style " + style);
                    }
                }
            }
            check(styleIndex(-1) == GROUND && styleIndex("unknown") == GROUND, "unsupported style");
        } finally {
            ThemeManager.spectrum = original;
        }
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
