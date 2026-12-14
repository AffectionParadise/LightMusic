package net.doge.ui.catalog.detail;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.model.base.NetResource;
import net.doge.ui.catalog.PageControls;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.scrollpane.CustomScrollPane;

import javax.swing.*;
import java.awt.*;

// 由精确 ID 打开的临时详情只借用当前标签的内容区，不替换来源页的搜索结果。
public final class DirectResourceView extends CustomPanel {
    public final ResourcePage page = new ResourcePage();
    public final CustomButton back = CustomButton.icon("page.back", "toolbar.back", 32);
    public final CustomPanel pagination = new CustomPanel();
    private final PageControls controls = new PageControls();
    private final ResourceOrderControl order = new ResourceOrderControl();
    private NetResource sortedRoot;
    private final CustomLabel count = new CustomLabel();
    private int number = 1, pages;
    private Component previous;
    private int tab;
    private ListModel<NetMusicInfo> model;
    private int[] selection;
    private int scrollPosition;

    public DirectResourceView() {
        super(new BorderLayout());
        CustomPanel header = new CustomPanel(new BorderLayout());
        header.add(back, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);
        add(page, BorderLayout.CENTER);
    }

    public void install(Window owner, Runnable leave) {
        order.onChange(() -> page.goToPage(1));
        pagination.add(order);
        CustomButton refresh = CustomButton.icon("action.refresh", "toolbar.refresh", 30);
        refresh.addActionListener(event -> page.goToPage(number));
        controls.install(owner, pagination, count, refresh, () -> new PageControls.Page(number, pages, page::goToPage));
        back.addActionListener(event -> {
            if (!page.back()) leave.run();
        });
    }

    // 复用用户和电台详情的排序，自下级页面返回时恢复根页面的选项。
    public void prepare(NetResource item) {
        number = 1;
        pages = 0;
        sortedRoot = null;
        if (item instanceof NetUserInfo) {
            NetUserInfo user = (NetUserInfo) item;
            order.forUser(user);
            if (user.fromNetCloud() || user.fromME() || user.fromXM() || user.fromBI()) sortedRoot = user;
        } else if (item instanceof NetRadioInfo && ((NetRadioInfo) item).fromXM()) {
            order.forRadio();
            sortedRoot = item;
        }
        order.setVisible(sortedRoot != null);
    }

    public int orderIndex() {
        return sortedRoot == null ? 0 : order.getSelectedIndex();
    }

    public void updatePage(int number, int pages) {
        order.setVisible(sortedRoot != null && sortedRoot == page.resource());
        this.number = number;
        this.pages = pages;
        count.setFormattedText("page.summary", number, pages > 0 ? pages : "…");
    }

    public boolean editing() {
        return controls.editing();
    }

    public boolean attached() {
        return previous != null;
    }

    // 保存共享歌曲列表的选区和滚动位置，其他列表保留各自的组件实例。
    public void attach(JTabbedPane tabs, CustomList<NetMusicInfo> songs, CustomScrollPane scroll) {
        tab = tabs.getSelectedIndex();
        previous = tabs.getComponentAt(tab);
        scroll.stopWheelScrolling();
        model = songs.getModel();
        selection = songs.getSelectedIndices();
        scrollPosition = scroll.getVBarValue();
        tabs.setComponentAt(tab, this);
    }

    // 先归还列表再挂回原组件，让原详情页能按自己的历史状态重新激活。
    public void detach(JTabbedPane tabs, CustomList<NetMusicInfo> songs, CustomScrollPane scroll) {
        if (previous == null) return;
        page.finish();
        Component original = previous;
        previous = null;
        sortedRoot = null;
        ListModel<NetMusicInfo> restored = model;
        model = null;
        songs.setModel(restored);
        songs.setSelectedIndices(selection);
        selection = null;
        int y = scrollPosition;
        if (tabs.getComponentAt(tab) == this) tabs.setComponentAt(tab, original);
        SwingUtilities.invokeLater(() -> {
            if (!attached() && songs.getModel() == restored && scroll.isShowing()) scroll.setVBarValue(y);
        });
    }
}
