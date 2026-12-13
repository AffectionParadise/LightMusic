package net.doge.ui.widget.button;

import net.doge.ui.UiAppearance;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.tooltip.CustomToolTip;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;

/**
 * 为自绘开关保留 Swing 的选中模型、键盘操作和无障碍支持。
 */
public class CustomToggleButton extends JToggleButton {
    public CustomToggleButton() {
        this(null);
    }

    public CustomToggleButton(String text) {
        super(text);
        UiAppearance.track(this);
        setFont(Fonts.NORMAL);
        setForeground(ThemeManager.target().text);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing())
                getModel().setRollover(false);
        });
    }

    @Override
    public JToolTip createToolTip() {
        return CustomToolTip.forComponent(this);
    }
}
