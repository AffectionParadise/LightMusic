package net.doge.ui.widget.button.listener;

import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.Theme;
import net.doge.ui.widget.button.TabButton;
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
public class TabButtonMouseAdapter extends MouseAdapter {
    private final TabButton b;

    public TabButtonMouseAdapter(TabButton b) {
        this.b = b;
    }

    @Override
    public void mouseEntered(MouseEvent e) {
        if (!b.isEnabled()) return;
        Theme theme = ThemeManager.displayed();
        Color iconColor = theme.getIconColor();
        Color textColor = theme.getTextColor();
        Color btc = ColorUtil.brighter(textColor);
        Color bic = ColorUtil.brighter(iconColor);
        b.updateIconColor(bic);
        b.setForeground(btc);
        b.transitionDrawBg(true);
    }

    @Override
    public void mouseExited(MouseEvent e) {
        if (!b.isEnabled()) return;
        Theme theme = ThemeManager.displayed();
        Color textColor = theme.getTextColor();
        b.updateIconTheme();
        b.setForeground(textColor);
        b.transitionDrawBg(b.isActive());
    }

    @Override
    public void mousePressed(MouseEvent e) {
        if (!b.isEnabled() || !SwingUtilities.isLeftMouseButton(e)) return;
        Theme theme = ThemeManager.displayed();
        Color iconColor = theme.getIconColor();
        Color textColor = theme.getTextColor();
        Color dtc = ColorUtil.darker(textColor);
        Color dic = ColorUtil.darker(iconColor);
        b.updateIconColor(dic);
        b.setForeground(dtc);
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (!b.isEnabled() || !SwingUtilities.isLeftMouseButton(e)) return;
        Theme theme = ThemeManager.displayed();
        Color iconColor = theme.getIconColor();
        Color textColor = theme.getTextColor();
        Color btc = ColorUtil.brighter(textColor);
        Color bic = ColorUtil.brighter(iconColor);
        boolean c = b.getVisibleRect().contains(e.getPoint());
        b.updateIconColor(c ? bic : iconColor);
        b.setForeground(c ? btc : textColor);
    }
}
