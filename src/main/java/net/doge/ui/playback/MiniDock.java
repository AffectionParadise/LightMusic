package net.doge.ui.playback;

import net.doge.ui.core.SwingUtil;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.ThemeManager;
import net.doge.util.core.math.MathUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

import static net.doge.infra.image.ScaleUtil.scale;
import static net.doge.ui.playback.MiniPlacement.*;

// 保留展开坐标，收起仅裁剪当前显示器内的窗口，避免越过相邻屏幕。
final class MiniDock extends MouseAdapter {
    private final MiniDialog dialog;
    private final MainFrame frame;
    private final Timer hide = new Timer(500, e -> hideIfIdle());
    private final Timer expand = new Timer(80, e -> slide(false));
    private final Timer motion = new Timer(16, e -> advance());
    private final Timer resize = new Timer(120, e -> commitSize());
    private Point press, origin;
    private boolean dragging, resizing, keyboard;
    private final KeyEventDispatcher navigation = this::trackKeyboard;

    private int initialWidth;
    private long started;
    private float progress, start, target;
    private Rectangle work;

    MiniDock(MiniDialog dialog, MainFrame frame) {
        this.dialog = dialog;
        this.frame = frame;
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(navigation);
        hide.setRepeats(false);
        expand.setRepeats(false);
        resize.setRepeats(false);
        dialog.addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                ensureVisible();
                slide(false);
            }

            @Override
            public void windowLostFocus(WindowEvent e) {
                keyboard = false;
                hide.restart();
            }
        });
        dialog.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                ensureVisible();
                hide.restart();
            }
        });
    }

    // 仅通过键盘导航获得的焦点阻止收起，避免点击进度条后永久停留。
    private boolean trackKeyboard(KeyEvent e) {
        if (e.getID() == KeyEvent.KEY_PRESSED && e.getKeyCode() == KeyEvent.VK_TAB
                && e.getComponent() != null && SwingUtilities.getWindowAncestor(e.getComponent()) == dialog) {
            keyboard = true;
            slide(false);
        }
        return false;
    }

    boolean keyboardActive() {
        return keyboard;
    }

    void attach(Component component) {
        component.addMouseListener(this);
        component.addMouseMotionListener(this);
    }

    void place() {
        Rectangle rect = new Rectangle(frame.miniX, frame.miniY, dialog.getWidth(), dialog.getHeight());
        work = screen(rect);
        if (!rect.intersects(work)) {
            rect.x = work.x + (work.width - rect.width) / 2;
            rect.y = work.y + (work.height - rect.height) / 2;
        }
        remember(locate(work, rect, frame.miniEdge, frame.miniPosition));
        progress = target = 0;
        motion.stop();
        apply();
    }

    void ensureVisible() {
        Rectangle expanded = new Rectangle(frame.miniX, frame.miniY, dialog.getWidth(), dialog.getHeight());
        if (!screen(expanded).equals(work)) place();
    }

    private void remember(Point location) {
        frame.miniX = location.x;
        frame.miniY = location.y;
    }

    private void commitSize() {
        dialog.updateBgImg();
        place();
    }

    @Override
    public void mousePressed(MouseEvent e) {
        keyboard = false;
        if (!SwingUtilities.isLeftMouseButton(e)) return;
        hide.stop();
        expand.stop();
        slide(false);
        press = e.getLocationOnScreen();
        origin = new Point(frame.miniX, frame.miniY);
        initialWidth = dialog.getWidth();
        resizing = press.x >= origin.x + initialWidth - scale(8);
        dragging = false;
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        boolean edge = e.getXOnScreen() >= dialog.getX() + dialog.getWidth() - scale(8);
        e.getComponent().setCursor(Cursor.getPredefinedCursor(edge ? Cursor.E_RESIZE_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        if (press == null) return;
        Point at = e.getLocationOnScreen();
        int dx = at.x - press.x, dy = at.y - press.y;
        if (!dragging && Math.hypot(dx, dy) < scale(5)) return;
        dragging = true;
        frame.miniEdge = FREE;
        motion.stop();
        progress = target = 0;
        if (resizing) {
            frame.miniWidth = MathUtil.clamp(Math.round((initialWidth + dx) / net.doge.infra.image.ScaleUtil.SCALE), 340, 640);
            dialog.resizePlayer();
            resize.restart();
        } else {
            for (GraphicsDevice device : GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) {
                GraphicsConfiguration config = device.getDefaultConfiguration();
                if (config.getBounds().contains(at)) work = SwingUtil.usableBounds(config);
            }
            Rectangle bounds = new Rectangle(origin.x + dx, origin.y + dy, dialog.getWidth(), dialog.getHeight());
            remember(locate(work, bounds, FREE, 0));
            apply();
        }
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (press == null) return;
        press = null;
        if (dragging) {
            Rectangle bounds = dialog.getBounds();
            frame.miniEdge = nearest(work, bounds);
            frame.miniPosition = fraction(work, bounds, frame.miniEdge);
            place();
            if (resizing) {
                resize.stop();
                dialog.updateBgImg();
            }
        } else if (e.getClickCount() == 2 && !resizing) {
            dialog.restoreMainWindow();
            frame.showMiniPlaybackPage();
            return;
        }
        dragging = resizing = false;
        hide.restart();
    }

    @Override
    public void mouseEntered(MouseEvent e) {
        hide.stop();
        keyboard = false;
        if (target != 0) expand.restart();
    }

    @Override
    public void mouseExited(MouseEvent e) {
        if (dialog.getMousePosition(true) != null) return;
        expand.stop();
        hide.restart();
    }

    void changed() {
        if (frame.miniHide) hide.restart();
        else slide(false);
    }

    private void hideIfIdle() {
        if (!dialog.isShowing() || !frame.miniHide || frame.miniEdge == FREE || press != null) return;
        if (dialog.getMousePosition(true) != null) return;
        if (dialog.busy()) {
            hide.restart();
            return;
        }
        slide(true);
    }

    private void slide(boolean close) {
        float to = close ? 1 : 0;
        if (target == to) return;
        start = progress;
        target = to;
        started = System.nanoTime();
        if (ThemeManager.reduceMotion) {
            motion.stop();
            progress = target;
            apply();
        } else motion.restart();
    }

    private void advance() {
        float t = Math.min(1, (System.nanoTime() - started) / 180_000_000f);
        progress = start + (target - start) * t * t * (3 - 2 * t);
        if (t == 1) motion.stop();
        apply();
    }

    private void apply() {
        int w = dialog.getWidth(), h = dialog.getHeight();
        int x = 0, y = 0;
        int edge = frame.miniEdge;
        if (edge == LEFT || edge == RIGHT) x = Math.round((w - scale(10)) * progress) * (edge == LEFT ? -1 : 1);
        if (edge == TOP || edge == BOTTOM) y = Math.round((h - scale(10)) * progress) * (edge == TOP ? -1 : 1);
        if (dialog.getGraphicsConfiguration().getDevice().isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSPARENT)) {
            int arc = Math.min(scale(36), Math.min(w - Math.abs(x), h - Math.abs(y)));
            dialog.setShape(new RoundRectangle2D.Double(Math.max(0, -x), Math.max(0, -y),
                    w - Math.abs(x), h - Math.abs(y), arc, arc));
        }
        dialog.setLocation(frame.miniX + x, frame.miniY + y);
        dialog.updateHandle(progress == 1, edge);
    }

    void stop() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(navigation);
        hide.stop();
        expand.stop();
        resize.stop();
        motion.stop();
    }
}
