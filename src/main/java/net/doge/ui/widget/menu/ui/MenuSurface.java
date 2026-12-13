package net.doge.ui.widget.menu.ui;

import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.PopupPlacement;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.menu.CustomPopupMenu;
import net.doge.ui.widget.popup.PopupMotion;

import javax.swing.*;
import javax.swing.event.ChangeListener;
import java.awt.*;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;

// 保留 Swing 原有的轻量或重量弹层，关闭时仅留下不可操作的画面。
final class MenuSurface extends JComponent {
    private final JPopupMenu menu;
    private final Popup delegate;
    private final int dx, dy;
    private final PopupMotion motion = new PopupMotion(this::repaint, open -> {
        if (!open) release();
    });
    private final ChangeListener selection = e -> updateSelection();
    private final java.awt.event.MouseWheelListener scroll = this::scroll;
    private JMenuItem active;
    private BufferedImage snapshot;
    private int offset;
    private boolean released, pending, scrolling;

    MenuSurface(JPopupMenu menu, Popup delegate, int x, int y) {
        this.menu = menu;
        this.delegate = delegate;
        Component invoker = menu.getInvoker();
        Dimension preferred = menu.getPreferredSize();
        Dimension size = limitedSize(menu, preferred, new Point(x, y));
        Point anchor = invoker != null && invoker.isShowing() ? invoker.getLocationOnScreen() : new Point(x, y);
        boolean side = invoker instanceof JMenu || invoker instanceof AbstractButton &&
                (x >= anchor.x + invoker.getWidth() || x + size.width <= anchor.x);
        dx = side ? (x < anchor.x ? 1 : -1) : 0;
        dy = side ? 0 : (y < anchor.y ? 1 : -1);
        setOpaque(false);
        setPreferredSize(size);
        Container parent = menu.getParent();
        parent.remove(menu);
        add(menu);
        parent.add(this, BorderLayout.CENTER);
        parent.setSize(size);
        setSize(size);
        doLayout();
    }

    // 长菜单通过滚轮和键盘浏览，保留菜单子项与 Swing 选择路径的直接父子关系。
    static Dimension limitedSize(JPopupMenu menu, Dimension preferred, Point point) {
        Rectangle screen = PopupPlacement.screenArea(menu.getInvoker(), point);
        boolean commands = menu.getComponentCount() > 0 && menu.getComponent(0) instanceof JMenuItem;
        int width = commands ? Math.max(ScaleUtil.scale(168), Math.min(preferred.width, ScaleUtil.scale(360))) : preferred.width;
        int height = commands || menu.getInvoker() instanceof JMenu ? Math.round(screen.height * .7f) : screen.height;
        return new Dimension(Math.min(width, screen.width), Math.min(preferred.height, height));
    }

    @Override
    public void doLayout() {
        if (menu.getParent() != this) return;
        int height = Math.max(getHeight(), menu.getPreferredSize().height);
        offset = Math.max(0, Math.min(offset, height - getHeight()));
        menu.setBounds(0, -offset, getWidth(), height);
    }

    // 面板内已有滚动容器时由内部控件优先处理。
    private void scroll(MouseWheelEvent e) {
        if (e.isConsumed() || menu.getHeight() <= getHeight()) return;
        Point pointer = SwingUtilities.convertPoint(menu, e.getPoint(), this);
        offset += Math.round(e.getPreciseWheelRotation() * ScaleUtil.scale(64));
        doLayout();
        // 父菜单滚动后只保留当前鼠标下的行，不能让子菜单停留在旧坐标。
        Component row = menu.getComponentAt(pointer.x, pointer.y + offset);
        MenuSelectionManager manager = MenuSelectionManager.defaultManager();
        MenuElement[] path = manager.getSelectedPath();
        for (int i = 0; i < path.length; i++) {
            if (path[i] != menu) continue;
            boolean selectable = row instanceof JMenuItem && row.isEnabled();
            MenuElement[] selected = Arrays.copyOf(path, i + (selectable ? 2 : 1));
            if (selectable) selected[i + 1] = (JMenuItem) row;
            scrolling = true;
            try {
                manager.setSelectedPath(selected);
            } finally {
                scrolling = false;
            }
            break;
        }
        repaint();
        e.consume();
    }

    // 让键盘定位的菜单项始终完整可见。
    private void updateSelection() {
        if (released || snapshot != null) return;
        for (MenuElement element : MenuSelectionManager.defaultManager().getSelectedPath()) {
            Component child = element.getComponent();
            if (child.getParent() != menu || !(child instanceof JMenuItem) || !child.isEnabled()) continue;
            if (!scrolling && menu.getHeight() > getHeight()) {
                int margin = menu.getInsets().top;
                int top = child.getY() - margin, bottom = child.getY() + child.getHeight() + margin;
                if (top < offset || bottom > offset + getHeight()) {
                    offset = top < offset ? top : bottom - getHeight();
                    doLayout();
                }
            }
            Rectangle row = child.getBounds();
            row.grow(-ScaleUtil.scale(2), -ScaleUtil.scale(1));
            motion.highlight(row, !scrolling && sameGroup(active, child));
            active = (JMenuItem) child;
            repaint();
            return;
        }
        // Swing 从一行切到下一行会先清空旧行，合并同一轮事件避免丢失位移动画。
        if (!pending && active != null) {
            pending = true;
            SwingUtilities.invokeLater(() -> {
                pending = false;
                if (active != null && !active.isArmed() && !(active instanceof JMenu && active.isSelected())) {
                    active = null;
                    motion.highlight(null, false);
                }
            });
        }
    }

    private boolean sameGroup(Component previous, Component next) {
        if (previous == null || previous.getParent() != menu) return false;
        int a = menu.getComponentZOrder(previous), b = menu.getComponentZOrder(next);
        for (int i = Math.min(a, b) + 1; i < Math.max(a, b); i++)
            if (menu.getComponent(i) instanceof JSeparator) return false;
        return true;
    }

    // 背景层绘制后、子组件绘制前绘制悬停块。
    void paintSelection(Graphics2D g) {
        motion.paintHighlight(g, active != null && active.getModel().isPressed());
    }

    @Override
    protected boolean isPaintingOrigin() {
        return motion.progress() < 1 || menu.getHeight() > getHeight();
    }

    @Override
    public void paint(Graphics g) {
        motion.paint(g, getWidth(), getHeight(), dx, dy, this::paintContent);
    }

    private void paintContent(Graphics g) {
        if (snapshot != null) g.drawImage(snapshot, 0, 0, null);
        else {
            if (menu.getHeight() <= getHeight()) {
                super.paint(g);
                return;
            }
            // 固定长菜单的圆角、阴影和滚动指示，仅让内容在内边距内移动。
            CustomPopupMenu.paintSurface(g, this, 1f);
            Graphics contents = g.create();
            Insets padding = menu.getInsets();
            contents.clipRect(0, padding.top, getWidth(), getHeight() - padding.top - padding.bottom);
            super.paint(contents);
            contents.dispose();
            int inset = ScaleUtil.scale(12);
            int track = Math.max(1, getHeight() - inset * 2);
            int length = Math.max(ScaleUtil.scale(14), Math.round(track * (getHeight() / (float) menu.getHeight())));
            int y = Math.round((track - length) * (offset / (float) (menu.getHeight() - getHeight())));
            int thickness = ScaleUtil.scale(3);
            g.setColor(ThemeManager.colors().scroll);
            g.fillRoundRect(getWidth() - inset - thickness, inset + y, thickness, length, thickness, thickness);
        }
    }

    // 重新定位或重新打包时沿用旧的动画进度。
    void open(MenuSurface last) {
        if (last != null) {
            offset = last.offset;
            doLayout();
            motion.resume(last.motion);
            last.release();
        }
        MenuSelectionManager.defaultManager().addChangeListener(selection);
        menu.addMouseWheelListener(scroll);
        motion.run(true);
        delegate.show();
        updateSelection();
    }

    // 立即解除事件绑定，避免收起阶段占用菜单选择路径或再次触发操作。
    void close() {
        MenuSelectionManager.defaultManager().removeChangeListener(selection);
        menu.removeMouseWheelListener(scroll);
        if (!ThemeManager.reduceMotion && motion.progress() > 0 && isShowing() && getWidth() > 0 && getHeight() > 0) {
            BufferedImage frame = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g = frame.createGraphics();
            try {
                GraphicsUtil.prepareTextLayer(g);
                paintContent(g);
            } finally {
                g.dispose();
            }
            snapshot = frame;
        }
        remove(menu);
        if (snapshot == null) release();
        else motion.run(false);
    }

    @Override
    public boolean contains(int x, int y) {
        if (snapshot != null || !super.contains(x, y)) return false;
        if (menu.getHeight() <= getHeight()) return true;
        Insets padding = menu.getInsets();
        return y >= padding.top && y < getHeight() - padding.bottom;
    }

    private void release() {
        if (released) return;
        released = true;
        motion.reset();
        snapshot = null;
        delegate.hide();
    }

    boolean closing() {
        return snapshot != null && !released;
    }
}
