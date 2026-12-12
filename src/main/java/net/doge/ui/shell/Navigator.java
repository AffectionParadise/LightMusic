package net.doge.ui.shell;

import javax.swing.*;
import java.awt.*;

// 持久化编号始终指向同一个页面，不受主导航和二级导航的视觉顺序影响。
public final class Navigator {
    // 主导航的显示顺序与配置中保存的页面编号独立
    private static final int[] MAIN_TAB_ROUTES = {TabIndex.PERSONAL, TabIndex.RECOMMEND, TabIndex.NET_RANK,
            TabIndex.NET_MUSIC, TabIndex.DOWNLOAD_MANAGEMENT, TabIndex.PLAY_QUEUE};
    private final JTabbedPane main, hall;
    private final Component catalog;
    private boolean openingDetail;
    private int lastCategory = -1;
    private boolean visible;

    public Navigator(JTabbedPane main, JTabbedPane hall, Component catalog) {
        this.main = main;
        this.hall = hall;
        this.catalog = catalog;
    }

    public int routeAt(int index) {
        return MAIN_TAB_ROUTES[index];
    }

    public int category() {
        return TabIndex.NET_MUSIC + Math.max(0, hall.getSelectedIndex());
    }

    public int current() {
        int index = main.getSelectedIndex();
        if (index < 0) return -1;
        int route = routeAt(index);
        return route == TabIndex.NET_MUSIC ? category() : route;
    }

    public void select(int route) {
        if (route >= TabIndex.NET_MUSIC && route <= TabIndex.NET_USER) {
            hall.setSelectedIndex(route - TabIndex.NET_MUSIC);
            main.setSelectedComponent(catalog);
            return;
        }
        for (int i = 0; i < MAIN_TAB_ROUTES.length; i++)
            if (routeAt(i) == route) {
                main.setSelectedIndex(i);
                return;
            }
    }

    public void detail(int route) {
        openingDetail = true;
        try {
            select(route);
        } finally {
            openingDetail = false;
        }
    }

    public enum Change {NONE, RESTORE, SEARCH}

    // 只有音乐馆已在前台时主动换分类才触发搜索。
    public Change update(boolean categoryEvent) {
        boolean showing = main.getSelectedComponent() == catalog;
        int next = category();
        boolean changed = lastCategory != next;
        if (!changed && visible == showing) return Change.NONE;
        boolean search = categoryEvent && changed && visible && showing && !openingDetail;
        lastCategory = next;
        visible = showing;
        return search ? Change.SEARCH : Change.RESTORE;
    }
}
