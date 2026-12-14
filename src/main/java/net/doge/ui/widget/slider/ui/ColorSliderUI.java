package net.doge.ui.widget.slider.ui;

import net.doge.ui.theme.color.ColorContrast;

import javax.swing.*;
import java.awt.*;
import java.util.function.IntFunction;

import static net.doge.infra.image.ScaleUtil.scale;

// 取色轨道只依赖采样函数，可复用于色相条和 RGB、HSV、HSL 各通道。
public final class ColorSliderUI extends FocuslessSliderUI {
    private final IntFunction<Color> sample;

    public ColorSliderUI(JSlider slider, IntFunction<Color> sample) {
        super(slider);
        this.sample = sample;
    }

    @Override
    public void paintThumb(Graphics g) {
        Color color = sample.apply(slider.getValue());
        paintThumbIcon(g, color, ColorContrast.readable(color), 1);
    }

    @Override
    public void paintTrack(Graphics graphics) {
        int w = trackRect.width, h = scale(9);
        if (w < 2) return;
        Graphics2D g = trackCanvas(graphics);
        try {
            float[] stops = new float[7];
            Color[] colors = new Color[7];
            for (int i = 0; i < stops.length; i++) {
                stops[i] = i / 6f;
                colors[i] = sample.apply(slider.getMinimum() + Math.round(stops[i] * (slider.getMaximum() - slider.getMinimum())));
            }
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new LinearGradientPaint(trackRect.x, 0, trackRect.x + w, 0, stops, colors));
            g.fillRoundRect(trackRect.x, (int) Math.round(thumbRect.getCenterY() - h / 2d), w, h, h, h);
        } finally {
            g.dispose();
        }
    }

}
