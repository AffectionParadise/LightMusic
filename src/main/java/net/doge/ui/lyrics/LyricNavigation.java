package net.doge.ui.lyrics;

import net.doge.lyrics.Statement;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.scrollpane.scrollbar.CustomScrollBar;
import net.doge.ui.widget.scrollpane.viewport.CustomViewport;
import net.doge.util.media.DurationUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.event.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;

import static net.doge.infra.image.ScaleUtil.scale;

// 手动阅读只中止视口跟随，播放时钟和高亮继续更新。
public final class LyricNavigation {
    private final LyricList<Statement> list;
    private final CustomScrollPane pane;
    private final BooleanSupplier timed;
    private final Timer idle;
    private boolean browsing, dragging;
    private int dragY;

    public LyricNavigation(LyricList<Statement> list, CustomScrollPane pane, BooleanSupplier timed,
                           DoubleSupplier offset, BooleanSupplier menuOpen, Runnable locate,
                           Consumer<MouseEvent> popup, Runnable copy) {
        this.list = list;
        this.pane = pane;
        this.timed = timed;
        CustomScrollBar bar = pane.getVBar();
        idle = new Timer(5000, e -> {
            if (dragging || bar.getValueIsAdjusting() || menuOpen.getAsBoolean()) ((Timer) e.getSource()).restart();
            else resume();
        });
        idle.setRepeats(false);
        list.setFocusable(true);
        list.setDragEnabled(false);
        list.setAutoscrolls(false);
        list.setNavigation(stmt -> timed.getAsBoolean() && stmt.notEmpty()
                ? DurationUtil.format(Math.max(0, stmt.getTime() - offset.getAsDouble())) : "", this::resume);
        CustomViewport viewport = (CustomViewport) pane.getViewport();
        viewport.setEdgeFaded(true);
        viewport.setReadableArea(() -> browsing ? null : list.activeBounds());
        pane.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int pad = pane.getHeight() / 2 + scale(20);
                list.setBorder(new EmptyBorder(pad, 0, pad, 0));
                if (!browsing && timed.getAsBoolean()) list.updateActiveIndex();
            }
        });
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                list.requestFocusInWindow();
                dragY = e.getYOnScreen();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                int delta = dragY - e.getYOnScreen();
                if (!dragging && Math.abs(delta) < scale(3)) return;
                if (!dragging) {
                    dragging = true;
                    pane.stopWheelScrolling();
                    browse();
                    idle.stop();
                }
                dragY = e.getYOnScreen();
                pane.setVBarValue(pane.getVBarValue() + delta);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (dragging) {
                    dragging = false;
                    browse();
                    return;
                }
                int index = list.indexAt(e.getPoint());
                if (index < 0 || index >= list.getModel().getSize()) return;
                list.setSelectedIndex(index);
                if (list.getSelectedValue().getPlainLyric().trim().isEmpty()) return;
                if (SwingUtilities.isRightMouseButton(e)) popup.accept(e);
                else if (SwingUtilities.isLeftMouseButton(e) && timed.getAsBoolean()
                        && (e.getClickCount() == 2 || list.hitTimestamp(e.getPoint()) && e.getClickCount() == 1)) {
                    locate.run();
                }
            }
        };
        list.addMouseListener(mouse);
        list.addMouseMotionListener(mouse);
        pane.addMouseWheelListener(e -> {
            if (!dragging) browse();
        });
        bar.addAdjustmentListener(e -> {
            if (e.getValueIsAdjusting()) browse();
        });
        bar.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                bar.setActive(true);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                bar.setActive(browsing || bar.getValueIsAdjusting());
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                browse();
            }
        });
        bind(KeyEvent.VK_PAGE_UP, 0, () -> page(-1));
        bind(KeyEvent.VK_PAGE_DOWN, 0, () -> page(1));
        bind(KeyEvent.VK_HOME, 0, this::resume);
        bind(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK, copy);
        bind(KeyEvent.VK_ENTER, 0, () -> {
            if (timed.getAsBoolean() && list.getSelectedValue() != null) locate.run();
        });
        list.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !list.isShowing()) reset();
        });
    }

    private void bind(int key, int modifiers, Runnable run) {
        list.registerKeyboardAction(e -> run.run(), KeyStroke.getKeyStroke(key, modifiers), JComponent.WHEN_FOCUSED);
    }

    private void page(int direction) {
        browse();
        pane.stopWheelScrolling();
        pane.setVBarValue(pane.getVBarValue() + direction * pane.getViewport().getHeight() * 4 / 5);
    }

    public void setFollowDelay(int seconds) {
        if (idle.getInitialDelay() == seconds * 1000) return;
        idle.stop();
        idle.setInitialDelay(seconds * 1000);
        if (browsing && seconds > 0) idle.restart();
    }

    private void browse() {
        if (!browsing) list.snapToTargets();
        browsing = true;
        pane.setVBarActive(true);
        list.showFollow(timed.getAsBoolean());
        if (idle.getInitialDelay() > 0) idle.restart();
    }

    // 切歌、拖动定位和隐藏时一并撤销待执行的旧动画。
    public void reset() {
        idle.stop();
        pane.stopWheelScrolling();
        browsing = dragging = false;
        list.showFollow(false);
        pane.setVBarActive(false);
    }

    private void resume() {
        reset();
        if (timed.getAsBoolean()) list.updateActiveIndex();
    }

    // 让行位移和字号过渡从同一帧开始，手动浏览期间仍然暂停跟随。
    public void advance() {
        if (!browsing && timed.getAsBoolean()) list.updateActiveIndex();
    }
}
