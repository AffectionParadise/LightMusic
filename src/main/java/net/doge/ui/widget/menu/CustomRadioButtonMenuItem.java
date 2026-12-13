package net.doge.ui.widget.menu;

import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;

import javax.accessibility.AccessibleContext;
import javax.accessibility.AccessibleRole;
import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description 自定义单选菜单项
 * @date 2020/12/13
 */
public class CustomRadioButtonMenuItem extends CustomMenuItem {
    // 选定点图标
    private static final ImageIcon dotIcon = ThemeIcon.load("form.dot");
    private static final Icon EMPTY_DOT = new Icon() {
        @Override
        public int getIconWidth() {
            return dotIcon.getIconWidth();
        }

        @Override
        public int getIconHeight() {
            return dotIcon.getIconHeight();
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
        }
    };
    private final boolean reserveIconSpace;

    public CustomRadioButtonMenuItem() {
        this(null);
    }

    public CustomRadioButtonMenuItem(String text) {
        this(text, true);
    }

    // 动态切换选中项时可保留圆点的占位，避免菜单文字重新对齐
    public CustomRadioButtonMenuItem(String text, boolean reserveIconSpace) {
        super(text);
        this.reserveIconSpace = reserveIconSpace;
        if (reserveIconSpace) updateIconTheme();
    }

    @Override
    public void setSelected(boolean b) {
        super.setSelected(b);
        updateIconTheme();
    }

    public void updateIconTheme() {
        if (isSelected()) {
            Color iconColor = ThemeManager.target().accent;
            setDisabledIcon(ThemeIcon.dye(dotIcon, ThemeManager.target().disabled));
            setIcon(ThemeIcon.dye(dotIcon, iconColor));
        } else {
            setIcon(reserveIconSpace ? EMPTY_DOT : null);
            setDisabledIcon(getIcon());
        }
    }

    @Override
    public AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) accessibleContext = new AccessibleAbstractButton() {
            @Override
            public AccessibleRole getAccessibleRole() {
                return AccessibleRole.RADIO_BUTTON;
            }
        };
        return accessibleContext;
    }
}
