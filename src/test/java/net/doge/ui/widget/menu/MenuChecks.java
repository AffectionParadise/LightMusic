package net.doge.ui.widget.menu;

import com.alibaba.fastjson2.JSONObject;
import net.doge.config.keys.LyricKeys;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.lyrics.LyricListStyle;
import net.doge.ui.lyrics.LyricStylePicker;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.menu.ui.CustomPopupMenuUI;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.popup.PopupMotion;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.toolbar.ResponsiveToolBar;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.concurrent.atomic.AtomicInteger;

// 使用 --window 时再测试真实的轻量、重量菜单和快速重开，不控制系统鼠标。
public final class MenuChecks {
    private static JFrame frame;
    private static JButton trigger;
    private static CustomPopupMenu menu;
    private static CustomSubMenu group, subtitles;
    private static CustomMenuItem row;
    private static LyricStylePicker styles;
    private static CustomTextField filter;
    private static CustomScrollPane results;
    private static Container grid;
    private static LyricListStyle picked;

    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(MenuChecks::policy);
        if (args.length == 0 || !"--window".equals(args[0])) return;
        try {
            SwingUtilities.invokeAndWait(() -> {
                frame = new JFrame();
                trigger = new JButton("Menu");
                JPanel panel = new JPanel();
                panel.add(trigger);
                frame.add(panel);
                frame.setBounds(60, 80, 600, 420);
                frame.setVisible(true);
            });
            Thread.sleep(350);
            for (boolean lightweight : new boolean[]{false, true}) {
                SwingUtilities.invokeAndWait(() -> show(lightweight));
                Thread.sleep(250);
                SwingUtilities.invokeAndWait(MenuChecks::hover);
                Thread.sleep(280);
                SwingUtilities.invokeAndWait(() -> exit(group));
                Thread.sleep(65);
                SwingUtilities.invokeAndWait(MenuChecks::enterChild);
                Thread.sleep(320);
                SwingUtilities.invokeAndWait(() -> exit(group.getItem(0)));
                Thread.sleep(355);
                SwingUtilities.invokeAndWait(() -> {
                    require(menu.isShowing() && !group.isPopupMenuVisible(), "only child should close on exit");
                    MenuSelectionManager.defaultManager().setSelectedPath(new MenuElement[]{menu, group, group.getPopupMenu()});
                });
                SwingUtilities.invokeAndWait(MenuChecks::reopen);
                Thread.sleep(250);
                SwingUtilities.invokeAndWait(() -> {
                    require(menu.isShowing() && !group.isPopupMenuVisible(), "old popup closed new one");
                    menu.setVisible(false);
                });
                Thread.sleep(180);
                SwingUtilities.invokeAndWait(() -> require(!menu.isShowing() && menu.getParent() == null, "detached"));
            }
            SwingUtilities.invokeAndWait(MenuChecks::styles);
            Thread.sleep(500);
            SwingUtilities.invokeAndWait(MenuChecks::scrollStyles);
            Thread.sleep(380);
            SwingUtilities.invokeAndWait(MenuChecks::filterStyles);
            Thread.sleep(200);
            SwingUtilities.invokeAndWait(MenuChecks::verifyStyles);
            Thread.sleep(180);
            SwingUtilities.invokeAndWait(MenuChecks::noStyles);
            Thread.sleep(180);
            SwingUtilities.invokeAndWait(MenuChecks::clickResult);
            Thread.sleep(220);
            SwingUtilities.invokeAndWait(MenuChecks::openStyles);
            Thread.sleep(480);
            SwingUtilities.invokeAndWait(MenuChecks::navigateStyles);
            Thread.sleep(200);
            SwingUtilities.invokeAndWait(() -> {
                require(menu.isShowing() && !styles.isPopupMenuVisible(), "escape closes only the picker");
                mouse(styles, MouseEvent.MOUSE_ENTERED);
            });
            Thread.sleep(480);
            SwingUtilities.invokeAndWait(MenuChecks::keyboardSelection);
            SwingUtilities.invokeAndWait(MenuChecks::longMenu);
            SwingUtilities.invokeAndWait(MenuChecks::listTarget);
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                MenuSelectionManager.defaultManager().clearSelectedPath();
                if (frame != null) frame.dispose();
            });
        }
    }

    private static void policy() {
        Point start = new Point(0, 10);
        require(MenuCoordinator.approaching(start, new Point(28, 29), new Rectangle(80, 0, 100, 100), 8), "right");
        require(MenuCoordinator.approaching(start, new Point(-28, 29), new Rectangle(-180, 0, 100, 100), 8), "left");
        require(!MenuCoordinator.approaching(start, new Point(-12, 29), new Rectangle(80, 0, 100, 100), 8), "away");
        require(!MenuCoordinator.approaching(start, new Point(2, 56), new Rectangle(80, 0, 100, 100), 8), "down");
        boolean saved = ThemeManager.reduceMotion;
        try {
            ThemeManager.reduceMotion = true;
            AtomicInteger completed = new AtomicInteger();
            PopupMotion motion = new PopupMotion(() -> {
            }, open -> completed.incrementAndGet());
            motion.run(true);
            require(motion.progress() == 1 && motion.offset() == 0, "reduced open");
            motion.run(false);
            require(motion.progress() == 0 && completed.get() == 2, "reduced close");
        } finally {
            ThemeManager.reduceMotion = saved;
        }
        ResponsiveToolBar bar = new ResponsiveToolBar(null);
        CustomButton a = new CustomButton("First"), b = new CustomButton("Second");
        bar.add(a);
        bar.add(b);
        bar.setSize(112, 54);
        bar.doLayout();
        require(b.getWidth() == 0 && b.isVisible(), "overflow must preserve command state");
        bar.setSize(800, 54);
        bar.doLayout();
        require(a.getWidth() > 0 && b.getX() > a.getX() && b.getWidth() > 0, "restore");
    }

    private static void show(boolean lightweight) {
        ThemeManager.reduceMotion = false;
        menu = new CustomPopupMenu(null);
        menu.setLightWeightPopupEnabled(lightweight);
        row = new CustomMenuItem("First");
        group = new CustomSubMenu("Quality", "video.quality");
        group.add(new CustomMenuItem("Inside"));
        subtitles = new CustomSubMenu("Subtitles", "video.subtitles") {
            @Override
            public Point getMousePosition() {
                return new Point(getWidth() / 2, 2);
            }

            @Override
            public void doClick(int delay) {
                throw new AssertionError("No menu bar in a popup");
            }
        };
        subtitles.add(new CustomMenuItem("Open subtitles"));
        menu.add(row);
        menu.add(group);
        menu.add(subtitles);
        menu.add(new CustomMenuItem("Last"));
        menu.show(trigger, 0, 0);
    }

    private static void hover() {
        require(row.isShowing() && row.getWidth() > 0 && CustomPopupMenuUI.animated(row), "visible menu: " + menu.isVisible() + " " + row.isShowing() + " " + row.getBounds() + " " + menu.getParent());
        for (JMenuItem item : new JMenuItem[]{row, group})
            item.dispatchEvent(new MouseEvent(item, MouseEvent.MOUSE_ENTERED, System.currentTimeMillis(), 0, 10, 10, 0, false));
    }

    // 模拟鼠标越过两层菜单间的空隙，不依赖系统鼠标位置。
    private static void exit(JMenuItem item) {
        require(group.isPopupMenuVisible() && item.isShowing(), "submenu should remain open");
        item.dispatchEvent(new MouseEvent(item, MouseEvent.MOUSE_EXITED, System.currentTimeMillis(), 0,
                -500, -500, -500, -500, 0, false, MouseEvent.NOBUTTON));
    }

    private static void enterChild() {
        require(group.isPopupMenuVisible(), "premature close in gap");
        JMenuItem child = group.getItem(0);
        child.dispatchEvent(new MouseEvent(child, MouseEvent.MOUSE_ENTERED, System.currentTimeMillis(), 0, 10, 10, 0, false));
        require(child.isArmed(), "child receives hover");
    }

    // 从画质斜移到字幕，再向行中央移动，立即结束悬停等待。整个过程不依赖系统鼠标。
    private static void switchSubmenu() {
        long now = System.currentTimeMillis();
        int center = group.getWidth() / 2;
        menu.coordinator().eventDispatched(new MouseEvent(group, MouseEvent.MOUSE_MOVED, now, 0,
                center, group.getHeight() / 2, 0, false));
        JPopupMenu popup = group.getPopupMenu();
        int edge = popup.getLocationOnScreen().x - subtitles.getLocationOnScreen().x;
        int x = edge > 0 ? edge - 2 : edge + popup.getWidth() + 2;
        subtitles.dispatchEvent(new MouseEvent(subtitles, MouseEvent.MOUSE_ENTERED, now, 0, x, 2, 0, false));
        require(group.isPopupMenuVisible(), "diagonal movement should defer switching");
        menu.coordinator().eventDispatched(new MouseEvent(subtitles, MouseEvent.MOUSE_MOVED, now, 0, center, 2, 0, false));
        MenuElement[] path = MenuSelectionManager.defaultManager().getSelectedPath();
        require(!group.isPopupMenuVisible() && subtitles.isPopupMenuVisible() && path.length == 3
                && path[0] == menu && path[1] == subtitles && path[2] == subtitles.getPopupMenu(), "sibling submenu");
    }

    private static void reopen() {
        require(group.isPopupMenuVisible() && group.getItem(0).isShowing(), "submenu opened");
        require(CustomPopupMenuUI.animated(group.getItem(0)), "submenu motion");
        switchSubmenu();
        MenuSelectionManager.defaultManager().clearSelectedPath();
        require(!menu.isVisible() && !subtitles.isPopupMenuVisible(), "immediate input release");
        menu.show(trigger, 0, 0);
    }

    // 父菜单仅含菜单项，模拟播放栏中非聚焦父窗口与可聚焦子窗口的组合。
    private static void styles() {
        menu = new CustomPopupMenu(null);
        menu.add(new CustomCheckBoxMenuItem("Lyrics"));
        styles = new LyricStylePicker(style -> {
            picked = style;
            styles.select(style);
        });
        styles.select(LyricListStyle.SONNET);
        styles.select(LyricListStyle.TEMPERA);
        menu.add(styles);
        JPopupMenu child = styles.getPopupMenu();
        results = (CustomScrollPane) child.getComponent(1);
        grid = (Container) results.getViewportView();
        for (Component c : ((Container) child.getComponent(0)).getComponents())
            if (c instanceof CustomTextField) filter = (CustomTextField) c;
        openStyles();
    }

    private static void openStyles() {
        menu.show(trigger, 0, 0);
        mouse(styles, MouseEvent.MOUSE_ENTERED);
    }

    private static void mouse(Component item, int id) {
        item.dispatchEvent(new MouseEvent(item, id, System.currentTimeMillis(),
                id == MouseEvent.MOUSE_PRESSED ? MouseEvent.BUTTON1_DOWN_MASK : 0, 5, 12, 1, false,
                id == MouseEvent.MOUSE_ENTERED ? MouseEvent.NOBUTTON : MouseEvent.BUTTON1));
    }

    private static void type(String text) {
        require(filter.hasFocus() && menu.isShowing(), "focus transfer to search");
        for (char c : text.toCharArray())
            filter.dispatchEvent(new KeyEvent(filter, KeyEvent.KEY_TYPED, System.currentTimeMillis(), 0, KeyEvent.VK_UNDEFINED, c));
    }

    // 滚动发生在真实视口，右侧滑块不遮挡网格或搜索框。
    private static void scrollStyles() {
        JPopupMenu child = styles.getPopupMenu();
        require(child.isShowing() && child.getWidth() > 0, "style submenu");
        int visible = 0;
        for (Component c : grid.getComponents())
            if (c instanceof CustomRadioButtonMenuItem) visible++;
        require(visible == LyricListStyle.values().length, "duplicate or missing style");
        require(child.getHeight() == child.getParent().getHeight(), "unexpected outer scrollbar");
        require(results.getVBar().isShowing() && results.getVBar().getWidth() > 0
                && !results.getVBar().getBounds().intersects(results.getViewport().getBounds()), "scrollbar bounds");
        mouse(filter, MouseEvent.MOUSE_PRESSED);
        mouse(filter, MouseEvent.MOUSE_RELEASED);
        results.dispatchEvent(new MouseWheelEvent(results, MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(),
                0, 32, 60, 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, 1));
    }

    private static void filterStyles() {
        JPopupMenu child = styles.getPopupMenu();
        require(results.getVBarValue() > 0 && child.getY() == 0 && filter.isShowing(), "pinned search");
        results.scrollToTop();
        JScrollBar bar = results.getVBar();
        mouse(bar, MouseEvent.MOUSE_PRESSED);
        bar.dispatchEvent(new MouseEvent(bar, MouseEvent.MOUSE_DRAGGED, System.currentTimeMillis(),
                MouseEvent.BUTTON1_DOWN_MASK, 5, bar.getHeight() - 1, 0, false));
        mouse(bar, MouseEvent.MOUSE_RELEASED);
        require(results.getVBarValue() > 0 && filter.hasFocus(), "draggable scrollbar preserves focus");
        type("sonnet");
        for (Component c : ((Container) child.getComponent(0)).getComponents()) {
            if (c instanceof CustomButton) ((CustomButton) c).doClick(0);
        }
    }

    private static void verifyStyles() {
        JSONObject state = new JSONObject();
        styles.save(state);
        require("tempera".equals(state.getString(LyricKeys.STYLE_FAVORITES)), "favorite");
        require("tempera,sonnet".equals(state.getString(LyricKeys.RECENT_STYLES)), "recents");
        require(styles.getPopupMenu().isShowing() && grid.getComponentCount() == 2, "filter");
        require(!results.getVBar().isVisible() && results.getVBarValue() == 0, "filtered scroll position");
        type("_not_a_lyric_style");
    }

    private static void noStyles() {
        require(grid.getComponentCount() == 1 && !(grid.getComponent(0) instanceof JMenuItem), "empty state");
        filter.postActionEvent();
        require(picked == null && filter.isShowing(), "no stale action after filtering");
        filter.selectAll();
        type(LyricListStyle.getNames()[LyricListStyle.SONNET.ordinal()]);
    }

    private static void clickResult() {
        JMenuItem item = (JMenuItem) grid.getComponent(1);
        require(item.getWidth() > 0 && item.getHeight() > 0, "result bounds");
        mouse(item, MouseEvent.MOUSE_ENTERED);
        require(item.isArmed() && styles.isPopupMenuVisible(), "nested menu path");
        mouse(item, MouseEvent.MOUSE_PRESSED);
        mouse(item, MouseEvent.MOUSE_RELEASED);
        require(picked == LyricListStyle.SONNET && !menu.isShowing(), "click result");
    }

    private static void pressKey(int code) {
        filter.dispatchEvent(new KeyEvent(filter, KeyEvent.KEY_PRESSED, System.currentTimeMillis(),
                0, code, code == KeyEvent.VK_ENTER ? '\n' : KeyEvent.CHAR_UNDEFINED));
    }

    private static void navigateStyles() {
        require(filter.getText().isEmpty() && results.getVBar().isShowing(), "reset filter");
        pressKey(KeyEvent.VK_DOWN);
        pressKey(KeyEvent.VK_PAGE_DOWN);
        require(results.getVBarValue() > 0 && filter.hasFocus(), "keyboard scroll");
        pressKey(KeyEvent.VK_ESCAPE);
    }

    private static void keyboardSelection() {
        require(filter.getText().isEmpty() && results.getVBar().isShowing(), "reopened menu");
        type("tempera");
        pressKey(KeyEvent.VK_ENTER);
        require(picked == LyricListStyle.TEMPERA && !menu.isVisible(), "immediate enter");
    }

    // 长菜单实际限高，End 跳过禁用项且滚到最后一个可用操作。
    private static void longMenu() {
        menu = new CustomPopupMenu(null);
        for (int i = 0; i < 80; i++) menu.add(new CustomMenuItem("Item " + i));
        menu.add(new SegmentedControl("Up", "Down"));
        menu.getComponent(79).setEnabled(false);
        menu.show(trigger, 0, 0);
        require(menu.getHeight() > menu.getParent().getHeight(), "viewport");
        Point anchor = net.doge.ui.core.PopupPlacement.forButton(trigger, menu.getParent().getSize());
        require(menu.getParent().getLocationOnScreen().equals(anchor), "viewport placement");
        MouseWheelEvent wheel = new MouseWheelEvent(menu, MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(),
                0, 45, 70, 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, 1);
        menu.dispatchEvent(wheel);
        require(wheel.isConsumed() && menu.getY() < 0, "wheel");
        Component hovered = menu.getComponentAt(45, 70 - menu.getY());
        require(hovered instanceof JMenuItem && ((JMenuItem) hovered).isArmed(), "wheel changed hover");
        KeyEvent end = new KeyEvent(trigger, KeyEvent.KEY_PRESSED, 1L, 0, KeyEvent.VK_END, KeyEvent.CHAR_UNDEFINED);
        require(menu.coordinator().dispatchKeyEvent(end), "end");
        require(((JMenuItem) menu.getComponent(78)).isArmed() && menu.getY() < 0, "scroll into view");
        menu.setVisible(false);
    }

    // 异步封面更新不打断操作，同一索引切换到其他资源必须关闭并解绑。
    private static void listTarget() {
        DefaultListModel<String> model = new DefaultListModel<>();
        model.addElement("one");
        model.addElement("two");
        JList<String> list = new JList<>(model);
        list.setSelectedIndex(0);
        frame.getContentPane().add(list);
        frame.validate();
        int listeners = model.getListDataListeners().length;
        menu = new CustomPopupMenu(null);
        menu.add(new CustomMenuItem("Play"));
        menu.show(list, 10, 10);
        model.set(0, model.get(0));
        require(menu.isVisible(), "same resource");
        model.set(0, "other");
        require(!menu.isVisible() && model.getListDataListeners().length == listeners, "changed resource");
        menu.show(list, 10, 10);
        list.setSelectedIndex(1);
        require(!menu.isVisible(), "selection changed");
        menu.show(list, 10, 10);
        list.setModel(new DefaultListModel<>());
        require(!menu.isVisible(), "page changed");
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
