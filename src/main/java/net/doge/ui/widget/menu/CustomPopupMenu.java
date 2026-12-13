package net.doge.ui.widget.menu;

import lombok.Getter;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.UiAppearance;
import net.doge.ui.core.PopupPlacement;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.theme.Colors;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.PopupHost;
import net.doge.ui.widget.menu.ui.CustomPopupMenuUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseEvent;

/**
 * @author Doge
 * @description 自定义弹出菜单
 * @date 2020/12/13
 */
public class CustomPopupMenu extends JPopupMenu implements ExtendedOpacitySupported {
    @Getter
    private float extendedOpacity = 1f;
    private final MenuCoordinator coordinator = new MenuCoordinator(this);

    private final PopupHost host;
    private boolean dismissedByTrigger;
    private MouseEvent dismissal;

    // 最大阴影透明度
    private static final int TOP_OPACITY = Math.min(100, ScaleUtil.scale(30));
    // 阴影大小像素
    private static final int SHADOW = ScaleUtil.scale(10);

    public CustomPopupMenu(PopupHost host) {
        this.host = host;
        UiAppearance.track(this);
        style(this, false);
    }

    // 共享菜单表面尺寸，保留各入口原有的轻量弹出策略。
    static void style(JPopupMenu popup, boolean lightweight) {
        popup.setOpaque(false);
        popup.setLightWeightPopupEnabled(lightweight);
        int padding = SHADOW + ScaleUtil.scale(6);
        popup.setBorder(new EmptyBorder(padding, padding, padding, padding));
    }

    MenuCoordinator coordinator() {
        return coordinator;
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
        setUI(new CustomPopupMenuUI());
    }

    // 同一组关联操作共享子菜单外观、悬停延迟及键盘导航。
    public CustomSubMenu group(String key, String icon, CustomMenuItem... items) {
        CustomSubMenu group = new CustomSubMenu(net.doge.i18n.I18n.getText(key), icon);
        for (CustomMenuItem item : items) group.add(item);
        add(group);
        return group;
    }

    // 普通点击和右键都使用按钮位置作为菜单的锚点
    public void bindToButton(AbstractButton button) {
        button.setComponentPopupMenu(this);
        button.addActionListener(e -> {
            if (isVisible() && getInvoker() == button) setVisible(false);
            else if (!dismissedByTrigger) show(button, 0, 0);
            dismissedByTrigger = false;
        });
        // Swing 可能在按钮收到按下事件之前就取消弹层，下一次独立按下仍允许正常打开。
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dismissedByTrigger = e == dismissal;
                dismissal = null;
            }
        });
    }

    // 动态隐藏操作后折叠首尾和连续分隔线。
    private void prepareGroups() {
        CustomSeparator pending = null;
        boolean content = false;
        for (Component child : getComponents()) {
            if (child instanceof CustomSeparator) {
                child.setVisible(false);
                if (content) pending = (CustomSeparator) child;
            } else if (child.isVisible()) {
                if (pending != null) pending.setVisible(true);
                pending = null;
                content = true;
            }
        }
    }

    @Override
    public void show(Component invoker, int x, int y) {
        if (invoker == null || !invoker.isShowing()) return;
        if (isVisible() && getInvoker() != invoker) setVisible(false);
        prepareGroups();
        Point location;
        if (invoker instanceof AbstractButton) {
            location = PopupPlacement.forButton(invoker, CustomPopupMenuUI.sizeAt(this, invoker.getLocationOnScreen()));
        } else {
            Point anchor = new Point(x, y);
            SwingUtilities.convertPointToScreen(anchor, invoker);
            location = PopupPlacement.atPoint(anchor, CustomPopupMenuUI.sizeAt(this, anchor), PopupPlacement.screenArea(invoker, anchor), false);
        }
        SwingUtilities.convertPointFromScreen(location, invoker);
        super.show(invoker, location.x, location.y);
    }

    // 托盘菜单没有窗口内的触发组件，直接使用托盘图标的屏幕坐标
    public void showAtScreenPoint(Point anchor) {
        Point location = PopupPlacement.atPoint(anchor, CustomPopupMenuUI.sizeAt(this, anchor), PopupPlacement.screenArea(null, anchor), true);
        setLocation(location);
        setInvoker(this);
        setVisible(true);
    }

    @Override
    public void setVisible(boolean b) {
        if (isVisible() == b) return;
        if (!b) {
            coordinator.uninstall();
            AWTEvent input = EventQueue.getCurrentEvent();
            if (input instanceof MouseEvent && input.getID() == MouseEvent.MOUSE_PRESSED
                    && input.getSource() == getInvoker()) {
                dismissal = (MouseEvent) input;
                dismissedByTrigger = true;
            }
        }
        super.setVisible(b);
        if (isVisible() != b) return;
        if (b) coordinator.install();
        if (host != null) host.popupVisibilityChanged(this, b);
    }

    @Override
    protected void paintComponent(Graphics g) {
        paintSurface(g, this, extendedOpacity);
    }

    // JMenu 自带的弹出层也使用主题背景和同一套阴影。
    public static void paintSurface(Graphics g, JComponent menu, float opacity) {
        Graphics2D g2d = GraphicsUtil.setup(g.create());
        if (CustomPopupMenuUI.scrollable(menu)) {
            CustomPopupMenuUI.paintSelection(g2d, menu);
            g2d.dispose();
            return;
        }
        int w = menu.getWidth(), h = menu.getHeight();
        g2d.setColor(ThemeManager.colors().elevated);
        GraphicsUtil.srcOver(g2d, opacity);
        int arc = ScaleUtil.scale(12);
        g2d.fillRoundRect(SHADOW, SHADOW, w - 2 * SHADOW, h - 2 * SHADOW, arc, arc);
        // 画边框阴影
        int step = TOP_OPACITY / SHADOW;
        for (int i = 0; i < SHADOW; i++) {
            g2d.setColor(ColorUtil.deriveAlpha(Colors.BLACK, step * i));
            g2d.drawRoundRect(i, i, w - i * 2, h - i * 2, arc, arc);
        }
        g2d.setColor(ThemeManager.colors().border);
        g2d.drawRoundRect(SHADOW, SHADOW, w - 2 * SHADOW - 1, h - 2 * SHADOW - 1, arc, arc);
        CustomPopupMenuUI.paintSelection(g2d, menu);
        g2d.dispose();
    }

    @Override
    public void addSeparator() {
        add(new CustomSeparator());
    }
}
