package net.doge.ui.widget.combobox.controller;

import net.doge.ui.UIPreProcessor;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.combobox.ComboPopupTrigger;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.popup.CustomComboPopup;
import net.doge.ui.widget.combobox.ui.StringComboBoxUI;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.concurrent.atomic.AtomicInteger;

// 普通自检不打开窗口。传入 --window 时额外检查真实 Swing 弹层，不操作系统鼠标。
public final class ComboPopupChecks {
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(ComboPopupChecks::policy);
        if (args.length > 0 && "--window".equals(args[0])) {
            SwingUtilities.invokeAndWait(ComboPopupChecks::window);
            focusHandoff();
        }
    }

    // 构造带禁用项和滚动条的下拉框，覆盖动态更新和首次展开。
    private static CustomComboBox<String> combo() {
        CustomComboBox<String> box = new CustomComboBox<>();
        box.setUI(new StringComboBoxUI(box, null, new int[]{0, 2, 3}));
        box.addItem("A");
        box.addItem("B");
        box.addItem("C");
        box.addItem("D");
        box.setMaximumRowCount(3);
        return box;
    }

    // 验证触发规则、未建立 invoker 的相邻菜单、不可用项和偏移菜单的方向判断。
    private static void policy() {
        CustomComboBox<String> first = combo(), next = combo();
        require(next.getPopupTrigger() == ComboPopupTrigger.HOVER_AND_CLICK, "trigger");
        require(!next.isItemEnabled(1) && !next.isItemEnabled(-1) && next.isItemEnabled(2), "disabled");
        next.applyIndicesSupported(new int[]{1});
        require(next.isItemEnabled(1) && !next.isItemEnabled(2), "new source group");
        next.setEditable(true);
        require(next.getPopupTrigger() == ComboPopupTrigger.CLICK_ONLY, "editor");
        next.setEditable(false);
        next.setPopupTrigger(ComboPopupTrigger.CLICK_ONLY);
        require(next.getPopupTrigger() == ComboPopupTrigger.CLICK_ONLY, "click only");
        MenuSelectionManager manager = MenuSelectionManager.defaultManager();
        require(ComboPopupCoordinator.hoverDelay(next) == 220, "first hover");
        first.getPopup().setInvoker(first);
        try {
            manager.setSelectedPath(new MenuElement[]{first.getPopup()});
            require(ComboPopupCoordinator.hoverDelay(next) == 110, "first handoff");
            require(ComboPopupCoordinator.hoverDelay(first) < 0, "self handoff");
        } finally {
            manager.clearSelectedPath();
        }
        Rectangle bounds = new Rectangle(-180, 40, 110, 80);
        Point a = new Point(-30, 180), b = new Point(-45, 140);
        require(ComboPopupController.approaching(a, b, bounds)
                && !ComboPopupController.approaching(b, a, bounds), "diagonal");
    }

    // 一轮事件内验证箭头、临时选区、键盘取消和确认、菜单互斥及组件卸载。
    private static void window() {
        boolean reduced = ThemeManager.reduceMotion;
        ThemeManager.reduceMotion = true;
        JFrame frame = new JFrame("ComboPopupChecks");
        try {
            CustomComboBox<String> first = combo(), second = combo();
            frame.setLayout(new FlowLayout());
            frame.add(first);
            frame.add(second);
            frame.pack();
            frame.setVisible(true);
            AtomicInteger changes = new AtomicInteger();
            first.addActionListener(e -> changes.incrementAndGet());
            CustomComboPopup popup = first.getPopup();
            click(first.getArrowButton());
            require(first.isPopupVisible() && first.getPopupProgress() == 1, "arrow");
            require(ComboPopupCoordinator.hoverDelay(second) < 0, "respect pin");
            key(first, KeyEvent.VK_DOWN);
            require(popup.getList().getSelectedIndex() == 2 && first.getSelectedIndex() == 0, "keyboard preview");
            key(first, KeyEvent.VK_ESCAPE);
            require(!first.isPopupVisible() && changes.get() == 0, "cancel");
            click(first);
            Rectangle row = popup.getList().getCellBounds(2, 2);
            Point point = new Point(4, row.y + row.height / 2);
            popup.preview(point);
            require(changes.get() == 0, "mouse preview");
            popup.getController().choose(point);
            require(changes.get() == 1 && first.getSelectedIndex() == 2 && !first.isPopupVisible(), "commit once");
            first.showPopup();
            second.showPopup();
            require(!first.isPopupVisible() && second.isPopupVisible(), "only one popup");
            second.setEnabled(false);
            require(!second.isPopupVisible(), "disabled");
            first.showPopup();
            frame.remove(first);
            require(!first.isPopupVisible(), "detach");
        } finally {
            frame.dispose();
            ThemeManager.reduceMotion = reduced;
        }
    }

    // 不等待中间焦点事件便连续切换两个下拉框，验证旧失焦通知不会收起刚刚打开的新菜单。
    private static void focusHandoff() throws Exception {
        Robot events = new Robot();
        JFrame[] frame = new JFrame[1];
        CustomComboBox<?>[] boxes = new CustomComboBox<?>[2];
        try {
            SwingUtilities.invokeAndWait(() -> {
                frame[0] = new JFrame("Combo focus");
                frame[0].setLayout(new FlowLayout());
                for (int i = 0; i < boxes.length; i++) {
                    boxes[i] = combo();
                    frame[0].add(boxes[i]);
                }
                frame[0].pack();
                frame[0].setVisible(true);
                boxes[0].requestFocusInWindow();
            });
            events.waitForIdle();
            SwingUtilities.invokeAndWait(() -> {
                click(boxes[0]);
                click(boxes[1]);
                click(boxes[0]);
            });
            events.waitForIdle();
            SwingUtilities.invokeAndWait(() -> require(boxes[0].isPopupVisible()
                    && !boxes[1].isPopupVisible(), "stale focus loss"));
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                if (frame[0] != null) frame[0].dispose();
            });
        }
    }

    private static void click(Component target) {
        for (int id : new int[]{MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED})
            target.dispatchEvent(new MouseEvent(target, id, System.currentTimeMillis(), 0, 3, 3, 1, false, MouseEvent.BUTTON1));
    }

    private static void key(CustomComboBox<?> box, int key) {
        KeyEvent e = new KeyEvent(box, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, key, KeyEvent.CHAR_UNDEFINED);
        require(box.getPopup().getController().dispatchKeyEvent(e), "key " + key);
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
