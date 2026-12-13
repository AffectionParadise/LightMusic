package net.doge.ui.widget.slider.ui;

import net.doge.ui.theme.ThemeIcon;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.*;

/**
 * 统一滑块的焦点外观，同时保留键盘操作。
 */
public class FocuslessSliderUI extends BasicSliderUI {
    private ImageIcon thumb, outline;
    private Color fillColor, outlineColor;

    public FocuslessSliderUI(JSlider slider) {
        super(slider);
    }

    // 三层低透明度外晕，无需为每帧分配模糊位图。
    protected final void paintFilledTrack(Graphics2D canvas, Color color, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        int arc = Math.min(width, height);
        canvas.setColor(color);
        if (slider.isEnabled()) {
            for (int i = 3; i > 0; i--) {
                int spread = ScaleUtil.scale(i);
                GraphicsUtil.srcOver(canvas, .12f / i);
                canvas.fillRoundRect(x - spread, y - spread, width + spread * 2, height + spread * 2,
                        arc + spread * 2, arc + spread * 2);
            }
        }
        GraphicsUtil.srcOver(canvas, slider.isEnabled() ? 1f : .32f);
        canvas.fillRoundRect(x, y, width, height, arc, arc);
    }

    // 滑块复用开关的 SVG 圆点，颜色变化时才更新底图
    protected final void paintThumbIcon(Graphics g, int size, int shift, Color fill, Color border, float opacity) {
        if (!fill.equals(fillColor)) {
            fillColor = fill;
            thumb = ThemeIcon.dye(ThemeIcon.load("form.circle", size), fill);
        }
        if (border != null && !border.equals(outlineColor)) {
            outlineColor = border;
            outline = ThemeIcon.dye(ThemeIcon.load("form.ring", size), border);
        }
        int x = thumbRect.x + (thumbRect.width - thumb.getIconWidth()) / 2 + shift;
        int y = thumbRect.y + (thumbRect.height - thumb.getIconHeight()) / 2;
        Graphics2D canvas = GraphicsUtil.srcOver(g.create(), opacity);
        thumb.paintIcon(slider, canvas, x, y);
        if (border != null) outline.paintIcon(slider, canvas, x, y);
        canvas.dispose();
    }

    @Override
    public final void paintFocus(Graphics g) {
        // 轨道和滑块已经提供状态反馈，无须额外绘制焦点框。
    }
}
