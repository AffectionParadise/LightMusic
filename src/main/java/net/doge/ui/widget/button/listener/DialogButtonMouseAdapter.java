package net.doge.ui.widget.button.listener;

import net.doge.ui.widget.button.DialogButton;
import net.doge.util.ui.ColorUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * @author Doge
 * @description 改变按钮样式的监听器
 * @date 2021/1/10
 */
public class DialogButtonMouseAdapter extends MouseAdapter {
    private final DialogButton b;
    private Color restingColor;

    public DialogButtonMouseAdapter(DialogButton b) {
        this.b = b;
        b.addPropertyChangeListener("enabled", e -> {
            if (!b.isEnabled()) restoreColor();
        });
    }

    @Override
    public void mouseEntered(MouseEvent e) {
        if (!b.isEnabled()) return;
        b.setForeground(ColorUtil.brighter(restingColor()));
        b.transitionHighlightBg(true);
    }

    @Override
    public void mouseExited(MouseEvent e) {
        if (!b.isEnabled()) return;
        restoreColor();
        b.transitionHighlightBg(false);
    }

    @Override
    public void mousePressed(MouseEvent e) {
        if (!b.isEnabled() || !SwingUtilities.isLeftMouseButton(e)) return;
        b.setHighlightBg(false);
        b.setForeground(ColorUtil.darker(restingColor()));
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (!b.isEnabled() || !SwingUtilities.isLeftMouseButton(e)) return;
        boolean inside = b.getVisibleRect().contains(e.getPoint());
        b.setHighlightBg(inside);
        if (inside) b.setForeground(ColorUtil.brighter(restingColor()));
        else restoreColor();
    }

    private Color restingColor() {
        if (restingColor == null) restingColor = b.getForeground();
        return restingColor;
    }

    private void restoreColor() {
        if (restingColor == null) return;
        b.setForeground(restingColor);
        restingColor = null;
    }
}
