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
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.menu.ui.CustomPopupMenuUI;
import net.doge.ui.widget.scrollpane.CustomScrollPane;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboPopup;
import java.awt.*;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;

public class CustomComboPopup extends BasicComboPopup implements ExtendedOpacitySupported {
    @Getter
    private float extendedOpacity = 1f;
    private Timer fadingInTimer;
    private boolean resizePending;

    private final PopupHost host;

    // 最大阴影透明度
    private final int TOP_OPACITY = Math.min(100, ScaleUtil.scale(30));
    // 阴影大小像素
    private final int pixels = ScaleUtil.scale(10);

    public CustomComboPopup(CustomComboBox comboBox, PopupHost host) {
        super(comboBox);
        this.host = host;
        init();
    }

    private void init() {
        setOpaque(false);
        // 重量级弹出，刷新时不会带动主界面重绘
        setLightWeightPopupEnabled(false);
        // 阴影边框
        setBorder(new EmptyBorder(pixels, pixels, pixels, pixels));

        fadingInTimer = new Timer(10, e -> {
            // 淡入
            float opacity = Math.min(1f, extendedOpacity + 0.1f);
            setTreeExtendedOpacity(opacity);
            if (opacity >= 1f) {
                // 淡入动画完成后恢复透明度
                setTreeExtendedOpacity(1f);
                fadingInTimer.stop();
            }
        });
    }

    // 淡入
    private void fadeIn() {
        setTreeExtendedOpacity(0f);
        if (fadingInTimer.isRunning()) return;
        fadingInTimer.start();
    }

    @Override
    protected JList createList() {
        return new CustomList<Object>(comboBox.getModel()) {
            @Override
            protected void processMouseEvent(MouseEvent e) {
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
        int desiredWidth = Math.max(width + horizontal, comboBox.getPreferredSize().width);
        Rectangle bounds = PopupPlacement.forDropdown(comboBox, new Dimension(desiredWidth, height + vertical));
        Point location = bounds.getLocation();
        SwingUtilities.convertPointFromScreen(location, comboBox);
        return new Rectangle(location.x, location.y, Math.max(1, bounds.width - horizontal), Math.max(1, bounds.height - vertical));
    }

    // 合并模型批量更新，已展开的菜单在下一轮布局中跟随新项目调整
    public void scheduleResize() {
        if (resizePending || !isVisible()) return;
        resizePending = true;
        SwingUtilities.invokeLater(() -> {
            resizePending = false;
            if (!isVisible() || !comboBox.isShowing()) return;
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
    public void setVisible(boolean b) {
        boolean changed = isVisible() != b;
        if (changed && b) {
            if (ThemeManager.reduceMotion) setTreeExtendedOpacity(1f);
            else fadeIn();
        } else if (!b && fadingInTimer != null) fadingInTimer.stop();
        super.setVisible(b);
        if (!changed) return;
        if (comboBox instanceof CustomComboBox) ((CustomComboBox<?>) comboBox).transitionHighlightBg(b);
        comboBox.repaint();
        if (host != null) host.popupVisibilityChanged(this, b);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2d = GraphicsUtil.setup(g.create());
        int w = getWidth(), h = getHeight();
        g2d.setColor(ThemeManager.colors().elevated);
        GraphicsUtil.srcOver(g2d, extendedOpacity);
        int arc = ScaleUtil.scale(8);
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
