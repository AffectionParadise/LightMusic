package net.doge.ui.widget.combobox.popup;

import lombok.Getter;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.PopupPlacement;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.theme.Colors;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.PopupHost;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.controller.ComboPopupController;
import net.doge.ui.widget.combobox.controller.ComboPopupCoordinator;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.menu.ui.CustomPopupMenuUI;
import net.doge.ui.widget.scrollpane.CustomScrollPane;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboPopup;
import java.awt.*;
import java.awt.event.*;

public class CustomComboPopup extends BasicComboPopup implements ExtendedOpacitySupported {
    @Getter
    private float extendedOpacity = 1f;
    private final ComboPopupAnimation animation = new ComboPopupAnimation(this);
    @Getter
    private final ComboPopupController controller;
    private boolean resizePending, above;

    private final PopupHost host;

    // 最大阴影透明度
    private final int TOP_OPACITY = Math.min(100, ScaleUtil.scale(30));
    // 阴影大小像素
    private final int pixels = ScaleUtil.scale(10);

    public CustomComboPopup(CustomComboBox comboBox, PopupHost host) {
        super(comboBox);
        this.host = host;
        controller = new ComboPopupController(comboBox, this);
        setOpaque(false);
        // 重量级弹出，刷新时不会带动主界面重绘
        setLightWeightPopupEnabled(false);
        // 阴影边框
        int inset = pixels + ScaleUtil.scale(6);
        setBorder(new EmptyBorder(inset, inset, inset, inset));
        scroller.getViewport().addChangeListener(e -> {
            if (!isShowing() || scroller.getVerticalScrollBar().getValueIsAdjusting()) return;
            Point p = list.getMousePosition();
            if (p != null) preview(p);
        });
    }

    // Swing 会自动将同一个监听器安装到主体和箭头，避免默认处理器再次切换可见性。
    @Override
    protected MouseListener createMouseListener() {
        return controller;
    }

    @Override
    protected MouseMotionListener createMouseMotionListener() {
        return controller;
    }

    @Override
    protected MouseListener createListMouseListener() {
        return new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                preview(e.getPoint());
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) controller.choose(e.getPoint());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                highlight(-1);
            }
        };
    }

    @Override
    protected MouseMotionListener createListMouseMotionListener() {
        return new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                preview(e.getPoint());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                preview(e.getPoint());
            }
        };
    }

    // 鼠标预览只改变列表游标，业务模型在确认时才更新。
    public void preview(Point p) {
        int index = list.locationToIndex(p);
        if (((CustomComboBox<?>) comboBox).isItemEnabled(index) && list.getCellBounds(index, index).contains(p)) {
            if (list.getSelectedIndex() != index) list.setSelectedIndex(index);
            highlight(index);
        } else highlight(-1);
    }

    public void highlight(int index) {
        animation.highlight(index);
    }

    public void animate(boolean open) {
        animation.run(open);
    }

    public float getProgress() {
        return animation.progress();
    }

    @Override
    protected JList createList() {
        return new CustomList<Object>(comboBox.getModel()) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = GraphicsUtil.setup(graphics.create());
                try {
                    animation.paintHighlight(g, getWidth());
                } finally {
                    g.dispose();
                }
                super.paintComponent(graphics);
            }

            @Override
            protected void processMouseEvent(MouseEvent e) {
                if (e.getID() == MouseEvent.MOUSE_PRESSED &&
                        !((CustomComboBox<?>) comboBox).isItemEnabled(locationToIndex(e.getPoint()))) return;
                // 下拉列表里的快捷键加单击按普通单击处理，避免清空已选项
                int shortcutMask = getToolkit().getMenuShortcutKeyMask() == InputEvent.META_MASK
                        ? InputEvent.META_DOWN_MASK : InputEvent.CTRL_DOWN_MASK;
                int modifiers = e.getModifiersEx();
                if (SwingUtilities.isLeftMouseButton(e) && (modifiers & shortcutMask) != 0) {
                    e = new MouseEvent(this, e.getID(), e.getWhen(), modifiers & ~shortcutMask,
                            e.getX(), e.getY(), e.getXOnScreen(), e.getYOnScreen(),
                            e.getClickCount(), e.isPopupTrigger(), e.getButton());
                }
                super.processMouseEvent(e);
            }
        };
    }

    @Override
    protected JScrollPane createScroller() {
        return new CustomScrollPane(list);
    }

    // 计算整个弹层的位置，再把可用尺寸交给下拉列表的滚动区域
    @Override
    protected Rectangle computePopupBounds(int x, int y, int width, int height) {
        Insets insets = getInsets();
        int horizontal = insets.left + insets.right, vertical = insets.top + insets.bottom;
        int scrollbar = comboBox.getItemCount() > comboBox.getMaximumRowCount()
                ? scroller.getVerticalScrollBar().getPreferredSize().width : 0;
        int desiredWidth = Math.max(width + horizontal, list.getPreferredSize().width + horizontal + scrollbar);
        Rectangle bounds = PopupPlacement.forDropdown(comboBox, new Dimension(desiredWidth, height + vertical));
        Point location = bounds.getLocation();
        SwingUtilities.convertPointFromScreen(location, comboBox);
        above = location.y < 0;
        return new Rectangle(location.x, location.y, Math.max(1, bounds.width - horizontal), Math.max(1, bounds.height - vertical));
    }

    // 合并模型批量更新，已展开的菜单在下一轮布局中跟随新项目调整
    public void scheduleResize() {
        if (resizePending || !isVisible()) return;
        resizePending = true;
        SwingUtilities.invokeLater(() -> {
            resizePending = false;
            if (!isVisible() || !comboBox.isShowing()) return;
            if (comboBox.getItemCount() == 0) {
                controller.cancel();
                return;
            }
            highlight(-1);
            Insets insets = getInsets();
            Rectangle bounds = computePopupBounds(0, comboBox.getHeight(),
                    comboBox.getWidth() - insets.left - insets.right,
                    getPopupHeightForRowCount(comboBox.getMaximumRowCount()));
            Dimension size = bounds.getSize();
            scroller.setMinimumSize(size);
            scroller.setPreferredSize(size);
            scroller.setMaximumSize(size);
            list.revalidate();
            list.repaint();
            Point location = bounds.getLocation();
            SwingUtilities.convertPointToScreen(location, comboBox);
            setLocation(location.x, location.y);
            pack();
        });
    }

    @Override
    public void setExtendedOpacity(float extendedOpacity) {
        this.extendedOpacity = extendedOpacity;
        repaint();
    }

    @Override
    public void setTreeExtendedOpacity(float extendedOpacity) {
        SwingUtil.setTreeExtendedOpacity(this, extendedOpacity);
    }

    @Override
    public void updateUI() {
        // 与 PopupMenu 沿用同一套 UI
        setUI(new CustomPopupMenuUI());
    }

    @Override
    public void show() {
        if (!comboBox.isShowing() || !comboBox.isEnabled() || comboBox.getItemCount() == 0 || isVisible()) return;
        ComboPopupCoordinator.beforeOpen(this);
        super.show();
    }

    @Override
    public void setVisible(boolean visible) {
        if (isVisible() == visible) return;
        super.setVisible(visible);
        if (isVisible() != visible) return;
        if (visible) controller.opened();
        else {
            animation.reset();
            controller.closed();
        }
        comboBox.repaint();
        if (host != null) host.popupVisibilityChanged(this, visible);
    }

    @Override
    public void uninstallingUI() {
        controller.cancel();
        super.uninstallingUI();
    }

    @Override
    protected boolean isPaintingOrigin() {
        return getProgress() < 1 || super.isPaintingOrigin();
    }

    // 只平移弹层内容，不移动原生窗口和点击区域，普通显示时走 Swing 直接绘制。
    @Override
    public void paint(Graphics graphics) {
        animation.paint(graphics, above, super::paint);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2d = GraphicsUtil.setup(g.create());
        int w = getWidth(), h = getHeight();
        g2d.setColor(ThemeManager.colors().elevated);
        GraphicsUtil.srcOver(g2d, extendedOpacity);
        int arc = ScaleUtil.scale(12);
        g2d.fillRoundRect(pixels, pixels, w - 2 * pixels, h - 2 * pixels, arc, arc);
        // 画边框阴影
        int step = TOP_OPACITY / pixels;
        for (int i = 0; i < pixels; i++) {
            g2d.setColor(ColorUtil.deriveAlpha(Colors.BLACK, step * i));
            g2d.drawRoundRect(i, i, w - i * 2, h - i * 2, arc, arc);
        }
        g2d.dispose();
    }
}
