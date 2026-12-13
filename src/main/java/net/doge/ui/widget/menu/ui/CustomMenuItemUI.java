package net.doge.ui.widget.menu.ui;

import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.menu.CustomCheckBoxMenuItem;

import javax.swing.*;
import javax.swing.plaf.basic.BasicMenuItemUI;
import java.awt.*;
import java.util.Arrays;

/**
 * @author Doge
 * @description 菜单项元素标签自定义 UI
 * @date 2020/12/13
 */
public class CustomMenuItemUI extends BasicMenuItemUI {
    @Override
    protected void installDefaults() {
        super.installDefaults();
        refreshColors();
    }

    public void refreshColors() {
        refreshColors(ThemeManager.target());
    }

    // 同步普通、禁用、选中和快捷键提示的颜色。
    public void refreshColors(ThemeColors colors) {
        selectionForeground = colors.text;
        disabledForeground = colors.disabled;
        acceleratorForeground = colors.secondary;
        acceleratorSelectionForeground = colors.accent;
    }

    // 滚动视口和网格不属于 Swing 菜单路径，悬停时以实际弹出菜单作为父级。
    @Override
    public MenuElement[] getPath() {
        if (!(menuItem.getParent() instanceof JPopupMenu)) {
            Container popup = SwingUtilities.getAncestorOfClass(JPopupMenu.class, menuItem);
            MenuElement[] path = MenuSelectionManager.defaultManager().getSelectedPath();
            for (int i = path.length - 1; i >= 0; i--) {
                if (path[i] != popup) continue;
                MenuElement[] next = Arrays.copyOf(path, i + 2);
                next[i + 1] = menuItem;
                return next;
            }
        }
        return super.getPath();
    }

    // 开关允许连续调整，命令和单选项继续由 Swing 关闭整条路径。
    @Override
    protected void doClick(MenuSelectionManager manager) {
        if (menuItem instanceof CustomCheckBoxMenuItem) menuItem.doClick(0);
        else super.doClick(manager);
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
