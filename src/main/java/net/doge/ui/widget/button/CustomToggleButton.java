package net.doge.ui.widget.button;

import net.doge.constant.core.ui.Fonts;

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
        setFont(Fonts.NORMAL);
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
}
