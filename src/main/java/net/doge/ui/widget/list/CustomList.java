package net.doge.ui.widget.list;

import net.doge.catalog.model.ArtworkUpdates;
import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.UiAppearance;
import net.doge.ui.action.UiCommand;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.list.renderer.base.ListCellView;
import net.doge.ui.widget.list.transferhandler.ListItemTransferHandler;
import net.doge.ui.widget.scrollpane.CustomScrollPane;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;

public class CustomList<E> extends JList<E> {
    private static boolean reduceMotion;
    private final java.util.Map<ListModel<E>, ViewState> positions = new java.util.WeakHashMap<>();
    private final ListMotion motion = new ListMotion(this);
    private final BitSet selected = new BitSet();
    private final EnumMap<ListAction, BooleanSupplier> availability = new EnumMap<>(ListAction.class);
    private final EnumMap<ListAction, Runnable> actions = new EnumMap<>(ListAction.class);
    private int bottomClearance, pressedIndex = -1;
    private CompoundBorder clearanceBorder;
    private boolean compact;
    private ListCellView view;
    private JViewport viewport;
    // 同一批封面只扫描一次可见行。按对象身份去重，避免图片写入改变实体的哈希值。
    private static final Set<CustomList<?>> ARTWORK_LISTS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<Object> PENDING_ARTWORK = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Consumer<Object> ARTWORK_LISTENER = item -> {
        synchronized (PENDING_ARTWORK) {
            if (!PENDING_ARTWORK.add(item) || PENDING_ARTWORK.size() > 1) return;
        }
        SwingUtilities.invokeLater(CustomList::refreshArtwork);
    };

    // 先取走当前批次，重绘期间到达的新图片在下一轮处理。
    private static void refreshArtwork() {
        Set<Object> ready = Collections.newSetFromMap(new IdentityHashMap<>());
        synchronized (PENDING_ARTWORK) {
            ready.addAll(PENDING_ARTWORK);
            PENDING_ARTWORK.clear();
        }
        for (CustomList<?> list : ARTWORK_LISTS) list.view.artworkChanged(list, ready);
    }

    private Point viewportPointer;
    private final javax.swing.event.ChangeListener viewportListener = e -> {
        if (viewportPointer == null || viewport == null || view == null) return;
        updatePointer(SwingUtilities.convertPoint(viewport, viewportPointer, this));
    };
    private ListAction pressedAction;
    private ListItemTransferHandler<E> reorder;

    public CustomList() {
        init();
    }

    public CustomList(ListModel<E> model) {
        super(model);
        init();
    }

    public static void setReduceMotion(boolean reduce) {
        reduceMotion = reduce;
    }

    public static boolean isReduceMotion() {
        return reduceMotion;
    }

    // 列表偏好独立保存，界面总开关只在判断是否播放动画时覆盖它。
    public static boolean skipAnimations() {
        return reduceMotion || ThemeManager.reduceMotion;
    }

    private void init() {
        UiAppearance.track(this);
        UiAppearance.applyListTheme(this, ThemeManager.target());
        setOpaque(false);
        setVisibleRowCount(0);
        enableEvents(AWTEvent.MOUSE_MOTION_EVENT_MASK | AWTEvent.MOUSE_EVENT_MASK);
        addListSelectionListener(e -> {
            // Swing 按下和拖动时已经更新了选区，等鼠标松开才处理会先显示终态再回跳。
            if (view == null && !(getModel() instanceof ComboBoxModel)) return;
            int first = Math.max(0, e.getFirstIndex()), last = e.getLastIndex();
            if (last < first) return;
            motion.selectionChanged(first, last);
            selected.clear(first, last + 1);
            for (int i = first, end = Math.min(last, getMaxSelectionIndex()); i <= end; i++)
                if (isSelectedIndex(i)) selected.set(i);
        });
    }

    // 只有个人歌单、历史和不同收藏分类切换需要记忆位置，搜索分页仍显式从头开始
    public void switchModel(ListModel<E> model, CustomScrollPane pane) {
        if (model == getModel()) {
            refreshDragEnabled();
            return;
        }
        pane.stopWheelScrolling();
        if (getModel().getSize() > 0) {
            Point top = pane.getViewport().getViewPosition();
            int first = locationToIndex(top);
            if (first >= 0) {
                Rectangle bounds = getCellBounds(first, first);
                positions.put(getModel(), new ViewState(first, top.y - bounds.y, getSelectedIndices(), getModel()));
            }
        }
        setModel(model);
        ViewState state = positions.get(model);
        if (state == null || !state.matches(model)) {
            pane.scrollToTop();
            return;
        }
        setSelectedIndices(state.selection);
        SwingUtilities.invokeLater(() -> {
            if (getModel() != model || !state.matches(model)) return;
            JViewport viewport = pane.getViewport();
            viewport.doLayout();
            Rectangle cell = getCellBounds(state.first, state.first);
            if (cell == null) return;
            int max = Math.max(0, getHeight() - viewport.getExtentSize().height);
            viewport.setViewPosition(new Point(0, Math.min(max, Math.max(0, cell.y + state.offset))));
        });
    }

    private static final class ViewState {
        final int first, offset;
        final int[] selection;
        final Object anchor;
        final Object[] selected;

        ViewState(int first, int offset, int[] selection, ListModel<?> model) {
            this.first = first;
            this.offset = offset;
            this.selection = selection;
            anchor = model.getElementAt(first);
            selected = new Object[selection.length];
            for (int i = 0; i < selection.length; i++) selected[i] = model.getElementAt(selection[i]);
        }

        boolean matches(ListModel<?> model) {
            if (first >= model.getSize() || model.getElementAt(first) != anchor) return false;
            for (int i = 0; i < selection.length; i++)
                if (selection[i] >= model.getSize() || model.getElementAt(selection[i]) != selected[i]) return false;
            return true;
        }
    }

    // 只允许可编辑模型显式开启列表内拖放
    public void enableReorder(BooleanSupplier allowed, Consumer<IntUnaryOperator> remap) {
        reorder = new ListItemTransferHandler<>(this, allowed, remap);
        setDropMode(DropMode.INSERT);
        setTransferHandler(reorder);
        setAutoscrolls(true);
        refreshDragEnabled();
    }

    public boolean moveSelectionTo(int drop) {
        return reorder != null && reorder.moveSelectionTo(drop);
    }

    public void refreshDragEnabled() {
        if (reorder != null && !GraphicsEnvironment.isHeadless()) setDragEnabled(reorder.enabled());
    }

    public void on(ListAction action, Runnable callback) {
        actions.put(action, callback);
    }

    // 右键命中未选项时切换，命中已选项时保持多选，空白处不沿用上一次选择。
    public boolean selectForPopup(Point point) {
        int index = indexAt(point);
        if (index < 0) return false;
        if (!isSelectedIndex(index)) setSelectedIndex(index);
        return isSelectedIndex(index);
    }

    // 快捷区与菜单共享业务动作，菜单自身的可用状态仍由弹出时决定
    public void bind(ListAction action, AbstractButton item, Runnable callback) {
        on(action, callback);
        UiCommand.bind(item, e -> callback.run());
    }

    public boolean supports(ListAction action) {
        return actions.containsKey(action);
    }

    public void setAvailableWhen(ListAction action, BooleanSupplier condition) {
        availability.put(action, condition);
    }

    public boolean canRun(ListAction action) {
        BooleanSupplier rule = availability.get(action);
        return !isSelectionEmpty() && supports(action) && (rule == null || rule.getAsBoolean());
    }

    public void runAction(ListAction action) {
        if (canRun(action)) actions.get(action).run();
    }

    public void setHorizontalCardLayout() {
        setLayoutOrientation(HORIZONTAL_WRAP);
        refreshMetrics();
    }

    public boolean isCompact() {
        return compact;
    }

    public void setCompact(boolean compact) {
        if (this.compact == compact) return;
        this.compact = compact;
        refreshMetrics(true);
        firePropertyChange("compact", !compact, compact);
    }

    // 缓存固定行高，避免 BasicListUI 为了测量遍历整个曲库
    public void refreshMetrics() {
        refreshMetrics(false);
    }

    private void refreshMetrics(boolean densityChanged) {
        if (view == null) return;
        Insets insets = getInsets();
        int width = Math.max(1, getWidth() - insets.left - insets.right - gridGutter());
        Dimension cell = view.metrics(this).measure(width, compact);
        setFixedCellWidth(cell.width);
        motion.resize(cell.height, densityChanged);
    }

    // 卡片高度随列宽变化。预留自动滚动条的宽度，避免它出现后内容刚好变矮又触发隐藏。
    private int gridGutter() {
        if (getLayoutOrientation() != HORIZONTAL_WRAP) return 0;
        JScrollPane pane = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, this);
        if (pane == null) return 0;
        JScrollBar bar = pane.getVerticalScrollBar();
        if (pane.getVerticalScrollBarPolicy() != ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED
                || bar == null || bar.isVisible()) return 0;
        return bar.getPreferredSize().width;
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
        boolean changed = getWidth() != width;
        super.setBounds(x, y, width, height);
        if (changed) refreshMetrics();
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return view != null || super.getScrollableTracksViewportWidth();
    }

    @Override
    public void setCellRenderer(ListCellRenderer<? super E> renderer) {
        ListCellView next = renderer instanceof ListCellView ? (ListCellView) renderer : null;
        if (motion != null && view != next) {
            motion.clear();
            selected.clear();
            if (next != null) for (int index : getSelectedIndices()) selected.set(index);
        }
        view = next;
        if (isDisplayable()) watchArtwork(view != null);
        super.setCellRenderer(renderer);
        if (next != null) UiAppearance.applyListTheme(this, ThemeManager.target());
        refreshMetrics();
    }

    // 仅真实单元格可响应操作，过滤末行余白和底栏留白
    public int indexAt(Point point) {
        if (!contains(point)) return -1;
        int index = locationToIndex(point);
        Rectangle bounds = index < 0 ? null : getCellBounds(index, index);
        return bounds != null && bounds.contains(point) ? index : -1;
    }

    private Point localPoint(int index, Point point) {
        Rectangle cell = getCellBounds(index, index);
        return new Point(point.x - cell.x, point.y - cell.y);
    }

    private ListAction hit(int index, Point point) {
        if (index < 0 || view == null) return null;
        return view.actionAt(this, index, getModel().getElementAt(index), point);
    }

    // 滚轮改变可见行时，即使鼠标没有移动也更新快捷区
    private void updatePointer(Point point) {
        int i = indexAt(point);
        Point p = i < 0 ? null : localPoint(i, point);
        motion.move(i, p);
        int cursor = hit(i, p) == null ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR;
        if (getCursor().getType() != cursor) setCursor(Cursor.getPredefinedCursor(cursor));
    }

    @Override
    protected void processMouseMotionEvent(MouseEvent e) {
        if (view != null && e.getID() == MouseEvent.MOUSE_MOVED) {
            if (viewport != null) viewportPointer = SwingUtilities.convertPoint(this, e.getPoint(), viewport);
            updatePointer(e.getPoint());
        }
        if (pressedAction == null && (view == null || pressedIndex >= 0 || e.getID() != MouseEvent.MOUSE_DRAGGED))
            super.processMouseMotionEvent(e);
    }

    // 热区单击、行双击及菜单互斥，Shift/Ctrl 交还 Swing 原生多选逻辑
    @Override
    protected void processMouseEvent(MouseEvent e) {
        if (!isEnabled()) return;
        if (view == null) {
            super.processMouseEvent(e);
            return;
        }
        int id = e.getID();
        if (id == MouseEvent.MOUSE_EXITED) {
            viewportPointer = null;
            motion.move(-1, null);
        }
        if (id == MouseEvent.MOUSE_PRESSED || id == MouseEvent.MOUSE_RELEASED || id == MouseEvent.MOUSE_CLICKED) {
            int i = indexAt(e.getPoint());
            boolean left = SwingUtilities.isLeftMouseButton(e);
            if (id == MouseEvent.MOUSE_PRESSED) {
                pressedIndex = i;
                pressedAction = null;
                if (i < 0 && left) clearSelection();
                if (i >= 0 && SwingUtilities.isRightMouseButton(e) && !isSelectedIndex(i)) setSelectedIndex(i);
                if (i >= 0 && left && !e.isControlDown() && !e.isShiftDown() && !e.isMetaDown()) {
                    pressedAction = hit(i, localPoint(i, e.getPoint()));
                    if (pressedAction != null) {
                        requestFocusInWindow();
                        return;
                    }
                }
            } else if (id == MouseEvent.MOUSE_RELEASED && pressedAction != null) {
                ListAction action = pressedAction;
                pressedAction = null;
                if (left && i >= 0 && i == pressedIndex && action == hit(i, localPoint(i, e.getPoint())) && e.getClickCount() == 1) {
                    if (action != ListAction.MORE || !isSelectedIndex(i)) setSelectedIndex(i);
                    if (action == ListAction.MORE) release(i, true, e.getPoint());
                    else if (action == ListAction.EXPAND) view.expand(this, i);
                    else runAction(action);
                }
                return;
            }
            if (i < 0) {
                // 仍让 BasicListUI 结束框选，避免 selectionModel 一直处于 adjusting 状态
                if (id == MouseEvent.MOUSE_RELEASED && getValueIsAdjusting())
                    getSelectionModel().setValueIsAdjusting(false);
                return;
            }
        }
        super.processMouseEvent(e);
    }

    // 键盘和更多按钮复用已有的双击与右键入口
    private void release(int i, boolean menu, Point point) {
        if (i < 0 || i >= getModel().getSize()) return;
        super.processMouseEvent(new MouseEvent(this, MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(), 0,
                point.x, point.y, menu ? 1 : 2, menu, menu ? MouseEvent.BUTTON3 : MouseEvent.BUTTON1));
    }

    @Override
    protected boolean processKeyBinding(KeyStroke key, KeyEvent e, int condition, boolean pressed) {
        if (view != null && pressed && condition == WHEN_FOCUSED && isEnabled()) {
            if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                clearSelection();
                return true;
            }
            if (e.getKeyCode() == KeyEvent.VK_Z && e.isControlDown() && reorder != null) return reorder.undo();
            if (e.getKeyCode() == KeyEvent.VK_ENTER && supports(ListAction.PLAY)) {
                runAction(ListAction.PLAY);
                return true;
            }
            boolean menu = e.getKeyCode() == KeyEvent.VK_CONTEXT_MENU || e.isShiftDown() && e.getKeyCode() == KeyEvent.VK_F10;
            if (menu || e.getKeyCode() == KeyEvent.VK_ENTER && !supports(ListAction.PLAY)) {
                int i = getSelectedIndex();
                if (i < 0) return false;
                Rectangle b = getCellBounds(i, i);
                release(i, menu, new Point(b.x + b.width / 2, b.y + b.height / 2));
                return true;
            }
        }
        return super.processKeyBinding(key, e, condition, pressed);
    }

    // 加载期间可能已排序、筛选或换页，只重绘当前视口中仍使用该封面的行。
    public void repaintVisibleRows(java.util.function.Predicate<Object> matches) {
        if (!isShowing() || getModel().getSize() == 0) return;
        Rectangle area = getVisibleRect();
        if (area.isEmpty()) return;
        int first = locationToIndex(area.getLocation());
        int last = locationToIndex(new Point(area.x + area.width - 1, area.y + area.height - 1));
        if (first < 0 || last < first) return;
        for (int i = first; i <= last; i++) {
            if (!matches.test(getModel().getElementAt(i))) continue;
            Rectangle cell = getCellBounds(i, i);
            if (cell != null && cell.intersects(area)) repaint(cell);
        }
    }

    public void animateToggle(int i, boolean on) {
        motion.toggle(i, on);
    }

    public float toggleProgress(int i, boolean on) {
        return motion.toggleProgress(i, on);
    }

    public float hover(int i) {
        return motion.hover(i);
    }

    public Point pointer(int i) {
        return motion.pointer(i);
    }

    public float selection(int i, boolean on) {
        return motion.selection(i, on);
    }

    public float focus(int i, boolean on) {
        return motion.focus(i, on);
    }

    boolean wasSelected(int i) {
        return selected.get(i);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(GraphicsUtil.text(g));
        if (view == null || getModel().getSize() != 0 || ThemeManager.displayed() == null) return;
        Graphics2D canvas = GraphicsUtil.text(g.create());
        canvas.setFont(Fonts.NORMAL_TINY);
        canvas.setColor(ThemeManager.target().text);
        canvas.setComposite(AlphaComposite.SrcOver.derive(.6f));
        String hint = I18n.getText("library.emptyHint");
        canvas.drawString(hint, (getWidth() - canvas.getFontMetrics().stringWidth(hint)) / 2,
                Math.max(Fonts.FONT_SIZE, (getHeight() - bottomClearance) / 2));
        canvas.dispose();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        viewport = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, this);
        if (viewport != null) viewport.addChangeListener(viewportListener);
        if (view != null) {
            view.modelChanged();
            watchArtwork(true);
        }
    }

    @Override
    public void removeNotify() {
        watchArtwork(false);
        if (viewport != null) viewport.removeChangeListener(viewportListener);
        viewport = null;
        viewportPointer = null;
        motion.clear();
        super.removeNotify();
    }

    // 在最后一项后留出可滚过浮层的空间
    private void watchArtwork(boolean watch) {
        if (watch) {
            if (ARTWORK_LISTS.add(this) && ARTWORK_LISTS.size() == 1) ArtworkUpdates.subscribe(ARTWORK_LISTENER);
        } else if (ARTWORK_LISTS.remove(this) && ARTWORK_LISTS.isEmpty()) {
            ArtworkUpdates.unsubscribe(ARTWORK_LISTENER);
        }
    }

    public void setBottomClearance(int clearance) {
        if (bottomClearance == clearance) return;
        bottomClearance = clearance;
        Border border = getBorder();
        if (border != null && border == clearanceBorder) border = clearanceBorder.getOutsideBorder();
        clearanceBorder = new CompoundBorder(border, new EmptyBorder(0, 0, clearance, 0));
        setBorder(clearanceBorder);
        refreshMetrics();
    }

    @Override
    public boolean contains(int x, int y) {
        return y < getHeight() - bottomClearance && super.contains(x, y);
    }

    @Override
    public void setModel(ListModel<E> model) {
        if (getModel() == model) return;
        pressedAction = null;
        pressedIndex = -1;
        if (motion != null) {
            motion.clear();
            selected.clear();
        }
        if (reorder != null) reorder.reset();
        if (view != null) view.modelChanged();
        super.setModel(model);
        refreshDragEnabled();
        refreshMetrics();
    }

    @Override
    public void setFixedCellWidth(int width) {
        if (getFixedCellWidth() != width) super.setFixedCellWidth(width);
    }
}
