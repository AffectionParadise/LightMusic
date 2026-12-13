package net.doge.ui.lyrics;

import com.alibaba.fastjson2.JSONObject;
import net.doge.config.keys.LyricKeys;
import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.core.PopupPlacement;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.menu.CustomRadioButtonMenuItem;
import net.doge.ui.widget.menu.CustomSubMenu;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.popup.PopupMotion;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.textfield.CustomTextField;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static net.doge.infra.image.ScaleUtil.scale;

// 歌词样式直接挂在歌词菜单下，搜索和浏览不启动额外的渲染器。
public final class LyricStylePicker extends CustomSubMenu {
    private final CustomTextField filter = new CustomTextField(18, true) {
        // 提示仅参与绘制，获取焦点时保持可见，也不会成为搜索词。
        @Override
        public void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getDocument().getLength() != 0) return;
            Graphics2D copy = GraphicsUtil.text(g.create());
            copy.setColor(ThemeManager.colors().tertiary);
            FontMetrics metrics = copy.getFontMetrics();
            copy.drawString(I18n.getText("menu.styles.search"), getInsets().left + scale(2),
                    (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            copy.dispose();
        }

        // 输入法先处理候选词按键，剩余的导航键才交给网格。
        @Override
        protected boolean processKeyBinding(KeyStroke stroke, KeyEvent event, int condition, boolean pressed) {
            if (condition == WHEN_FOCUSED && pressed && event.getModifiersEx() == 0 && navigate(event.getKeyCode()))
                return true;
            return super.processKeyBinding(stroke, event, condition, pressed);
        }
    };
    private final CustomButton favorite = CustomButton.icon("action.favorite", "menu.addFavorite", 34);
    private final Set<LyricListStyle> saved = new LinkedHashSet<>();
    private final List<LyricListStyle> recent = new ArrayList<>();
    private final Map<LyricListStyle, CustomRadioButtonMenuItem> rows = new EnumMap<>(LyricListStyle.class);
    private final CustomPanel header = new CustomPanel(new BorderLayout(scale(6), 0));
    private final CustomLabel[] groups = new CustomLabel[4];
    private final CustomLabel noResults = new CustomLabel();
    private final Grid grid = new Grid();
    private final CustomScrollPane scroll = new CustomScrollPane(grid);
    private final List<CustomRadioButtonMenuItem> results = new ArrayList<>();
    private LyricListStyle selected = LyricListStyle.NORMAL;
    private boolean dirty;

    public LyricStylePicker(Consumer<LyricListStyle> change) {
        super(I18n.getText("toolbar.switchLyricStyle"), "lyrics.style");
        JPopupMenu popup = getPopupMenu();
        popup.setLayout(new BorderLayout(0, scale(6)));
        popup.add(header, BorderLayout.NORTH);
        popup.add(scroll, BorderLayout.CENTER);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVBar().setFocusable(false);
        scroll.setFocusable(false);
        header.add(filter);
        header.add(favorite, BorderLayout.EAST);
        filter.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                scheduleFilter();
            }

            public void removeUpdate(DocumentEvent e) {
                scheduleFilter();
            }

            public void changedUpdate(DocumentEvent e) {
                scheduleFilter();
            }
        });
        favorite.addActionListener(e -> {
            if (!saved.remove(selected)) saved.add(selected);
            refreshFavorite();
            rebuild();
        });
        for (int i = 0; i < groups.length; i++) {
            groups[i] = new CustomLabel();
            groups[i].setOpacity(.7f);
        }
        String[] names = LyricListStyle.getNames();
        for (LyricListStyle style : LyricListStyle.values()) {
            CustomRadioButtonMenuItem item = new CustomRadioButtonMenuItem(names[style.ordinal()]) {
                @Override
                public void transitionDrawBg(boolean active) {
                    grid.highlight(this, active);
                }
            };
            item.addActionListener(e -> change.accept(style));
            rows.put(style, item);
        }
        filter.addActionListener(e -> confirm());
        rebuild();
    }

    // 保留最近使用的四个不同样式，持久化使用稳定标识。
    public void select(LyricListStyle style) {
        selected = style;
        recent.remove(style);
        recent.add(0, style);
        if (recent.size() > 4) recent.remove(4);
        rows.forEach((key, item) -> item.setSelected(key == selected));
    }

    public void load(JSONObject config) {
        restore(config.getString(LyricKeys.STYLE_FAVORITES), saved);
        restore(config.getString(LyricKeys.RECENT_STYLES), recent);
    }

    private static void restore(String ids, Collection<LyricListStyle> output) {
        output.clear();
        if (ids == null) return;
        for (String id : ids.split(",")) {
            LyricListStyle style = LyricListStyle.fromId(id);
            if (id.equals(style.getId()) && !output.contains(style)) output.add(style);
        }
    }

    public void save(JSONObject config) {
        config.put(LyricKeys.STYLE_FAVORITES, saved.stream().map(LyricListStyle::getId).collect(Collectors.joining(",")));
        config.put(LyricKeys.RECENT_STYLES, recent.stream().map(LyricListStyle::getId).collect(Collectors.joining(",")));
    }

    @Override
    public void setPopupMenuVisible(boolean visible) {
        if (visible == isPopupMenuVisible()) return;
        if (visible && isShowing()) {
            filter.setText("");
            filter.getAccessibleContext().setAccessibleName(I18n.getText("menu.styles.search"));
            refreshFavorite();
            rebuild();
            sizeForScreen();
        } else {
            dirty = false;
            scroll.stopWheelScrolling();
            filter.setCaretVisible(false);
        }
        super.setPopupMenuVisible(visible);
        if (visible && isPopupMenuVisible()) SwingUtilities.invokeLater(() -> {
            if (filter.isShowing()) filter.requestFocus();
        });
    }

    // 弹层只占用当前工作区的一部分，始终为样式区内部的滚动条预留宽度。
    private void sizeForScreen() {
        Rectangle screen = PopupPlacement.screenArea(this, getLocationOnScreen());
        Insets padding = getPopupMenu().getInsets();
        int width = Math.min(scale(620), screen.width - padding.left - padding.right);
        int limit = Math.round(screen.height * .7f) - padding.top - padding.bottom
                - header.getPreferredSize().height - scale(6);
        grid.measure(width - scroll.getThickness());
        int height = Math.min(grid.getPreferredSize().height, Math.min(scale(420), limit));
        scroll.setPreferredSize(new Dimension(width, Math.max(1, height)));
    }

    // 回车确认当前定位项，输入后立即回车也先按最新文本过滤。
    private void confirm() {
        if (dirty) rebuild();
        if (results.isEmpty()) return;
        CustomRadioButtonMenuItem item = grid.current == null ? results.get(0) : grid.current;
        MenuSelectionManager.defaultManager().clearSelectedPath();
        item.doClick(0);
    }

    // 上下键浏览搜索结果，保留输入框的左右移动、选词和剪贴板快捷键。
    private boolean navigate(int key) {
        if (key != KeyEvent.VK_ESCAPE && key != KeyEvent.VK_DOWN && key != KeyEvent.VK_UP
                && key != KeyEvent.VK_PAGE_DOWN && key != KeyEvent.VK_PAGE_UP) return false;
        MenuSelectionManager manager = MenuSelectionManager.defaultManager();
        MenuElement[] path = manager.getSelectedPath();
        int end = path.length;
        while (end > 0 && path[end - 1] != getPopupMenu()) end--;
        if (end == 0) return false;
        if (key == KeyEvent.VK_ESCAPE) {
            manager.setSelectedPath(Arrays.copyOf(path, end - 1));
            return true;
        }
        if (dirty) rebuild();
        if (results.isEmpty()) return true;
        int index = results.indexOf(grid.current);
        boolean forward = key == KeyEvent.VK_DOWN || key == KeyEvent.VK_PAGE_DOWN;
        int step = key == KeyEvent.VK_DOWN || key == KeyEvent.VK_UP ? 1
                : grid.columns * Math.max(1, scroll.getViewport().getHeight() / grid.rowHeight);
        index = index < 0 ? (forward ? 0 : results.size() - 1)
                : Math.max(0, Math.min(results.size() - 1, index + (forward ? step : -step)));
        CustomRadioButtonMenuItem item = results.get(index);
        MenuElement[] next = Arrays.copyOf(path, end + 1);
        next[end] = item;
        manager.setSelectedPath(next);
        scroll.stopWheelScrolling();
        grid.scrollRectToVisible(item.getBounds());
        return true;
    }

    private void refreshFavorite() {
        boolean active = saved.contains(selected);
        favorite.setThemedIcon(ThemeIcon.load(active ? "action.unfavorite" : "action.favorite", 17));
        String tip = I18n.getText(active ? "menu.styles.unpin" : "menu.styles.pin") + " · " + LyricListStyle.getNames()[selected.ordinal()];
        favorite.setToolTipText(tip);
        favorite.getAccessibleContext().setAccessibleName(tip);
    }

    // 合并输入法和替换选区产生的多次文档变更。
    private void scheduleFilter() {
        if (dirty || !isPopupMenuVisible()) return;
        dirty = true;
        SwingUtilities.invokeLater(() -> {
            if (dirty && isPopupMenuVisible()) rebuild();
        });
    }

    // 同一样式只展示一次，收藏优先于最近使用。
    private void rebuild() {
        dirty = false;
        JPopupMenu popup = getPopupMenu();
        MenuSelectionManager manager = MenuSelectionManager.defaultManager();
        MenuElement[] path = manager.getSelectedPath();
        for (int i = 0; i + 1 < path.length; i++) {
            if (path[i] == popup) manager.setSelectedPath(Arrays.copyOf(path, i + 1));
        }
        scroll.scrollToTop();
        grid.reset();
        grid.removeAll();
        results.clear();
        String query = filter.getText().trim().toLowerCase(Locale.ROOT);
        String[] labels = {I18n.getText("menu.styles.saved"), I18n.getText("menu.styles.recent"),
                I18n.getText("menu.styles.builtIn"), I18n.getText("menu.styles.extensions")};
        String[] names = LyricListStyle.getNames();
        Set<LyricListStyle> remaining = EnumSet.allOf(LyricListStyle.class);
        for (int i = 0; i < groups.length; i++) {
            boolean first = true;
            for (LyricListStyle style : i == 0 ? saved : i == 1 ? recent : Arrays.asList(LyricListStyle.values())) {
                if (i == 2 && style.getId().startsWith("mod:") || !remaining.remove(style)) continue;
                String name = names[style.ordinal()];
                if (!(name + " " + style.getId()).toLowerCase(Locale.ROOT).contains(query)) continue;
                if (first) {
                    groups[i].setText(labels[i]);
                    groups[i].setForeground(ThemeManager.target().secondary);
                    grid.add(groups[i]);
                    first = false;
                }
                CustomRadioButtonMenuItem row = rows.get(style);
                row.setText(name);
                row.setSelected(selected == style);
                results.add(row);
                grid.add(row);
            }
        }
        if (results.isEmpty()) {
            noResults.setText(I18n.getText("menu.styles.empty"));
            noResults.setForeground(ThemeManager.target().secondary);
            grid.add(noResults);
        }
        grid.revalidate();
        scroll.repaint();
    }

    // 固定搜索栏，只有网格参与滚动。悬停块跟随内容坐标，由视口裁剪。
    private final class Grid extends CustomPanel {
        private final PopupMotion motion = new PopupMotion(this::repaint, open -> {
        });
        private CustomRadioButtonMenuItem current;
        private int columns = 4;
        private int rowHeight = scale(36);

        Grid() {
            super(null);
        }

        // 每次打开时依据当前字体与屏幕尺寸确定列数，筛选期间不改变列宽。
        void measure(int width) {
            int cell = scale(134);
            rowHeight = scale(36);
            for (CustomRadioButtonMenuItem row : rows.values()) {
                Dimension d = row.getPreferredSize();
                cell = Math.max(cell, d.width);
                rowHeight = Math.max(rowHeight, d.height);
            }
            columns = Math.max(1, Math.min(4, width / cell));
        }

        // Swing 切换行时先取消旧行再选中新行，延后一轮清空避免中断位移动画。
        void highlight(CustomRadioButtonMenuItem item, boolean armed) {
            if (armed && item.getParent() == this) {
                Rectangle bounds = item.getBounds();
                bounds.grow(-scale(2), -scale(1));
                motion.highlight(bounds, current != null);
                current = item;
            } else if (item == current) SwingUtilities.invokeLater(() -> {
                if (current == item && !item.isArmed()) reset();
            });
        }

        private void reset() {
            current = null;
            motion.reset();
            repaint();
        }

        @Override
        public void removeNotify() {
            reset();
            super.removeNotify();
        }

        @Override
        public void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = GraphicsUtil.setup(graphics.create());
            motion.paintHighlight(g, current != null && current.getModel().isPressed());
            g.dispose();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(0, arrange(false));
        }

        @Override
        public void doLayout() {
            arrange(true);
        }

        // 分组标题独占一行，剩余宽度平均分配给每列。
        private int arrange(boolean apply) {
            int width = getWidth(), y = 0, column = 0;
            for (Component c : getComponents()) {
                if (c instanceof JMenuItem) {
                    int x = width * column / columns;
                    if (apply) c.setBounds(x, y, width * (column + 1) / columns - x, rowHeight);
                    if (++column == columns) {
                        column = 0;
                        y += rowHeight;
                    }
                } else {
                    if (column > 0) y += rowHeight;
                    column = 0;
                    int h = Math.max(scale(28), c.getPreferredSize().height);
                    if (apply) c.setBounds(0, y, width, h);
                    y += h;
                }
            }
            return y + (column == 0 ? 0 : rowHeight);
        }
    }
}
