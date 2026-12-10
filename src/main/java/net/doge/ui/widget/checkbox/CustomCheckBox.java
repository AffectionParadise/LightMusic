package net.doge.ui.widget.checkbox;

import net.doge.constant.core.ui.Fonts;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;

public class CustomCheckBox extends JCheckBox {
    private final AnimatedCheckBoxIcon checkIcon;

    public CustomCheckBox() {
        this(null);
    }

    public CustomCheckBox(String text) {
        super(text);
        checkIcon = new AnimatedCheckBoxIcon(this);
        init();
    }

    private void init() {
        setOpaque(false);
        setFocusPainted(false);
        setFont(Fonts.NORMAL);
        setIconTextGap(ScaleUtil.scale(10));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setIcon(checkIcon);
        setSelectedIcon(checkIcon);
    }

    public void updateIconStyle() {
        checkIcon.updateStyle();
        repaint();
    }
}
