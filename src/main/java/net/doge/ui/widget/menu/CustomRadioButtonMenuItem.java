package net.doge.ui.widget.menu;

import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.util.core.img.ImageUtil;
import net.doge.util.lmdata.manager.LMIconManager;

import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description 自定义单选菜单项
 * @date 2020/12/13
 */
public class CustomRadioButtonMenuItem extends CustomMenuItem {
    // 选定点图标
    private static final ImageIcon dotIcon = LMIconManager.getIcon("menu.dot");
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
        this(text, false);
    }

    // 动态切换选中项时可保留圆点的占位，避免菜单文字重新对齐
    public CustomRadioButtonMenuItem(String text, boolean reserveIconSpace) {
        super(text);
        this.reserveIconSpace = reserveIconSpace;
        if (reserveIconSpace) updateIconStyle();
    }

    @Override
    public void setSelected(boolean b) {
        super.setSelected(b);
        updateIconStyle();
    }

    public void updateIconStyle() {
        if (isSelected()) {
            Color iconColor = UIStyleStorage.currUIStyle.getIconColor();
            setIcon(ImageUtil.dye(dotIcon, iconColor));
        } else setIcon(reserveIconSpace ? EMPTY_DOT : null);
    }
}
