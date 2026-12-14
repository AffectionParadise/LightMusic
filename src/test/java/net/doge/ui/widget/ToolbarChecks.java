package net.doge.ui.widget;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.i18n.I18n;
import net.doge.ui.action.UiCommand;
import net.doge.ui.playback.QueueToolBar;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.textfield.CustomTextField;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import static net.doge.infra.image.ScaleUtil.scale;

// 验证队列工具栏缩放、批量选择、定位及撤销行为。
public final class ToolbarChecks {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            checkQueue();
            var actions = new net.doge.ui.widget.toolbar.ResponsiveToolBar(null);
            var play = actions.action("player.play", "menu.playSelected", () -> {});
            var append = actions.action("player.append", "detail.append", () -> {});
            if (play.getIcon().getIconWidth() != scale(18) || play.getIcon().getIconHeight() != append.getIcon().getIconHeight()
                    || !play.getPreferredSize().equals(append.getPreferredSize()))
                throw new AssertionError("Inconsistent selection toolbar");
        });
    }

    private static void checkQueue() {
        var list = new CustomList<MusicResource>();
        var model = new DefaultListModel<MusicResource>();
        for (String name : List.of("Alpha", "Beta", "Alpha 2")) {
            var song = new NetMusicInfo();
            song.setName(name);
            model.addElement(song);
        }
        list.setModel(model);
        var remove = new CustomButton();
        var restored = new ArrayList<MusicResource>();
        Runnable noAction = () -> {};
        var bar = new QueueToolBar(null, list, new CustomLabel("3"), () -> 1, remove,
                noAction, noAction, noAction, noAction, restored::addAll);
        bar.refresh();
        if (remove.isEnabled()) throw new AssertionError("Empty selection");
        checkWidths(bar);
        list.setSelectionInterval(0, 2);
        if (!remove.isEnabled()) throw new AssertionError("Selected items");
        checkWidths(bar);
        UiCommand.of(button(bar, "list.clearSelection")).run();
        if (!list.isSelectionEmpty() || remove.isEnabled()) throw new AssertionError("Clear selection");

        for (Component c : bar.getComponents()) if (c instanceof CustomTextField search) {
            search.setText("alpha");
            for (int index : new int[]{0, 2, 0}) {
                search.postActionEvent();
                if (list.getModel() != model || list.getSelectedIndex() != index) throw new AssertionError(index);
            }
        }
        UiCommand.of(button(bar, "list.current")).run();
        if (list.getSelectedIndex() != 1) throw new AssertionError("Current track");
        bar.remember(List.of(model.firstElement()));
        var undo = button(bar, "queue.undo");
        UiCommand.of(undo).run();
        if (undo.isVisible() || !restored.equals(List.of(model.firstElement()))) throw new AssertionError("Undo");
    }

    private static AbstractButton button(QueueToolBar bar, String key) {
        for (Component c : bar.getComponents())
            if (c instanceof AbstractButton b && I18n.getText(key).equals(b.getToolTipText())) return b;
        throw new AssertionError(key);
    }

    // 覆盖临界宽度，折叠的按钮不能接受焦点，也不能与搜索、计数及更多按钮重叠。
    private static void checkWidths(QueueToolBar bar) {
        for (int width = 180; width <= 880; width += 5) {
            bar.setSize(scale(width), bar.getPreferredSize().height);
            bar.doLayout();
            var bounds = new Rectangle(bar.getSize());
            var occupied = new ArrayList<Rectangle>();
            for (var c : bar.getComponents()) {
                if (!c.isVisible()) continue;
                if (c.getWidth() == 0) {
                    if (c instanceof AbstractButton && c.isFocusable()) throw new AssertionError("Hidden control");
                    continue;
                }
                Rectangle rect = c.getBounds();
                if (!bounds.contains(rect) || occupied.stream().anyMatch(rect::intersects))
                    throw new AssertionError(width + " " + rect + " " + occupied);
                occupied.add(rect);
            }
            if (button(bar, "menu.more").getWidth() <= 0) throw new AssertionError("Overflow missing");
        }
    }
}
