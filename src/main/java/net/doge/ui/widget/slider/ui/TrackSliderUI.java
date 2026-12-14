package net.doge.ui.widget.slider.ui;

import net.doge.ui.theme.Theme;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import java.awt.*;

/**
 * 允许在水平轨道上直接拖动，同时保留 Swing 的键盘步进。
 */
public final class TrackSliderUI extends FocuslessSliderUI {
    public TrackSliderUI(JSlider slider) {
        super(slider);
    }

    @Override
    public void paintTrack(Graphics g) {
        Graphics2D canvas = trackCanvas(g);
        int thickness = ScaleUtil.scale(4);
        int y = (int) Math.round(thumbRect.getCenterY() - thickness / 2d);
        Color color = ThemeManager.colors().slider;
        GraphicsUtil.srcOver(canvas, .66f);
        canvas.setColor(ThemeManager.colors().track);
        canvas.fillRoundRect(trackRect.x, y, trackRect.width, thickness, thickness, thickness);
        int position = thumbRect.x + thumbRect.width / 2;
        int origin = xPositionForValue(slider.getMinimum());
        if (slider instanceof CustomSlider) {
            Integer neutral = ((CustomSlider) slider).neutral();
            if (neutral != null && neutral > slider.getMinimum() && neutral < slider.getMaximum()) {
                int mark = xPositionForValue(neutral);
                canvas.setColor(ThemeManager.colors().secondary);
                canvas.drawLine(mark, y - thickness, mark, y + 2 * thickness);
                if (neutral == 0) origin = mark;
            }
        }
        paintFilledTrack(canvas, color, Math.min(position, origin), y, Math.abs(position - origin), thickness);
        canvas.dispose();
    }

    @Override
    public void paintThumb(Graphics g) {
        Theme theme = ThemeManager.displayed();
        paintThumbIcon(g, theme.getTextColor(), theme.getSliderColor(), 1f);
    }

}
