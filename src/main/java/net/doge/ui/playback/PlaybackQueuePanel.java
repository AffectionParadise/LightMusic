package net.doge.ui.playback;

import net.doge.catalog.model.base.MusicResource;
import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.catalog.renderer.MusicListRenderer;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.popup.PopupMotion;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.util.core.math.MathUtil;

import javax.swing.*;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import java.awt.*;
import java.awt.event.*;
import java.util.function.IntSupplier;

import static net.doge.infra.image.ScaleUtil.scale;

// 与完整队列共用歌曲模型，浮窗保留独立的列表选区和滚动位置。
public final class PlaybackQueuePanel extends CustomPanel {
    private final CustomList<MusicResource> rows = new CustomList<>();
    private final CustomScrollPane scroll = new CustomScrollPane(rows);
    private final CustomLabel count = new CustomLabel();
    private final CustomButton locate = button("action.findTrack", "list.current");
    private boolean open;
    private int pivot;
    private final PopupMotion motion = new PopupMotion(this::repaint, expanded -> {
        if (!expanded) {
            setVisible(false);
            rows.setModel(this.empty);
        }
    });
    private final AWTEventListener dismiss = this::dismissOutside;
    private final AbstractButton trigger;
    private final IntSupplier current;
    private final DefaultListModel<MusicResource> model;
    private final DefaultListModel<MusicResource> empty = new DefaultListModel<>();
    private final ListDataListener changes = new ListDataListener() {
        public void intervalAdded(ListDataEvent e) {
            refresh();
        }

        public void intervalRemoved(ListDataEvent e) {
            refresh();
        }

        public void contentsChanged(ListDataEvent e) {
            refresh();
        }
    };

    public PlaybackQueuePanel(AbstractButton trigger, DefaultListModel<MusicResource> model,
                              CustomList<MusicResource> queue, MusicListRenderer renderer, IntSupplier current,
                              Runnable openPage) {
        super(new BorderLayout(0, scale(6)));
        this.trigger = trigger;
        this.current = current;
        this.model = model;
        setVisible(false);
        setBorder(new HDEmptyBorder(10, 12, 12, 12));
        CustomPanel header = new CustomPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.X_AXIS));
        CustomLabel title = new CustomLabel(I18n.getText("navigation.playQueue"));
        title.setFont(Fonts.NORMAL.deriveFont(Font.BOLD));
        count.setOpacity(.65f);
        header.add(Box.createHorizontalStrut(scale(6)));
        header.add(title);
        header.add(Box.createHorizontalStrut(scale(8)));
        header.add(count);
        header.add(Box.createHorizontalGlue());
        header.add(locate);
        CustomButton expand = button("action.open", "toolbar.goToPlayQueue");
        CustomButton close = button("window.close", "window.close");
        header.add(expand);
        header.add(close);
        add(header, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        locate.addActionListener(e -> locateCurrent());
        expand.addActionListener(e -> {
            close();
            openPage.run();
        });
        close.addActionListener(e -> close());

        renderer.setFloatingQueue(true);
        renderer.setCurrentIndex(current);
        rows.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        rows.setCellRenderer(renderer);
        rows.setCompact(queue.isCompact());
        queue.addPropertyChangeListener("compact", e -> rows.setCompact(queue.isCompact()));
        for (ListAction action : new ListAction[]{ListAction.PLAY, ListAction.REMOVE, ListAction.FAVORITE}) {
            rows.on(action, () -> {
                int index = rows.getSelectedIndex();
                if (queue.getModel() != model || index < 0 || index >= model.size()) return;
                queue.setSelectedIndex(index);
                queue.runAction(action);
                refresh();
            });
        }
        rows.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2
                        && rows.indexAt(e.getPoint()) == rows.getSelectedIndex())
                    rows.runAction(ListAction.PLAY);
            }
        });
        trigger.addActionListener(e -> {
            if (open) close();
            else open();
        });
        trigger.addHierarchyListener(e -> {
            if (!trigger.isShowing()) close();
        });
        trigger.addHierarchyBoundsListener(new HierarchyBoundsAdapter() {
            public void ancestorResized(HierarchyEvent e) {
                reposition();
            }

            public void ancestorMoved(HierarchyEvent e) {
                reposition();
            }
        });
    }

    // 浮窗标题栏按钮保留键盘及辅助功能名称。
    private static CustomButton button(String icon, String label) {
        CustomButton button = new CustomButton(ThemeIcon.load(icon, 17));
        button.setToolTipText(I18n.getText(label));
        button.getAccessibleContext().setAccessibleName(button.getToolTipText());
        Dimension size = new Dimension(scale(32), scale(32));
        button.setPreferredSize(size);
        button.setMaximumSize(size);
        return button;
    }

    // 挂载到当前窗口的浮层，保持原页面与歌词时间轴不变。
    private void open() {
        if (open || !trigger.isShowing()) return;
        open = true;
        JLayeredPane layer = trigger.getRootPane().getLayeredPane();
        if (getParent() != layer) layer.add(this, JLayeredPane.POPUP_LAYER, 0);
        rows.setModel(model);
        model.addListDataListener(changes);
        setVisible(true);
        motion.run(true);
        refresh();
        reposition();
        Toolkit.getDefaultToolkit().addAWTEventListener(dismiss,
                AWTEvent.MOUSE_EVENT_MASK | AWTEvent.KEY_EVENT_MASK | AWTEvent.WINDOW_FOCUS_EVENT_MASK);
        SwingUtilities.invokeLater(() -> {
            if (!open || !isShowing()) return;
            rows.requestFocusInWindow();
            locateCurrent();
        });
    }

    // 关闭时移除全局监听和模型绑定，避免后台队列批量更新时重复布局。
    public void close() {
        if (!open) return;
        open = false;
        Toolkit.getDefaultToolkit().removeAWTEventListener(dismiss);
        model.removeListDataListener(changes);
        scroll.stopWheelScrolling();
        motion.run(false);
    }

    // 在按钮上方就近展开，较小窗口为四边保留安全距离。
    private void reposition() {
        if (!isShowing() || !trigger.isShowing()) return;
        Container layer = getParent();
        Point anchor = SwingUtilities.convertPoint(trigger, trigger.getWidth(), 0, layer);
        int pad = scale(12), width = Math.min(scale(540), layer.getWidth() - 2 * pad);
        int height = Math.min(scale(448), Math.min(layer.getHeight() - 2 * pad, anchor.y - 2 * pad));
        if (width <= 0 || height <= 0) return;
        int x = Math.max(pad, Math.min(anchor.x - width, layer.getWidth() - width - pad));
        pivot = Math.max(0, Math.min(width, anchor.x - trigger.getWidth() / 2 - x));
        setBounds(x, anchor.y - height - pad, width, height);
        revalidate();
        repaint();
    }

    // 只刷新播放指示，保留用户正在浏览的位置。
    public void refresh() {
        if (!isVisible()) return;
        count.setText(Integer.toString(model.getSize()));
        locate.setEnabled(current.getAsInt() >= 0 && current.getAsInt() < model.size());
        rows.repaint();
    }

    // 首次打开或点击定位时滚动到当前歌曲。
    private void locateCurrent() {
        int index = current.getAsInt();
        if (index < 0 || index >= model.size()) return;
        scroll.stopWheelScrolling();
        rows.setSelectedIndex(index);
        // 当前行尽量居中，避免落在列表上下边缘的渐隐区域。
        JViewport viewport = scroll.getViewport();
        viewport.doLayout();
        Rectangle cell = rows.getCellBounds(index, index);
        if (cell == null) return;
        int height = viewport.getExtentSize().height;
        int y = cell.y - (height - cell.height) / 2;
        viewport.setViewPosition(new Point(0, MathUtil.clamp(y, 0, Math.max(0, rows.getHeight() - height))));
    }

    // 外部点击、失焦或 Esc 收起浮窗，不拦截其他页面操作。
    private void dismissOutside(AWTEvent event) {
        if (event.getID() == MouseEvent.MOUSE_PRESSED) {
            Component source = ((MouseEvent) event).getComponent();
            if (!SwingUtilities.isDescendingFrom(source, this) && !SwingUtilities.isDescendingFrom(source, trigger))
                close();
        } else if (event.getID() == KeyEvent.KEY_PRESSED && ((KeyEvent) event).getKeyCode() == KeyEvent.VK_ESCAPE) {
            ((KeyEvent) event).consume();
            close();
            trigger.requestFocusInWindow();
        } else if (event.getID() == WindowEvent.WINDOW_LOST_FOCUS && event.getSource() == SwingUtilities.getWindowAncestor(this)) {
            close();
        }
    }

    @Override
    public boolean contains(int x, int y) {
        return open && super.contains(x, y);
    }

    @Override
    protected boolean isPaintingOrigin() {
        return motion.progress() < 1;
    }

    @Override
    public void paint(Graphics g) {
        if (motion.progress() >= 1) {
            super.paint(g);
            return;
        }
        // 围绕触发按钮展开整层，动画中不改变视口和单元格的布局。
        Graphics2D canvas = (Graphics2D) g.create();
        try {
            double remaining = 1 - motion.progress();
            canvas.translate(pivot, getHeight());
            canvas.scale(1 - .12 * remaining, 1 - .32 * remaining);
            canvas.translate(-pivot, -getHeight());
            canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            motion.paint(canvas, getWidth(), getHeight(), 0, 0, super::paint);
        } finally {
            canvas.dispose();
        }
    }

    @Override
    public void paintComponent(Graphics g) {
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        int arc = scale(22);
        canvas.setColor(ThemeManager.colors().elevated);
        canvas.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
        canvas.setColor(ThemeManager.colors().border);
        canvas.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        canvas.dispose();
    }
}
