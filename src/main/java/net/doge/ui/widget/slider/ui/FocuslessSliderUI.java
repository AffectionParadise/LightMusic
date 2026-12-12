package net.doge.ui.widget.slider.ui;

import net.doge.ui.theme.ThemeIcon;
import net.doge.infra.image.GraphicsUtil;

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
