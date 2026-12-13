package net.doge.ui.playback;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.playback.MusicPlayer;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.catalog.renderer.MusicListRenderer;
import net.doge.ui.library.ModelList;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import static net.doge.infra.image.ScaleUtil.scale;

// 在离屏分层面板中检查浮动队列的布局、定位和队列操作。
public final class PlaybackQueueChecks {
    private final JPanel host = new JPanel(null);
    private final JRootPane root = new JRootPane();
    private final JButton trigger = new JButton();
    private final DefaultListModel<MusicResource> model = new ModelList.BatchModel<>();
    private final CustomList<MusicResource> queue = new CustomList<>(model);
    private final List<AbstractButton> buttons = new ArrayList<>();
    private PlaybackQueuePanel panel;
    private CustomList<?> rows;
    private boolean expanded;
    private int selected = -1;
    private int initialListeners;

    // 将自动定位和后续断言分到两个事件循环，覆盖真实打开时序。
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        PlaybackQueueChecks[] test = new PlaybackQueueChecks[1];
        SwingUtilities.invokeAndWait(() -> {
            test[0] = new PlaybackQueueChecks();
            test[0].open();
        });
        SwingUtilities.invokeAndWait(test[0]::actions);
    }

    // 用重复歌曲检查定位是否依据队列下标。
    private void open() {
        host.add(root);
        host.setSize(scale(960), scale(640));
        root.setSize(host.getSize());
        root.getContentPane().setLayout(null);
        root.getContentPane().add(trigger);
        trigger.setBounds(scale(822), scale(570), scale(40), scale(40));
        host.addNotify();
        root.doLayout();
        NetMusicInfo song = new NetMusicInfo();
        ModelList.batchAdd(model, () -> {
            for (int i = 0; i < 100; i++) model.addElement(song);
        });
        queue.setSelectedIndex(2);
        queue.on(ListAction.PLAY, () -> selected = queue.getSelectedIndex());
        queue.on(ListAction.REMOVE, () -> model.remove(queue.getSelectedIndex()));
        MusicListRenderer renderer = new MusicListRenderer(new MusicPlayer(null, null, Runnable::run));
        panel = new PlaybackQueuePanel(trigger, model, queue, renderer, () -> 81, () -> expanded = true);
        initialListeners = model.getListDataListeners().length;
        trigger.doClick(0);
        layout(panel);
        check(panel.isShowing() && panel.getParent() == root.getLayeredPane(), "popup layer");
        check(panel.getWidth() > 0 && panel.getY() > 0 && panel.getY() + panel.getHeight() < trigger.getY(), "anchor");
        check(rows.getModel() == model && buttons.size() == 3, "queue components");
    }

    // 展开实际组件树，记录队列列表和标题栏按钮。
    private void layout(Container parent) {
        parent.doLayout();
        for (Component c : parent.getComponents()) {
            if (c instanceof CustomList) rows = (CustomList<?>) c;
            else if (c instanceof AbstractButton && !(c.getParent() instanceof JScrollBar))
                buttons.add((AbstractButton) c);
            else if (c instanceof Container) layout((Container) c);
        }
    }

    // 验证定位不干扰主队列选中项，响应用户操作后同步到同一个模型。
    private void actions() {
        try {
            check(rows.getSelectedIndex() == 81 && rows.getFirstVisibleIndex() <= 81 && rows.getLastVisibleIndex() >= 81, "locate current");
            check(Math.abs(rows.getCellBounds(81, 81).getCenterY() - rows.getVisibleRect().getCenterY()) <= 1, "center current");
            check(queue.getSelectedIndex() == 2, "independent selection");
            rows.setSelectedIndex(78);
            rows.runAction(ListAction.PLAY);
            check(selected == 78, "play selected row");
            rows.runAction(ListAction.REMOVE);
            check(rows.getModel().getSize() == 99, "live model");
            buttons.get(0).doClick(0);
            check(rows.getSelectedIndex() == 81, "relocate");

            // 从其他列表播放时会先清空再批量入队，浮窗应继续显示完整队列。
            DefaultListModel<MusicResource> tracks = new DefaultListModel<>();
            for (int i = 0; i < 5; i++) tracks.addElement(new NetMusicInfo());
            JList<MusicResource> source = new JList<>(tracks);
            source.setSelectedIndex(2);
            QueueSelection.select(queue, model, source, tracks.get(2), false, 81);
            check(rows.getModel() == queue.getModel() && rows.getModel().getSize() == 5
                    && rows.getModel().getElementAt(2) == tracks.get(2), "batch replacement");
            buttons.get(1).doClick(0);
            check(expanded && !panel.isVisible(), "expand");
            trigger.doClick(0);
            trigger.doClick(0);
            check(!panel.isVisible(), "toggle");
            trigger.doClick(0);
            root.dispatchEvent(new MouseEvent(root, MouseEvent.MOUSE_PRESSED, 0, 0, 0, 0, 0, 0, 1, false, MouseEvent.BUTTON1));
            check(!panel.isVisible() && rows.getModel() != model, "outside press");
            check(model.getListDataListeners().length == initialListeners, "listeners released");
        } finally {
            panel.close();
            host.removeNotify();
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
