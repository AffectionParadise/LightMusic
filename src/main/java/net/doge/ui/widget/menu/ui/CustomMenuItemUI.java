package net.doge.ui.widget.menu.ui;

import net.doge.ui.theme.ThemeManager;

import javax.swing.JMenuItem;
import javax.swing.plaf.basic.BasicMenuItemUI;
import java.awt.*;

/**
 * @author Doge
 * @description 菜单项元素标签自定义 UI
 * @date 2020/12/13
 */
public class CustomMenuItemUI extends BasicMenuItemUI {
    public CustomMenuItemUI() {
        refreshColors();
    }

    public void refreshColors() {
        selectionForeground = ThemeManager.target().text;
        disabledForeground = ThemeManager.target().disabled;
    }

    // 圆角底色由 CustomMenuItem 绘制，禁止 Swing 再叠加瞬时矩形。
    @Override
    protected void paintBackground(Graphics g, JMenuItem item, Color color) {
    }

    @Override
    protected void paintText(Graphics g, JMenuItem item, Rectangle bounds, String text) {
        selectionForeground = item.getForeground();
        super.paintText(g, item, bounds, text);
    }
}
