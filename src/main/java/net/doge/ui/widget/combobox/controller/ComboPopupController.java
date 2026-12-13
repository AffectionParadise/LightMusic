package net.doge.ui.widget.combobox.controller;

import net.doge.infra.image.ScaleUtil;
import net.doge.ui.widget.combobox.ComboPopupTrigger;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.popup.CustomComboPopup;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

// 主体与箭头共用一个 Swing 调用监听器。弹层只在可见时跟踪跨窗口的鼠标与键盘。
public final class ComboPopupController extends MouseAdapter implements AWTEventListener, KeyEventDispatcher {
    private enum State {CLOSED, OPEN_PENDING, OPENING, OPEN_HOVER, OPEN_PINNED, CLOSE_PENDING, CLOSING}

    private final CustomComboBox<?> combo;
    private final CustomComboPopup popup;
    private final Timer delay = new Timer(0, e -> timeout());
    private final HierarchyBoundsAdapter bounds = new HierarchyBoundsAdapter() {
        @Override
        public void ancestorMoved(HierarchyEvent e) {
            cancel();
        }
    };
    private State state = State.CLOSED;
    private boolean pinned, reversible, dragging, hoverBlocked;
    private Window owner;
    private Point last;

    public ComboPopupController(CustomComboBox<?> combo, CustomComboPopup popup) {
        this.combo = combo;
        this.popup = popup;
        delay.setRepeats(false);
    }

    boolean isPinned() {
        return pinned;
    }

    // 主体与箭头互相穿越不重启等待，也不允许按住鼠标拖过时打开菜单。
    @Override
    public void mouseEntered(MouseEvent e) {
        if (!combo.isEnabled()) return;
        combo.transitionHighlightBg(true);
        if (state != State.CLOSED || hoverBlocked || combo.getPopupTrigger() != ComboPopupTrigger.HOVER_AND_CLICK
                || (e.getModifiersEx() & (InputEvent.BUTTON1_DOWN_MASK | InputEvent.BUTTON2_DOWN_MASK
                | InputEvent.BUTTON3_DOWN_MASK)) != 0 || combo.getItemCount() == 0) return;
        int wait = ComboPopupCoordinator.hoverDelay(combo);
        if (wait < 0) return;
        state = State.OPEN_PENDING;
        schedule(wait);
    }

    @Override
    public void mouseExited(MouseEvent e) {
        if (combo.contains(SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), combo))) return;
        hoverBlocked = false;
        if (state == State.OPEN_PENDING) cancel();
        if (state == State.CLOSED) combo.transitionHighlightBg(false);
    }

    // 首次点击立即固定，已悬停展开时只改变交互模式，第二次点击才收起。
    @Override
    public void mousePressed(MouseEvent e) {
        if (!combo.isEnabled() || !SwingUtilities.isLeftMouseButton(e)) return;
        if (combo.isEditable()) combo.getEditor().getEditorComponent().requestFocusInWindow();
        else if (combo.isRequestFocusEnabled()) combo.requestFocusInWindow();
        if (pinned && state != State.CLOSING) close(false);
        else openPinned();
    }

    // 键盘与点击优先于尚未到期的悬停计时。
    public void openPinned() {
        delay.stop();
        if (popup.isVisible()) pin();
        else {
            state = State.CLOSED;
            combo.showPopup();
        }
    }

    // 保持按下拖选时的预览，避免开启 Swing 默认的独立滚动计时器。
    @Override
    public void mouseDragged(MouseEvent e) {
        if (popup.isShowing())
            popup.preview(SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), popup.getList()));
    }

    // 兼容按住主体后拖到目标选项并松开的操作。
    @Override
    public void mouseReleased(MouseEvent e) {
        if (popup.isShowing() && SwingUtilities.isLeftMouseButton(e))
            choose(SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), popup.getList()));
    }

    private void schedule(int ms) {
        delay.setInitialDelay(ms);
        delay.restart();
    }

    // 到期后再次检查鼠标实际位置，覆盖离开程序窗口后收不到移动事件的情况。
    private void timeout() {
        if (state == State.OPEN_PENDING) {
            Window window = SwingUtilities.getWindowAncestor(combo);
            if (window != null && window.isActive() && combo.isShowing() && combo.isEnabled()
                    && combo.getPopupTrigger() == ComboPopupTrigger.HOVER_AND_CLICK
                    && combo.getMousePosition(true) != null && ComboPopupCoordinator.hoverDelay(combo) >= 0)
                combo.showPopup();
            if (state == State.OPEN_PENDING) cancel();
        } else if (state == State.CLOSE_PENDING && popup.isShowing()) {
            PointerInfo pointer = MouseInfo.getPointerInfo();
            if (pointer != null && safe(pointer.getLocation())) schedule(100);
            else close(true);
        }
    }

    // 直接由快捷键或程序打开的菜单与点击固定一致。
    public void opened() {
        delay.stop();
        pinned = state != State.OPEN_PENDING;
        state = State.OPENING;
        owner = SwingUtilities.getWindowAncestor(combo);
        combo.addHierarchyBoundsListener(bounds);
        Toolkit.getDefaultToolkit().addAWTEventListener(this, AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK
                | AWTEvent.MOUSE_WHEEL_EVENT_MASK | AWTEvent.WINDOW_EVENT_MASK | AWTEvent.WINDOW_FOCUS_EVENT_MASK);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(this);
        combo.transitionHighlightBg(true);
        popup.animate(true);
    }

    // 原生取消、外部点击和组件卸载都经过此处，保证无残留计时器和全局监听器。
    public void closed() {
        delay.stop();
        combo.removeHierarchyBoundsListener(bounds);
        Toolkit.getDefaultToolkit().removeAWTEventListener(this);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(this);
        owner = null;
        last = null;
        state = State.CLOSED;
        pinned = dragging = reversible = false;
        // Esc 或点击关闭后，主体和箭头之间的移动不算重新进入。
        hoverBlocked = combo.isEnabled() && combo.isShowing() && combo.getMousePosition(true) != null;
        combo.transitionHighlightBg(hoverBlocked);
    }

    // 切页、禁用、失焦或滚动父容器时直接关闭，避免悬浮在旧位置。
    public void cancel() {
        delay.stop();
        hoverBlocked = false;
        if (popup.isVisible()) combo.hidePopup();
        else state = State.CLOSED;
    }

    private void pin() {
        delay.stop();
        pinned = true;
        if (state == State.CLOSING) {
            state = State.OPENING;
            popup.animate(true);
        } else state = State.OPEN_PINNED;
    }

    private void close(boolean allowReturn) {
        delay.stop();
        reversible = allowReturn;
        state = State.CLOSING;
        popup.animate(false);
    }

    public void animationFinished(boolean open) {
        if (!open) cancel();
        else if (state == State.OPENING) state = pinned ? State.OPEN_PINNED : State.OPEN_HOVER;
    }

    // 阴影、滚动条及向上展开的弹层都按屏幕坐标参与判断。
    private boolean safe(Point p) {
        return near(combo, p) || near(popup, p);
    }

    private static boolean near(Component c, Point p) {
        Point origin = c.getLocationOnScreen();
        int margin = ScaleUtil.scale(7);
        return p.x >= origin.x - margin && p.x < origin.x + c.getWidth() + margin
                && p.y >= origin.y - margin && p.y < origin.y + c.getHeight() + margin;
    }

    // 斜向进入偏移的菜单时给予额外容错时间。
    static boolean approaching(Point previous, Point current, Rectangle menu) {
        if (previous == null) return false;
        int x = Math.max(menu.x, Math.min(previous.x, menu.x + menu.width));
        int y = Math.max(menu.y, Math.min(previous.y, menu.y + menu.height));
        return current.distanceSq(x, y) < previous.distanceSq(x, y);
    }

    // 接收重量级窗口中各子组件的进入、离开事件，拖动滚动条时暂停自动收起。
    @Override
    public void eventDispatched(AWTEvent event) {
        if (event instanceof WindowEvent) {
            if (event.getSource() == owner && (event.getID() == WindowEvent.WINDOW_DEACTIVATED
                    || event.getID() == WindowEvent.WINDOW_LOST_FOCUS)) cancel();
            return;
        }
        if (!(event instanceof MouseEvent) || !popup.isShowing() || !combo.isShowing()) return;
        MouseEvent mouse = (MouseEvent) event;
        Component source = mouse.getComponent();
        int id = mouse.getID();
        boolean inMenu = SwingUtilities.isDescendingFrom(source, popup);
        boolean inCombo = SwingUtilities.isDescendingFrom(source, combo);
        if (id == MouseEvent.MOUSE_WHEEL) {
            if (!inMenu) cancel();
            return;
        }
        if (id == MouseEvent.MOUSE_PRESSED) {
            if (!inMenu && !inCombo) {
                cancel();
                return;
            }
            dragging = inMenu;
        } else if (id == MouseEvent.MOUSE_RELEASED) dragging = false;
        if (pinned || state == State.CLOSING && !reversible) return;
        Point p = mouse.getLocationOnScreen();
        boolean inside = (inMenu || inCombo) && id != MouseEvent.MOUSE_EXITED
                && (id != MouseEvent.MOUSE_RELEASED || source.contains(mouse.getPoint()));
        if (dragging || inside || state == State.CLOSING && safe(p)) {
            delay.stop();
            if (state == State.CLOSING) {
                state = State.OPENING;
                popup.animate(true);
            } else if (state == State.CLOSE_PENDING) state = State.OPEN_HOVER;
        } else if (state != State.CLOSE_PENDING && state != State.CLOSING) {
            state = State.CLOSE_PENDING;
            Rectangle menu = new Rectangle(popup.getLocationOnScreen(), popup.getSize());
            schedule(approaching(last, p, menu) ? 400 : 280);
        }
        last = p;
    }

    // 空白处和不可用项不会提交，只有明确确认后才触发业务监听器。
    public void choose(Point point) {
        JList<?> list = popup.getList();
        int index = list.locationToIndex(point);
        if (index >= 0 && list.getVisibleRect().contains(point) && list.getCellBounds(index, index).contains(point))
            commit(index);
    }

    private void commit(int index) {
        if (state == State.CLOSING || !combo.isItemEnabled(index)) return;
        if (combo.isEditable() && index == combo.getSelectedIndex()) combo.getEditor().setItem(combo.getItemAt(index));
        combo.setSelectedIndex(index);
        if (popup.isVisible()) close(false);
    }

    // 方向键只移动弹层中的临时选区，回车提交，Esc 放弃且不修改模型。
    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getID() != KeyEvent.KEY_PRESSED || !popup.isShowing() || e.isConsumed()) return false;
        int key = e.getKeyCode();
        if (key == KeyEvent.VK_ESCAPE) {
            combo.firePopupMenuCanceled();
            cancel();
            return true;
        }
        if (!pinned && !combo.isFocusOwner() && e.getComponent() instanceof javax.swing.text.JTextComponent) {
            cancel();
            return false;
        }
        if (state == State.CLOSING && !reversible) return false;
        JList<?> list = popup.getList();
        if (key == KeyEvent.VK_F4 || e.isAltDown() && (key == KeyEvent.VK_UP || key == KeyEvent.VK_DOWN)) {
            cancel();
            return true;
        }
        if (e.isAltDown() || e.isControlDown() || e.isMetaDown()) return false;
        if (key == KeyEvent.VK_ENTER || key == KeyEvent.VK_SPACE && !combo.isEditable()) {
            if (state == State.CLOSING) pin();
            commit(list.getSelectedIndex());
            return true;
        }
        int target, step, current = list.getSelectedIndex(), last = combo.getItemCount() - 1;
        switch (key) {
            case KeyEvent.VK_UP:
                step = -1;
                target = current < 0 ? last : current - 1;
                break;
            case KeyEvent.VK_DOWN:
                step = 1;
                target = current + 1;
                break;
            case KeyEvent.VK_HOME:
                step = 1;
                target = 0;
                break;
            case KeyEvent.VK_END:
                step = -1;
                target = last;
                break;
            case KeyEvent.VK_PAGE_UP:
                step = -1;
                target = Math.max(0, current - combo.getMaximumRowCount());
                break;
            case KeyEvent.VK_PAGE_DOWN:
                step = 1;
                target = Math.min(last, current + combo.getMaximumRowCount());
                break;
            default:
                return false;
        }
        while (target >= 0 && target <= last && !combo.isItemEnabled(target)) target += step;
        if (target >= 0 && target <= last) navigate(target);
        return true;
    }

    // 键盘导航固定弹层，避免选择过程中鼠标轻微移出导致关闭。
    public void navigate(int target) {
        pin();
        JList<?> list = popup.getList();
        list.ensureIndexIsVisible(target);
        list.setSelectedIndex(target);
        popup.highlight(target);
    }
}
