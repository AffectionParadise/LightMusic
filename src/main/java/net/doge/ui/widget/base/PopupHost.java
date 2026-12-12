package net.doge.ui.widget.base;

import javax.swing.JPopupMenu;

// 弹层只通知宿主自身的可见性，旧弹层关闭时不能清除新弹层。
public interface PopupHost {
    void popupVisibilityChanged(JPopupMenu popup, boolean visible);
}
