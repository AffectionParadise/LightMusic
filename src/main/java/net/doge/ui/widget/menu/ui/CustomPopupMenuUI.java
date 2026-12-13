package net.doge.ui.widget.menu.ui;

import net.doge.ui.core.SwingUtil;
import net.doge.ui.widget.combobox.popup.CustomComboPopup;

import javax.swing.*;
import javax.swing.plaf.basic.BasicPopupMenuUI;
import java.awt.*;
import java.lang.ref.WeakReference;

public class CustomPopupMenuUI extends BasicPopupMenuUI {
    private WeakReference<MenuSurface> previous = new WeakReference<>(null);
    private Dimension plannedSize;

    // 定位时就预留滚动区域，防止长菜单被屏幕边缘截断。
    public static Dimension sizeAt(JPopupMenu menu, Point point) {
        CustomPopupMenuUI ui = menu.getUI() instanceof CustomPopupMenuUI ? (CustomPopupMenuUI) menu.getUI() : null;
        if (ui != null) ui.plannedSize = null;
        Dimension size = MenuSurface.limitedSize(menu, menu.getPreferredSize(), point);
        if (ui != null) ui.plannedSize = size;
        return size;
    }

    // Swing 在创建原生弹层之前会再次按首选大小修正坐标，此时应使用视口高度。
    @Override
    public Dimension getPreferredSize(JComponent c) {
        return plannedSize == null ? super.getPreferredSize(c) : new Dimension(plannedSize);
    }

    public static boolean animated(JMenuItem item) {
        return item.getParent() instanceof JPopupMenu && item.getParent().getParent() instanceof MenuSurface;
    }

    public static void paintSelection(Graphics2D g, JComponent menu) {
        if (menu.getParent() instanceof MenuSurface) ((MenuSurface) menu.getParent()).paintSelection(g);
    }

    public static boolean scrollable(JComponent menu) {
        return menu.getParent() instanceof MenuSurface && menu.getHeight() > menu.getParent().getHeight();
    }

    @Override
    public Popup getPopup(JPopupMenu menu, int x, int y) {
        Popup popup;
        try {
            popup = super.getPopup(menu, x, y);
        } finally {
            plannedSize = null;
        }
        // PopupFactory 已挂载菜单，此时弹出窗口还未显示
        SwingUtil.makePopupWindowTransparent(menu);
        if (menu instanceof CustomComboPopup || menu.getParent() == null) return popup;
        MenuSurface surface = new MenuSurface(menu, popup, x, y);
        return new Popup() {
            @Override
            public void show() {
                MenuSurface last = previous.get();
                surface.open(last != null && last.closing() ? last : null);
            }

            @Override
            public void hide() {
                previous = new WeakReference<>(surface);
                surface.close();
            }
        };
    }
}
