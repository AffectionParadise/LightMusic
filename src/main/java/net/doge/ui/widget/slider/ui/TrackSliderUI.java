package net.doge.ui.widget.slider.ui;

import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.entity.core.ui.UIStyle;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.util.core.math.MathUtil;
import net.doge.util.ui.ColorUtil;
import net.doge.util.ui.GraphicsUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;

/**
 * 允许在水平轨道上直接拖动，同时保留 Swing 的键盘步进。
 */
public final class TrackSliderUI extends FocuslessSliderUI {
    public TrackSliderUI(JSlider slider) {
        super(slider);
    }

    @Override
    protected Dimension getThumbSize() {
        return new HDDimension(18, 18);
    }

    @Override
    public void paintTrack(Graphics g) {
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        int thickness = ScaleUtil.scale(4);
        int y = trackRect.y + (trackRect.height - thickness) / 2;
        Color color = UIStyleStorage.currUIStyle.getSliderColor();
        canvas.setColor(ColorUtil.deriveAlpha(slider.getForeground(), 0.20f));
        canvas.fillRoundRect(trackRect.x, y, trackRect.width, thickness, thickness, thickness);
        canvas.setColor(ColorUtil.deriveAlpha(color, slider.isEnabled() ? 1f : .32f));
        canvas.fillRoundRect(trackRect.x, y, thumbRect.x + thumbRect.width / 2 - trackRect.x + 1,
                thickness, thickness, thickness);
        canvas.dispose();
    }

    @Override
    public void paintThumb(Graphics g) {
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        UIStyle theme = UIStyleStorage.currUIStyle;
        float opacity = slider.isEnabled() ? 1f : .32f;
        canvas.setColor(ColorUtil.deriveAlpha(theme.getTextColor(), opacity));
        canvas.fillOval(thumbRect.x, thumbRect.y, thumbRect.width, thumbRect.height);
        canvas.setColor(ColorUtil.deriveAlpha(theme.getSliderColor(), opacity));
        canvas.drawOval(thumbRect.x, thumbRect.y, thumbRect.width - 1, thumbRect.height - 1);
        canvas.dispose();
    }

    @Override
    protected TrackListener createTrackListener(JSlider slider) {
        return new TrackListener() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!slider.isEnabled() || !SwingUtilities.isLeftMouseButton(e)) return;
                slider.requestFocusInWindow();
                slider.setValueIsAdjusting(true);
                updateValue(e);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (slider.getValueIsAdjusting()) updateValue(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!slider.getValueIsAdjusting() || !SwingUtilities.isLeftMouseButton(e)) return;
                updateValue(e);
                slider.setValueIsAdjusting(false);
            }

            private void updateValue(MouseEvent e) {
                int value = valueForXPosition(e.getX());
                int step = slider.getSnapToTicks() ? Math.max(1, slider.getMinorTickSpacing()) : 1;
                slider.setValue(MathUtil.clamp(Math.round((float) value / step) * step, slider.getMinimum(), slider.getMaximum()));
            }
        };
    }
}
