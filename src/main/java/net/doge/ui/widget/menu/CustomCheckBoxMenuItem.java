package net.doge.ui.widget.menu;

import net.doge.ui.widget.checkbox.AnimatedCheckBoxIcon;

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
        setIcon(checkIcon);
    }

    public void updateIconStyle() {
        checkIcon.updateStyle();
        repaint();
    }
}
