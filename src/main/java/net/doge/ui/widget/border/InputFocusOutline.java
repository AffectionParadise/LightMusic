package net.doge.ui.widget.border;

import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.util.ui.GraphicsUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/**
 * 为聚焦的输入框绘制统一的主题强调边框。
 */
public final class InputFocusOutline {
    private final OpacityTransition focus;

    public InputFocusOutline(JComponent input, Runnable repaint) {
        focus = new OpacityTransition(input, repaint);
        input.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                focus.transitionTo(true);
            }

            @Override
            public void focusLost(FocusEvent e) {
                focus.transitionTo(false);
            }
        });
        focus.transitionTo(input.isFocusOwner());
    }

    // 边框随焦点变化渐显或渐隐
    public void paint(Graphics g, int width, int height, float opacity) {
        paintOutline(g, width, height, opacity * focus.getProgress());
    }

    // 文本框与可选按钮共用相同的强调边框
    public static void paintOutline(Graphics g, int width, int height, float opacity) {
        float alpha = opacity * 0.9f;
        int inset = ScaleUtil.scale(1);
        if (alpha <= 0f || width <= 2 * inset || height <= 2 * inset) return;
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        GraphicsUtil.srcOver(canvas, alpha);
        canvas.setColor(UIStyleStorage.currUIStyle.getTextColor());
        canvas.setStroke(new BasicStroke(ScaleUtil.scale(2)));
        int arc = ScaleUtil.scale(10);
        canvas.drawRoundRect(inset, inset, width - 2 * inset - 1, height - 2 * inset - 1, arc, arc);
        canvas.dispose();
    }
}
