package net.doge.ui.core;

import net.doge.ui.theme.Colors;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.popup.CustomComboPopup;
import net.doge.ui.widget.list.renderer.base.CustomListCellRenderer;
import net.doge.platform.window.WindowClickThroughHelper;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Queue;
import java.util.Set;

/**
 * @author Doge
 * @description Swing 组件工具类
 * @date 2020/12/15
 */
public class SwingUtil {
    // 排除当前显示器四周的任务栏或系统停靠栏，保留副屏原点。
    public static Rectangle usableBounds(GraphicsConfiguration screen) {
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(screen);
        Rectangle r = screen.getBounds();
        return new Rectangle(r.x + insets.left, r.y + insets.top,
                r.width - insets.left - insets.right, r.height - insets.top - insets.bottom);
    }

    /**
     * 设置组件树透明度
     *
     * @param component
     * @param opacity
     */
    public static void setTreeExtendedOpacity(Component component, float opacity) {
        if (component == null) return;
        Set<Component> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Queue<Component> queue = new ArrayDeque<>();
        queue.offer(component);
        while (!queue.isEmpty()) {
            Component comp = queue.poll();
            if (!visited.add(comp)) continue;
            // 设置组件透明度
            if (comp instanceof ExtendedOpacitySupported) {
                ((ExtendedOpacitySupported) comp).setExtendedOpacity(opacity);
            }
            // 遍历容器子组件
            if (comp instanceof Container) {
                Container container = (Container) comp;
                for (Component com : container.getComponents()) queue.offer(com);
                // JList 视图需要单独处理 CellRenderer 中的组件
                if (container instanceof JList) {
                    JList list = (JList) comp;
                    ListCellRenderer renderer = list.getCellRenderer();
                    if (renderer instanceof CustomListCellRenderer) {
                        Component com = ((CustomListCellRenderer) renderer).getRootComponent();
                        if (com != null) queue.offer(com);
                    }
                }
                // CustomComboBox 视图需要单独处理 popup 中的组件
                else if (container instanceof CustomComboBox) {
                    CustomComboBox comboBox = (CustomComboBox) comp;
                    CustomComboPopup popup = comboBox.getPopup();
                    if (popup != null) queue.offer(popup);
                }
            }
        }
    }

    /**
     * 获取 BorderLayout 容器的某个位置上的组件
     *
     * @param component
     * @param constraints
     */
    public static Component getBorderLayoutComponent(JComponent component, Object constraints) {
        LayoutManager layout = component.getLayout();
        if (layout instanceof BorderLayout) {
            BorderLayout borderLayout = (BorderLayout) layout;
            return borderLayout.getLayoutComponent(constraints);
        }
        return null;
    }

    /**
     * 调整所有组件为同一尺寸(宽度与高度取最大值)
     *
     * @param components
     */
    public static void ensureAppropriateSize(Component... components) {
        int mw = 0, mh = 0;
        for (Component component : components) {
            Dimension size = component.getPreferredSize();
            mw = Math.max(mw, size.width);
            mh = Math.max(mh, size.height);
        }
        Dimension d = new Dimension(mw, mh);
        for (Component component : components) {
            component.setPreferredSize(d);
            // 此处很重要，如果空间有余，会放大到 MaximumSize
            component.setMaximumSize(d);
        }
    }

    /**
     * 在重量级弹层显示前同步窗口及内容层的透明状态
     *
     * @param component
     */
    public static void makePopupWindowTransparent(Component component) {
        Window window = SwingUtilities.getWindowAncestor(component);
        if (!(window instanceof JWindow) || window.isVisible()) return;
        // 若弹窗继承了父窗口的透明背景，AWT 需要一次从不透明到透明的切换才会同步内容层
        if (!window.isBackgroundSet() && !window.isOpaque()) window.setBackground(Colors.BLACK);
        window.setBackground(Colors.TRANSPARENT);
    }

    /**
     * 设置窗口是否穿透
     *
     * @param window
     * @param enabled
     */
    public static void setWindowClickThrough(Window window, boolean enabled) {
        WindowClickThroughHelper.setEnabled(window, enabled);
    }
}
