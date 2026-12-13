package net.doge.ui.widget.menu;

import net.doge.ui.widget.checkbox.AnimatedCheckBoxIcon;

import javax.accessibility.AccessibleContext;
import javax.accessibility.AccessibleRole;
import javax.swing.*;

/**
 * @author Doge
 * @description 自定义勾选菜单项
 * @date 2020/12/13
 */
public class CustomCheckBoxMenuItem extends CustomMenuItem {
    private final AnimatedCheckBoxIcon checkIcon;

    public CustomCheckBoxMenuItem() {
        this(null);
    }

    public CustomCheckBoxMenuItem(String text) {
        super(text);
        checkIcon = new AnimatedCheckBoxIcon(this);
        setHorizontalTextPosition(SwingConstants.TRAILING);
        setIcon(checkIcon);
        setDisabledIcon(checkIcon);
    }

    public void updateIconTheme() {
        checkIcon.updateTheme();
        repaint();
    }

    @Override
    public AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) accessibleContext = new AccessibleAbstractButton() {
            @Override
            public AccessibleRole getAccessibleRole() {
                return AccessibleRole.CHECK_BOX;
            }
        };
        return accessibleContext;
    }
}
