package net.doge.ui.widget.menu;

import net.doge.ui.widget.checkbox.AnimatedCheckBoxIcon;
import net.doge.infra.image.ScaleUtil;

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
        setIconTextGap(ScaleUtil.scale(6));
        setIcon(checkIcon);
        setDisabledIcon(checkIcon);
    }

    public void updateIconTheme() {
        checkIcon.updateTheme();
        repaint();
    }
}
