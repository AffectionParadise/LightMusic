package net.doge.ui.catalog.detail;

import net.doge.app.GlobalExecutors;
import net.doge.catalog.detail.ResourceDetails;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.catalog.renderer.ItemRecommendListRenderer;
import net.doge.ui.core.animation.CoverMotion;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.button.NavigationButton;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.scrollpane.CustomScrollPane;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// 用离线详情响应验证共享列表归属、子页返回、筛选与乱序翻页。
public final class ResourceBrowserChecks {
    private final CountDownLatch started = new CountDownLatch(1), release = new CountDownLatch(1);
    private final CountDownLatch third = new CountDownLatch(1), child = new CountDownLatch(1);
    private ResourcePage page;
    private ResourceBrowser browser;
    private CustomList<NetMusicInfo> list;
    private JPanel parent;
    private CustomScrollPane owner;
    private final JPanel columns = new JPanel();

    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        ResourceBrowserChecks test = new ResourceBrowserChecks();
        try {
            SwingUtilities.invokeAndWait(ResourceBrowserChecks::toolbar);
            SwingUtilities.invokeAndWait(ResourceBrowserChecks::coverReturn);
            SwingUtilities.invokeAndWait(test::start);
            check(test.started.await(5, TimeUnit.SECONDS), "first page");
            SwingUtilities.invokeAndWait(() -> test.page.goToPage(3));
            check(test.third.await(5, TimeUnit.SECONDS), "third page");
            test.release.countDown();
            SwingUtilities.invokeAndWait(test::scroll);
            SwingUtilities.invokeAndWait(test::openChild);
            check(test.child.await(5, TimeUnit.SECONDS), "nested page");
            SwingUtilities.invokeAndWait(test::back);
            SwingUtilities.invokeAndWait(test::close);
            history();
        } finally {
            test.release.countDown();
            SwingUtilities.invokeAndWait(() -> {
                if (test.page != null) test.page.finish();
                if (test.parent != null) test.parent.removeNotify();
            });
            GlobalExecutors.shutdown();
        }
    }

    // 在宽、窄两种布局下保留查找框、计数和操作按钮。
    // 验证详情移除后动画仍挂在窗口浮层，且取消时恢复原卡片。
    private static void coverReturn() {
        JPanel host = new JPanel(null);
        JRootPane root = new JRootPane();
        host.setSize(960, 650);
        host.add(root);
        root.setSize(host.getSize());
        host.addNotify();
        JLayeredPane layer = root.getLayeredPane();
        try {
            root.doLayout();
            NetPlaylistInfo playlist = new NetPlaylistInfo();
            playlist.setName("Cover");
            playlist.setId("return");
            playlist.setCoverImgThumb(new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB));
            DefaultListModel<NetPlaylistInfo> model = new DefaultListModel<>();
            model.addElement(playlist);
            CustomList<NetPlaylistInfo> cards = new CustomList<>(model);
            cards.setHorizontalCardLayout();
            cards.setCellRenderer(new ItemRecommendListRenderer());
            cards.setSelectedIndex(0);
            ResourcePage detail = new ResourcePage();
            detail.install(new CustomButton(), new JPopupMenu(), value -> {
            });
            root.getContentPane().add(detail);
            detail.display(playlist, null, () -> {
            }, false);
            detail.add(detail.summary(), BorderLayout.NORTH);
            layoutTree(root.getContentPane());
            detail.returnCover(cards);
            root.getContentPane().remove(detail);
            root.getContentPane().add(cards);
            layoutTree(root.getContentPane());
            check(CoverMotion.hidden(cards, playlist), "duplicate artwork during return");
            check(!CoverMotion.hidden(cards, new NetPlaylistInfo()), "unrelated artwork hidden");
            Rectangle destination = ResourcePage.coverOrigin(cards, playlist);
            check(destination != null && !destination.isEmpty(), "missing source cell");
            check(layer.getComponentsInLayer(JLayeredPane.DRAG_LAYER).length == 1, "missing return overlay");
            check(CoverMotion.cancel(layer) != null && !CoverMotion.hidden(cards, playlist), "stale overlay");
        } finally {
            CoverMotion.cancel(layer);
            host.removeNotify();
        }
    }

    private static void layoutTree(Container parent) {
        parent.doLayout();
        for (Component c : parent.getComponents())
            if (c instanceof Container && c.isVisible()) layoutTree((Container) c);
    }

    private static void toolbar() {
        int[] actions = {0};
        DetailActions bar = new DetailActions(() -> actions[0]++, () -> actions[0] += 10);
        JPanel host = new JPanel(new java.awt.BorderLayout());
        host.add(bar, java.awt.BorderLayout.NORTH);
        bar.tabs.setVisible(false);
        bar.showActions(true, true);
        bar.update("detail.page", 50);
        for (int width : new int[]{900, 300, 420, 960}) {
            host.setSize(width, 230);
            host.doLayout();
            bar.doLayout();
            for (Component c : bar.getComponents()) {
                if (!c.isVisible()) continue;
                check(c.getWidth() > 0 && c.getX() + c.getWidth() <= bar.getWidth()
                        && c.getY() + c.getHeight() <= bar.getHeight(), "toolbar clipping");
                if (c != bar.search) check(!c.getBounds().intersects(bar.search.getBounds()), "overlap");
            }
        }
        AbstractButton play = (AbstractButton) bar.getComponent(0), append = (AbstractButton) bar.getComponent(1);
        play.doClick(0);
        append.doClick(0);
        check(actions[0] == 11 && play.getText().contains("50"), "toolbar actions");
        JPanel pagination = new JPanel();
        java.awt.LayoutManager previous = pagination.getLayout();
        for (int i = 0; i < 6; i++) {
            JButton button = new JButton();
            button.setPreferredSize(new Dimension(44, 30));
            pagination.add(button);
        }
        bar.install(pagination);
        for (ResourceHistory.Section section : ResourceHistory.Section.values())
            bar.tabs.add(NavigationButton.create(section.title, section.icon, true));
        bar.tabs.setVisible(true);
        bar.showActions(true, false);
        for (int width : new int[]{1800, 1130, 850, 730, 596, 420, 310, 1800}) {
            host.setSize(width, 460);
            host.doLayout();
            bar.doLayout();
            bar.tabs.doLayout();
            pagination.doLayout();
            check(!bar.search.isVisible(), "search must be collapsed");
            for (Component a : bar.getComponents()) {
                if (!a.isVisible()) continue;
                check(bar.contains(a.getX(), a.getY()) && a.getX() + a.getWidth() <= bar.getWidth()
                        && a.getY() + a.getHeight() <= bar.getHeight(), "detail row overflow");
                for (Component b : bar.getComponents())
                    if (a != b && b.isVisible()) check(!a.getBounds().intersects(b.getBounds()),
                            "detail row overlap at " + width + ": " + a.getBounds() + " / " + b.getBounds());
            }
            if (width == 1800) check(play.getY() < bar.tabs.getHeight() && pagination.getY() < bar.tabs.getHeight(),
                    "wide layout must share one row");
        }
        bar.release();
        check(pagination.getLayout() == previous && pagination.getParent() == null, "restore page controls");
        bar.update("detail.filtered", 0);
        check(!play.isEnabled() && !append.isEnabled(), "empty filter");
    }

    private void start() {
        ResourceDetails service = (ResourceDetails) Proxy.newProxyInstance(ResourceDetails.class.getClassLoader(),
                new Class<?>[]{ResourceDetails.class}, (proxy, method, args) -> {
                    if (!method.getName().equals("getMusicInfoInResource")) return null;
                    if (!(args[0] instanceof NetPlaylistInfo))
                        return new CommonResult<>(Collections.singletonList(song("artist")), 1);
                    int number = (int) args[2];
                    if (number == 1) {
                        started.countDown();
                        for (; ; )
                            try {
                                release.await();
                                break;
                            } catch (InterruptedException ignored) {
                            }
                    }
                    return new CommonResult<>(Arrays.asList(song(number + "-A"), song(number + "-B")), 6);
                });
        ResourceBrowser.Actions actions = (ResourceBrowser.Actions) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ResourceBrowser.Actions.class}, (proxy, method, args) -> false);
        page = new ResourcePage();
        parent = new JPanel(null) {
            @Override
            public boolean isShowing() {
                return true;
            }
        };
        parent.setSize(900, 600);
        parent.add(page);
        page.setBounds(0, 0, 900, 600);
        page.install(new CustomButton(), new JPopupMenu(), image -> {
        });
        parent.addNotify();
        list = new CustomList<>();
        list.setFixedCellHeight(90);
        list.setFixedCellWidth(700);
        owner = new CustomScrollPane(list);
        columns.setPreferredSize(new Dimension(1, 30));
        owner.setColumnHeaderView(columns);
        browser = new ResourceBrowser(page, service, list, owner,
                () -> 0, new JPanel(), (n, total) -> {
            if (n == 3) third.countDown();
            if (total == 1) child.countDown();
        }, 2, actions, () -> {
        });
        NetPlaylistInfo playlist = new NetPlaylistInfo();
        playlist.setId("list");
        playlist.setName("List");
        page.start(browser, playlist, () -> {
        });
        page.doLayout();
    }

    private void arrange() {
        page.setSize(900, 135);
        for (int i = 0; i < 3; i++) {
            page.doLayout();
            browser.viewport().getParent().doLayout();
            browser.viewport().doLayout();
            ((JComponent) browser.viewport().getView()).doLayout();
        }
    }

    // 资料和列头必须与歌曲一起滚动，进入下一层后仍能按曲目及像素偏移返回。
    private void scroll() {
        arrange();
        JViewport viewport = browser.viewport();
        check(viewport.getView() == list.getParent() && columns.getParent() == list.getParent(), "shared viewport");
        check(page.summary().getParent() == list.getParent() && page.summary().getWidth() == viewport.getWidth(), "full width");
        check(list.getY() == columns.getY() + columns.getHeight() && columns.getY() >= page.summary().getHeight(), "layout");
        check(viewport.getViewPosition().y == 0, "new page should show summary");
        viewport.setViewPosition(new java.awt.Point(0, list.getY() + 13));
        check(list.getVisibleRect().y == 13 && page.summary().getVisibleRect().isEmpty(), "single scroll");
    }

    private void openChild() {
        check("3-A".equals(list.getModel().getElementAt(0).getName()), "stale results");
        list.setSelectedIndex(1);
        browser.deactivate();
        check(owner.getViewportView() == list && owner.getColumnHeader().getView() == columns, "return list and header");
        list.setModel(new DefaultListModel<>());
        page.activate();
        arrange();
        browser.viewport().setViewPosition(new java.awt.Point(0, list.getY() + 13));
        check(list.getSelectedIndex() == 1, "shared list");
        check(page.related(list.getSelectedValue(), true), "artist link");
    }

    private void back() {
        check("artist".equals(list.getModel().getElementAt(0).getName()), "artist results");
        check(page.back() && list.getSelectedIndex() == 1 && "3-B".equals(list.getSelectedValue().getName()), "back");
        arrange();
    }

    private void close() {
        check(browser.viewport().getViewPosition().y == list.getY() + 13, "restore anchor");
        check(!page.back() && !page.isOpen(), "return to owner");
        check(owner.getViewportView() == list && owner.getColumnHeader().getView() == columns, "restore on close");
    }

    private static void history() {
        ResourceHistory.State state = new ResourceHistory.State();
        state.data = Arrays.asList(song("A"), song("B"), song("A"));
        state.first = 1;
        state.selection = new int[]{1, 2};
        state.number = 2;
        state.filter("a");
        check(new TrackPageModel(state, 3).number(1) == 6, "filtered original rank");
        state.selection = new int[]{1};
        state.replace(Arrays.asList(song("A"), song("A"), song("B")), true);
        check(Arrays.equals(state.selection, new int[]{1}), "duplicate");
        state.filter("");
        check(state.first == 2 && Arrays.equals(state.selection, new int[]{1, 2}), "unfiltered anchor");
        NetMusicInfo other = song("B");
        other.setSource(other.getSource() + 1);
        state.replace(Collections.singletonList(other), true);
        check(state.selection.length == 0, "platform mismatch");
    }

    private static NetMusicInfo song(String name) {
        NetMusicInfo song = new NetMusicInfo();
        song.setId(name);
        song.setName(name);
        song.setArtistId("22");
        song.setArtist("Singer");
        return song;
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
