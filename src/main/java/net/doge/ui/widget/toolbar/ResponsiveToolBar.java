package net.doge.ui.widget.toolbar;

import net.doge.i18n.I18n;
import net.doge.ui.action.UiCommand;
import net.doge.ui.widget.base.PopupHost;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.menu.CustomMenuItem;
import net.doge.ui.widget.menu.CustomPopupMenu;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;

import static net.doge.infra.image.ScaleUtil.scale;

// 操作工具栏始终保持一行，导航工具栏继续使用 WrappingToolBar。
public class ResponsiveToolBar extends CustomToolBar {
    private final CustomButton more = CustomButton.icon("player.more", "menu.more", 36);
    private final CustomPopupMenu overflow;
    private final List<AbstractButton> secondary = new ArrayList<>();
    private final List<AbstractButton> collapsed = new ArrayList<>();
    private final CustomLabel selection = new CustomLabel();
    private JComponent filter, count;
    private final CustomButton clearSelection = CustomButton.icon("window.close", "list.clearSelection", 32);
    private JList<?> owner;
    private java.util.function.Supplier<JList<?>> activeList;
    private boolean pending;

    // 同一套按钮语义供主栏、溢出菜单和列表快捷键使用。
    public CustomButton action(String icon, String label, Runnable command) {
        CustomButton button = CustomButton.icon(icon, label, 36, 18);
        UiCommand.bind(button, e -> command.run());
        add(button);
        return button;
    }

    // 子类按任务状态或当前模型补充可用条件。
    protected void updateActions() {
    }

    // 连续批量增删只在事件循环末尾更新一次工具栏。
    protected final void scheduleRefresh() {
        if (pending) return;
        pending = true;
        SwingUtilities.invokeLater(() -> {
            pending = false;
            refresh();
        });
    }

    public final void refresh() {
        if (owner == null) return;
        owner = activeList.get();
        int n = owner.getSelectionModel().getSelectedItemsCount();
        if (n > 1 && !selection.isVisible()) {
            selection.setOpacity(0);
            selection.transitionOpacity(1);
        }
        selection.setVisible(n > 1);
        selection.setText(n > 1 ? String.format(I18n.getText("list.selected"), n) : "");
        clearSelection.setVisible(n > 1);
        updateActions();
        revalidate();
        repaint();
    }

    public ResponsiveToolBar(PopupHost host) {
        setLayout(null);
        overflow = new CustomPopupMenu(host);
        more.addActionListener(e -> showMore());
        add(more);
        selection.setVisible(false);
        add(selection);
        clearSelection.setVisible(false);
        UiCommand.bind(clearSelection, e -> {
            owner.clearSelection();
            owner.requestFocusInWindow();
        });
        add(clearSelection);
    }

    // 次要操作仅进入更多菜单，保留原按钮的可见性、禁用状态和业务绑定。
    public void secondary(AbstractButton... buttons) {
        for (AbstractButton button : buttons) {
            secondary.add(button);
            if (button.getParent() != this) add(button);
        }
    }

    // 共用一块统计区域，批量选中时替换总数。
    public void summary(JComponent filter, JComponent count, JList<?> list) {
        this.filter = filter;
        this.count = count;
        if (filter != null) add(filter);
        add(count);
        owner = list;
        activeList = () -> list;
        observe(list);
    }

    // 收藏页的歌曲和实体卡片共用操作区，但选区必须跟随当前类别。
    public void alternate(JList<?> list, java.util.function.Supplier<JList<?>> active) {
        activeList = active;
        observe(list);
    }

    private void observe(JList<?> list) {
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) refresh();
        });
        ListDataListener listener = new ListDataListener() {
            public void intervalAdded(ListDataEvent e) { scheduleRefresh(); }
            public void intervalRemoved(ListDataEvent e) { scheduleRefresh(); }
            public void contentsChanged(ListDataEvent e) { scheduleRefresh(); }
        };
        list.getModel().addListDataListener(listener);
        list.addPropertyChangeListener("model", e -> {
            ((ListModel<?>) e.getOldValue()).removeListDataListener(listener);
            list.getModel().addListDataListener(listener);
            scheduleRefresh();
        });
        list.addPropertyChangeListener("taskStatus", e -> scheduleRefresh());
        scheduleRefresh();
    }

    // 在打开瞬间读取最新的图标、文案和命令状态，隐藏项目不占位。
    private void showMore() {
        overflow.removeAll();
        boolean previousDanger = false;
        List<AbstractButton> commands = new ArrayList<>(collapsed);
        commands.addAll(secondary);
        for (AbstractButton button : commands) {
            if (!button.isVisible()) continue;
            boolean danger = Boolean.TRUE.equals(button.getClientProperty("dangerous"));
            if (overflow.getComponentCount() > 0 && danger != previousDanger) overflow.addSeparator();
            addCommand(button);
            previousDanger = danger;
        }
        if (overflow.getComponentCount() > 0) overflow.show(more, 0, 0);
    }

    private void addCommand(AbstractButton button) {
        if (!button.isVisible()) return;
        String text = button.getToolTipText();
        CustomMenuItem item = new CustomMenuItem(text == null ? button.getText() : text);
        item.setIcon(button.getIcon());
        item.setEnabled(button.isEnabled());
        item.setDangerous(Boolean.TRUE.equals(button.getClientProperty("dangerous")));
        item.addActionListener(e -> {
            if (!button.isVisible() || !button.isEnabled()) return;
            JPopupMenu menu = button.getComponentPopupMenu();
            UiCommand command = UiCommand.of(button);
            if (menu != null) menu.show(more, 0, 0);
            else if (command != null) command.run();
            else button.doClick(0);
        });
        overflow.add(item);
    }

    @Override
    public Dimension getPreferredSize() {
        int height = scale(44);
        for (Component c : getComponents())
            if (c.isVisible() && !secondary.contains(c))
                height = Math.max(height, c.getPreferredSize().height + scale(4));
        return new Dimension(scale(360), height);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(scale(120), getPreferredSize().height);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    private void place(Component c, int x, int width) {
        if (c instanceof AbstractButton) {
            if (width <= 0 && c.isFocusOwner() && c != more && more.getWidth() > 0) more.requestFocusInWindow();
            c.setFocusable(width > 0);
        }
        int h = Math.min(getHeight(), c.getPreferredSize().height);
        if (c instanceof AbstractButton) h = Math.min(getHeight(), Math.max(h, scale(36)));
        c.setBounds(x, (getHeight() - h) / 2, Math.max(0, width), h);
    }

    // 先压缩搜索框，再将放不下的按钮移入更多。业务设置的 visible 不参与布局写回。
    @Override
    public void doLayout() {
        collapsed.clear();
        int gap = scale(6), right = getWidth() - scale(6), x = scale(6);
        int side = scale(36);
        int preferred = 0;
        for (Component c : getComponents()) {
            if (!c.isVisible() || c == more || c == filter || c == count || c == selection || secondary.contains(c)) continue;
            preferred += gap + Math.max(c instanceof AbstractButton ? side : 0, c.getPreferredSize().width);
        }
        if (filter != null && filter.isVisible()) preferred += Math.min(scale(116), filter.getPreferredSize().width);
        boolean needed = secondary.stream().anyMatch(Component::isVisible) || preferred > right - x;
        if (needed) {
            right -= side;
            place(more, right, side);
            right -= gap;
        } else place(more, 0, 0);
        if (clearSelection.isVisible()) {
            right -= side;
            place(clearSelection, right, side);
            right -= gap;
        }
        if (count != null) {
            Component label = selection.isVisible() ? selection : count;
            int width = label.getPreferredSize().width;
            if (label != count) count.setBounds(0, 0, 0, 0);
            if (right - x >= Math.max(scale(220), preferred) + width + gap) {
                place(label, right - width, width);
                right -= width + gap;
            } else label.setBounds(0, 0, 0, 0);
        }
        int reserve = filter == null || !filter.isVisible() ? 0 : Math.min(filter.getPreferredSize().width, Math.min(scale(116), right / 3));
        for (Component c : getComponents()) {
            if (!c.isVisible() || c == more || c == filter || c == count || c == clearSelection || c == selection) continue;
            if (secondary.contains(c)) {
                place(c, 0, 0);
                continue;
            }
            int width = c.getPreferredSize().width;
            if (c instanceof AbstractButton) width = Math.max(side, width);
            else if (c instanceof JComboBox) width = Math.min(width, Math.max(scale(96), right / 3));
            if (x + width + gap > right - reserve && c instanceof AbstractButton) {
                collapsed.add((AbstractButton) c);
                place(c, 0, 0);
                continue;
            }
            width = Math.min(width, Math.max(0, right - x - reserve - gap));
            place(c, x, width);
            x += width + gap;
        }
        if (filter != null && filter.isVisible()) {
            int width = Math.max(0, Math.min(right - x, Math.min(scale(240), filter.getPreferredSize().width)));
            place(filter, right - width, width);
        }
        if (collapsed.isEmpty() && secondary.stream().noneMatch(Component::isVisible)) place(more, 0, 0);
    }
}
