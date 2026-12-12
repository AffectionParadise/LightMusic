package net.doge.ui.shell.navigation;

import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.Theme;
import net.doge.infra.image.ColorUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * @author Doge
 * @description 改变按钮样式的监听器
 * @date 2021/1/10
 */
public class ChangePaneButtonMouseAdapter extends MouseAdapter {
    private final ChangePaneButton b;

    public ChangePaneButtonMouseAdapter(ChangePaneButton b) {
        this.b = b;
    }

    @Override
    public void mouseEntered(MouseEvent e) {
        if (!b.isEnabled()) return;
        Theme theme = ThemeManager.displayed();
        Color textColor = theme.getTextColor();
        Color btc = ColorUtil.brighter(textColor);
        b.setForeground(btc);
        b.transitionDrawMask(true);
    }

    @Override
    public void mouseExited(MouseEvent e) {
        if (!b.isEnabled()) return;
        Theme theme = ThemeManager.displayed();
        Color textColor = theme.getTextColor();
        b.setForeground(textColor);
        b.transitionDrawMask(false);
    }

    @Override
    public void mousePressed(MouseEvent e) {
        if (!SwingUtilities.isLeftMouseButton(e)) return;
        Theme theme = ThemeManager.displayed();
        Color textColor = theme.getTextColor();
        Color dtc = ColorUtil.darker(textColor);
        b.setForeground(dtc);
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        Theme theme = ThemeManager.displayed();
        Color textColor = theme.getTextColor();
        Color btc = ColorUtil.brighter(textColor);
        boolean c = b.getVisibleRect().contains(e.getPoint());
        b.setForeground(c ? btc : textColor);
    }
}
