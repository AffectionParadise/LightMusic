package net.doge.ui.widget.slider.ui;

import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description 静默的进度条自定义 UI
 * @date 2020/12/13
 */
public class MuteSliderUI extends FocuslessSliderUI {

    // 休息模式，只画一个透明的满条
    private boolean rest;

    public MuteSliderUI(JSlider slider) {
        super(slider);
    }

    public void setRest(boolean rest) {
        this.rest = rest;
        slider.repaint();
    }

    /**
     * 自定义把手
     *
     * @param g
     */
    @Override
    public void paintThumb(Graphics g) {

    }

    /**
     * 自定义滑道
     *
     * @param g
     */
    @Override
    public void paintTrack(Graphics g) {
        Graphics2D g2d = GraphicsUtil.setup(g.create());
        CustomSlider sli = (CustomSlider) slider;
        float extendedOpacity = sli.getExtendedOpacity();
        g2d.setColor(ThemeManager.colors().secondary);
        int filled = Math.clamp(thumbRect.x + thumbRect.width / 2 - trackRect.x, 0, trackRect.width);
        int thy = trackRect.y + ScaleUtil.scale(5), height = trackRect.height - ScaleUtil.scale(10), arc = ScaleUtil.scale(6);
        // 画未填充部分
        if (!rest) {
            GraphicsUtil.srcOver(g2d, extendedOpacity * 0.2f);
            g2d.fillRoundRect(trackRect.x, thy, trackRect.width, height, arc, arc);
        }
        // 画已填充部分
        g2d.setColor(ThemeManager.colors().slider);
        GraphicsUtil.srcOver(g2d, extendedOpacity * (rest ? 0.5f : 1f));
        g2d.fillRoundRect(trackRect.x, thy, filled, height, arc, arc);
        g2d.dispose();
    }

    @Override
    protected TrackListener createTrackListener(JSlider slider) {
        return null;
    }
}
