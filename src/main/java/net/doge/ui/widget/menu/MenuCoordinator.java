package net.doge.ui.widget.menu;

import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.*;
import java.awt.event.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Arrays;

// 每条菜单链只监听一次鼠标路径，切换根菜单或销毁窗口时解除监听。
final class MenuCoordinator implements AWTEventListener, KeyEventDispatcher {
    private final CustomPopupMenu root;
    private final Timer leave = new Timer(260, e -> expire());
    private final MenuSelectionManager manager = MenuSelectionManager.defaultManager();
    private JMenuItem pending;
    private JMenu trigger;
    private Point origin;
    private Window owner;
    private ListTarget target;
    private long deadline;
    private final ComponentAdapter moved = new ComponentAdapter() {
        @Override
        public void componentMoved(ComponentEvent e) {
            dismiss();
        }

        @Override
        public void componentResized(ComponentEvent e) {
            dismiss();
        }

        @Override
        public void componentHidden(ComponentEvent e) {
            dismiss();
        }
    };

    MenuCoordinator(CustomPopupMenu menu) {
        root = menu;
        leave.setRepeats(false);
    }

    // 点击触发的菜单由 Swing 管理焦点和外部点击，补充失焦、窗口变更和子菜单的移动容错。
    void install() {
        Component invoker = root.getInvoker();
        owner = invoker != null && invoker != root ? SwingUtilities.getWindowAncestor(invoker) : null;
        if (invoker instanceof JList) target = new ListTarget((JList<?>) invoker);
        if (owner != null) owner.addComponentListener(moved);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(this);
        Toolkit.getDefaultToolkit().addAWTEventListener(this, AWTEvent.MOUSE_EVENT_MASK
                | AWTEvent.MOUSE_MOTION_EVENT_MASK | AWTEvent.WINDOW_FOCUS_EVENT_MASK | AWTEvent.KEY_EVENT_MASK);
    }

    void uninstall() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(this);
        Toolkit.getDefaultToolkit().removeAWTEventListener(this);
        if (owner != null) owner.removeComponentListener(moved);
        if (target != null) target.detach();
        target = null;
        owner = null;
        cancel();
    }

    // 只在菜单打开期间跟踪触发列表，换页、排序或替换选中对象时使旧操作失效。
    private final class ListTarget implements ListSelectionListener, ListDataListener, PropertyChangeListener {
        private final JList<?> list;
        private final ListModel<?> model;
        private final int[] indices;
        private final Object[] values;

        ListTarget(JList<?> list) {
            this.list = list;
            model = list.getModel();
            indices = list.getSelectedIndices();
            values = list.getSelectedValuesList().toArray();
            list.addListSelectionListener(this);
            list.addPropertyChangeListener("model", this);
            list.addPropertyChangeListener("selectionModel", this);
            model.addListDataListener(this);
        }

        void detach() {
            list.removeListSelectionListener(this);
            list.removePropertyChangeListener("model", this);
            list.removePropertyChangeListener("selectionModel", this);
            model.removeListDataListener(this);
        }

        // 异步补充封面和时长可能触发 contentsChanged，同一条资源仍可继续操作。
        private void verify() {
            if (!SwingUtilities.isEventDispatchThread()) {
                SwingUtilities.invokeLater(this::verify);
                return;
            }
            if (target != this) return;
            if (model != list.getModel() || indices.length != values.length || !Arrays.equals(indices, list.getSelectedIndices())) {
                dismiss();
                return;
            }
            for (int i = 0; i < indices.length; i++) {
                if (indices[i] >= model.getSize() || model.getElementAt(indices[i]) != values[i]) {
                    dismiss();
                    return;
                }
            }
        }

        @Override
        public void propertyChange(PropertyChangeEvent e) {
            verify();
        }

        @Override
        public void valueChanged(ListSelectionEvent e) {
            verify();
        }

        @Override
        public void contentsChanged(ListDataEvent e) {
            verify();
        }

        @Override
        public void intervalAdded(ListDataEvent e) {
            verify();
        }

        @Override
        public void intervalRemoved(ListDataEvent e) {
            verify();
        }
    }

    // 保留 Swing 的方向键和逐级取消，补齐首尾定位及开关的空格切换。
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getID() != KeyEvent.KEY_PRESSED || event.isConsumed() || event.getModifiersEx() != 0) return false;
        cancel();
        MenuElement[] path = manager.getSelectedPath();
        if (path.length == 0 || path[0] != root) return false;
        if (event.getComponent() instanceof javax.swing.text.JTextComponent
                && SwingUtilities.getAncestorOfClass(JPopupMenu.class, event.getComponent()) != null) return false;
        int key = event.getKeyCode();
        if (key == KeyEvent.VK_SPACE && path[path.length - 1] instanceof CustomCheckBoxMenuItem) {
            ((CustomCheckBoxMenuItem) path[path.length - 1]).doClick(0);
            return true;
        }
        if (key != KeyEvent.VK_HOME && key != KeyEvent.VK_END) return false;
        int index = path.length - 1;
        while (index > 0 && !(path[index] instanceof JPopupMenu)) index--;
        JPopupMenu popup = (JPopupMenu) path[index];
        int size = popup.getComponentCount();
        for (int i = 0; i < size; i++) {
            Component item = popup.getComponent(key == KeyEvent.VK_HOME ? i : size - 1 - i);
            if (!(item instanceof JMenuItem) || !item.isEnabled() || !item.isVisible()) continue;
            MenuElement[] selected = Arrays.copyOf(path, index + 2);
            selected[index + 1] = (JMenuItem) item;
            manager.setSelectedPath(selected);
            return true;
        }
        return false;
    }

    private void dismiss() {
        if (root.isVisible()) root.setVisible(false);
    }

    private void cancel() {
        leave.stop();
        pending = null;
        origin = null;
        trigger = null;
    }

    // 用屏幕坐标计算左右对称的安全三角区，允许少量横向抖动。
    static boolean approaching(Point from, Point to, Rectangle child, int margin) {
        int edge = child.getCenterX() >= from.x ? child.x + margin : child.x + child.width - margin;
        int dx = edge - from.x;
        if (dx == 0 || Math.abs(edge - to.x) > Math.abs(dx) + margin) return false;
        double t = (to.x - from.x) / (double) dx;
        if (t <= 0 || t > 1) return false;
        double top = from.y + (child.y - from.y) * t;
        double bottom = from.y + (child.y + child.height - from.y) * t;
        return to.y >= top - margin && to.y <= bottom + margin;
    }

    // 进入相邻菜单项时，在原生 UI 修改选择路径之前判断是否应暂缓切换。
    static boolean defer(JMenuItem item, MouseEvent event) {
        if (event.getID() != MouseEvent.MOUSE_ENTERED || !item.isShowing()) return false;
        MenuElement[] path = MenuSelectionManager.defaultManager().getSelectedPath();
        if (path.length < 3 || !(path[0] instanceof CustomPopupMenu)) return false;
        MenuCoordinator coordinator = ((CustomPopupMenu) path[0]).coordinator();
        for (int i = 1; i < path.length - 1; i++) {
            if (!(path[i] instanceof JMenu) || !(path[i + 1] instanceof JPopupMenu)) continue;
            JMenu parent = (JMenu) path[i];
            if (parent == item || parent.getParent() != item.getParent()) continue;
            JPopupMenu popup = (JPopupMenu) path[i + 1];
            if (!popup.isShowing()) return false;
            Point from = coordinator.origin;
            if (from == null || parent != coordinator.trigger) from = center(parent);
            if (!approaching(from, event.getLocationOnScreen(), bounds(popup), ScaleUtil.scale(9))) {
                coordinator.cancel();
                return false;
            }
            coordinator.schedule(parent, item, 400);
            return true;
        }
        return false;
    }

    private static Rectangle bounds(Component c) {
        return new Rectangle(c.getLocationOnScreen(), c.getSize());
    }

    private static Point center(Component c) {
        Rectangle b = bounds(c);
        return new Point((int) b.getCenterX(), (int) b.getCenterY());
    }

    // 同一次离开不会因不断收到移动事件而无限延长等待时间。
    private void schedule(JMenu parent, JMenuItem item, int delay) {
        if (trigger != parent || !leave.isRunning() || pending == null && item != null)
            deadline = System.nanoTime() + delay * 1_000_000L;
        trigger = parent;
        pending = item;
        leave.setInitialDelay(Math.max(1, (int) ((deadline - System.nanoTime()) / 1_000_000L)));
        leave.restart();
    }

    private void expire() {
        JMenuItem next = pending;
        JMenu parent = trigger;
        cancel();
        if (parent == null || !parent.isShowing() || !parent.isPopupMenuVisible()) return;
        MenuElement[] path = manager.getSelectedPath();
        for (int i = 1; i < path.length; i++) {
            if (path[i] != parent) continue;
            if (next != null && next.isEnabled() && next.isShowing() && next.getMousePosition() != null) {
                // 右键菜单没有 JMenuBar，JDK 8 的 JMenu.doClick 会一直向上查找菜单栏。
                // 保留当前父级路径，一次切换到相邻菜单项及其弹层。
                JPopupMenu child = next instanceof JMenu ? ((JMenu) next).getPopupMenu() : null;
                MenuElement[] selected = Arrays.copyOf(path, i + (child == null ? 1 : 2));
                selected[i] = next;
                if (child != null) selected[i + 1] = child;
                manager.setSelectedPath(selected);
            } else manager.setSelectedPath(Arrays.copyOf(path, i));
            return;
        }
    }

    @Override
    public void eventDispatched(AWTEvent event) {
        if (event instanceof WindowEvent) {
            WindowEvent focus = (WindowEvent) event;
            if (focus.getID() == WindowEvent.WINDOW_LOST_FOCUS && owns(focus.getWindow())
                    && !owns(focus.getOppositeWindow())) dismiss();
            return;
        }
        if (event instanceof KeyEvent || event.getID() == MouseEvent.MOUSE_PRESSED) {
            cancel();
            return;
        }
        if (!(event instanceof MouseEvent)) return;
        MouseEvent mouse = (MouseEvent) event;
        int id = mouse.getID();
        if (id != MouseEvent.MOUSE_MOVED && id != MouseEvent.MOUSE_EXITED && id != MouseEvent.MOUSE_ENTERED) return;
        MenuElement[] path = manager.getSelectedPath();
        if (path.length == 0 || path[0] != root) return;
        Point point = mouse.getLocationOnScreen();
        for (int i = path.length - 2; i >= 1; i--) {
            if (!(path[i] instanceof JMenu) || !(path[i + 1] instanceof JPopupMenu)) continue;
            JMenu parent = (JMenu) path[i];
            JPopupMenu child = (JPopupMenu) path[i + 1];
            if (!parent.isShowing() || !child.isShowing()) continue;
            if (bounds(parent).contains(point) || bounds(child).contains(point)) {
                cancel();
                trigger = parent;
                if (bounds(parent).contains(point)) origin = point;
                return;
            }
            if (!leave.isRunning()) schedule(parent, null, 260);
            if (pending != null && id == MouseEvent.MOUSE_MOVED && origin != null
                    && !approaching(origin, point, bounds(child), ScaleUtil.scale(9))) expire();
            return;
        }
        cancel();
    }

    // 搜索框可能在第二层独立窗口中，焦点在主窗、父菜单与任一子菜单间转移都属于内部操作。
    private boolean owns(Window window) {
        if (window == null) return false;
        if (window == owner) return true;
        MenuElement[] path = manager.getSelectedPath();
        if (path.length == 0 || path[0] != root) return false;
        for (MenuElement element : path) {
            if (element instanceof JPopupMenu && SwingUtilities.getWindowAncestor(element.getComponent()) == window)
                return true;
        }
        return false;
    }
}
