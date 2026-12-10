package net.doge.ui.widget.panel;

import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.ui.widget.border.InputFocusOutline;
import net.doge.util.ui.ColorUtil;
import net.doge.util.ui.GraphicsUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;

/**
 * 与设置页共用主题色、圆角和边缘强调的卡片。
 */
public final class RoundedCard extends CustomPanel {
    private final float fillOpacity;
    private final boolean outlined;
    private final int arc;
    private float emphasis;
    private InputFocusOutline focusOutline;

    public RoundedCard(float fillOpacity, boolean outlined, LayoutManager layout) {
        this(fillOpacity, outlined, layout, 12);
    }

    // 按使用场景指定圆角直径
    public RoundedCard(float fillOpacity, boolean outlined, LayoutManager layout, int arc) {
        super(layout);
        this.fillOpacity = fillOpacity;
        this.outlined = outlined;
        this.arc = ScaleUtil.scale(arc);
    }

    // 锚点滚动结束后，设置卡片可按时序强调边缘
    public void setEmphasis(float emphasis) {
        this.emphasis = emphasis;
        repaint();
    }

    // 包含图标和搜索框的卡片在输入框聚焦时强调边缘
    public void highlightOnFocus(JComponent field) {
        focusOutline = new InputFocusOutline(field, this::repaint);
    }

    @Override
    public void paintComponent(Graphics g) {
        paintSurface(g, getWidth(), getHeight(), getExtendedOpacity());
        if (focusOutline != null) focusOutline.paint(g, getWidth(), getHeight(), getExtendedOpacity());
    }

    // 保持设置页底图可见，并按当前主题绘制边缘
    private void paintSurface(Graphics g, int width, int height, float opacity) {
        if (width <= 0 || height <= 0 || opacity <= 0f) return;
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        GraphicsUtil.srcOver(canvas, opacity);
        Color textColor = UIStyleStorage.currUIStyle.getTextColor();
        canvas.setColor(ColorUtil.deriveAlpha(textColor, fillOpacity));
        canvas.fillRoundRect(0, 0, width, height, arc, arc);
        if (outlined) {
            canvas.setColor(ColorUtil.deriveAlpha(textColor, 0.22f));
            canvas.drawRoundRect(0, 0, width - 1, height - 1, arc, arc);
        }
        if (emphasis > 0f) {
            int inset = ScaleUtil.scale(1);
            int innerArc = Math.max(0, arc - 2 * inset);
            canvas.setStroke(new BasicStroke(ScaleUtil.scale(2)));
            canvas.setColor(ColorUtil.deriveAlpha(textColor, 0.9f * emphasis));
            canvas.drawRoundRect(inset, inset, width - 2 * inset - 1, height - 2 * inset - 1, innerArc, innerArc);
        }
        canvas.dispose();
    }
}
