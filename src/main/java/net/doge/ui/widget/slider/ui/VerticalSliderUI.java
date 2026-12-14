package net.doge.ui.widget.slider.ui;

import net.doge.infra.image.ScaleUtil;
import net.doge.ui.theme.ThemeManager;

import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description 垂直滑动条自定义 UI
 * @date 2020/12/13
 */
public class VerticalSliderUI extends FocuslessSliderUI {

    public VerticalSliderUI(JSlider slider) {
        super(slider);
    }

    @Override
    public void paintThumb(Graphics g) {
        paintThumbIcon(g, ThemeManager.colors().slider, null, 1f);
    }

    // 正负增益从同一条 0 dB 基准线向两端绘制。
    @Override
    public void paintTrack(Graphics g) {
        Graphics2D canvas = trackCanvas(g);
        int width = ScaleUtil.scale(4);
        int x = (int) Math.round(thumbRect.getCenterX() - width / 2d);
        int y = thumbRect.y + thumbRect.height / 2, zero = yPositionForValue(0);
        canvas.setColor(ThemeManager.colors().track);
        canvas.fillRoundRect(x, trackRect.y, width, trackRect.height, width, width);
        paintFilledTrack(canvas, ThemeManager.colors().slider, x, Math.min(y, zero), width, Math.abs(y - zero));
        canvas.setColor(ThemeManager.colors().secondary);
        canvas.drawLine(x - width, zero, x + 2 * width, zero);
        canvas.dispose();
    }
}
