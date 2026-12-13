package net.doge.ui.widget.slider.ui;

import net.doge.ui.theme.ThemeManager;

import net.doge.ui.core.dimension.HDDimension;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;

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
    protected Dimension getThumbSize() {
        return new HDDimension(20, 16);
    }

    /**
     * 自定义把手
     *
     * @param g
     */
    @Override
    public void paintThumb(Graphics g) {
        paintThumbIcon(g, 16, ScaleUtil.scale(2), ThemeManager.colors().slider, null, 1f);
    }

    /**
     * 自定义滑道
     *
     * @param g
     */
    @Override
    public void paintTrack(Graphics g) {
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        int x = trackRect.x + ScaleUtil.scale(9), width = trackRect.width - ScaleUtil.scale(14);
        int y = Math.max(trackRect.y, thumbRect.y + thumbRect.height / 2);
        canvas.setColor(ThemeManager.colors().track);
        GraphicsUtil.srcOver(canvas, .66f);
        canvas.fillRoundRect(x, trackRect.y, width, trackRect.height, width, width);
        paintFilledTrack(canvas, ThemeManager.colors().slider, x, y, width, trackRect.y + trackRect.height - y);
        canvas.dispose();
    }

    @Override
    protected TrackListener createTrackListener(JSlider s) {
        return new TrackListener() {
            private void update(MouseEvent e) {
                int min = s.getMinimum(), max = s.getMaximum();
                s.setValue((int) (min + (double) (trackRect.height - e.getY() + trackRect.y) / trackRect.height * (max - min)));
            }

            @Override
            public void mousePressed(MouseEvent e) {
                update(e);
            }

            // 拖动时重绘，避免滑块重叠绘制！
            @Override
            public void mouseDragged(MouseEvent e) {
                update(e);
            }
        };
    }
}
