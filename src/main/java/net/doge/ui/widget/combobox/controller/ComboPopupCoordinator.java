package net.doge.ui.widget.combobox.controller;

import net.doge.ui.widget.combobox.popup.CustomComboPopup;

import javax.swing.*;

// 以 Swing 当前菜单路径为准，不在静态集合中持有窗口或已移除的控件。
public final class ComboPopupCoordinator {
    // 非下拉菜单、其他窗口或已固定的菜单不允许被路过的鼠标替换。
    static int hoverDelay(JComboBox<?> next) {
        MenuElement[] path = MenuSelectionManager.defaultManager().getSelectedPath();
        if (path.length == 0) return 220;
        if (!(path[0] instanceof CustomComboPopup)) return -1;
        CustomComboPopup current = (CustomComboPopup) path[0];
        if (current.getInvoker() == null || current.getInvoker() == next || current.getController().isPinned()
                || SwingUtilities.getWindowAncestor(current.getInvoker()) != SwingUtilities.getWindowAncestor(next))
            return -1;
        return 110;
    }

    // 在打开新弹层前立即释放旧弹层，避免重叠、抢焦点和延迟关闭新菜单。
    public static void beforeOpen(CustomComboPopup next) {
        MenuSelectionManager manager = MenuSelectionManager.defaultManager();
        MenuElement[] path = manager.getSelectedPath();
        if (path.length > 0 && path[0] != next) manager.clearSelectedPath();
    }
}
