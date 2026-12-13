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

/**
 * @author Doge
 * @description 自定义弹出菜单
 * @date 2020/12/13
 */
public class CustomPopupMenu extends JPopupMenu implements ExtendedOpacitySupported {
    @Getter
    private float extendedOpacity = 1f;
    private Timer fadingInTimer;

    private final PopupHost host;

    // 最大阴影透明度
    private static final int TOP_OPACITY = Math.min(100, ScaleUtil.scale(30));
    // 阴影大小像素
    private static final int SHADOW = ScaleUtil.scale(10);

    public CustomPopupMenu(PopupHost host) {
        this.host = host;
        UiAppearance.track(this);
        init();
    }

    // 共享菜单表面尺寸，保留各入口原有的轻量弹出策略。
    static void style(JPopupMenu popup, boolean lightweight) {
        popup.setOpaque(false);
        popup.setLightWeightPopupEnabled(lightweight);
        popup.setBorder(new EmptyBorder(SHADOW, SHADOW, SHADOW, SHADOW));
    }

    private void init() {
        style(this, false);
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

    // 普通点击和右键都使用按钮位置作为菜单的锚点
    public void bindToButton(AbstractButton button) {
        button.setComponentPopupMenu(this);
        button.addActionListener(e -> show(button, 0, 0));
    }

    @Override
    public void show(Component invoker, int x, int y) {
        if (invoker == null || !invoker.isShowing()) return;
        Dimension size = getPreferredSize();
        Point location;
        if (invoker instanceof AbstractButton) {
            location = PopupPlacement.forButton(invoker, size);
        } else {
            Point anchor = new Point(x, y);
            SwingUtilities.convertPointToScreen(anchor, invoker);
            location = PopupPlacement.atPoint(anchor, size, PopupPlacement.screenArea(invoker, anchor), false);
        }
        SwingUtilities.convertPointFromScreen(location, invoker);
        super.show(invoker, location.x, location.y);
    }

    // 托盘菜单没有窗口内的触发组件，直接使用托盘图标的屏幕坐标
    public void showAtScreenPoint(Point anchor) {
        Point location = PopupPlacement.atPoint(anchor, getPreferredSize(), PopupPlacement.screenArea(null, anchor), true);
        setLocation(location);
        setInvoker(this);
        setVisible(true);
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
        if (host != null) host.popupVisibilityChanged(this, b);
    }

    @Override
    protected void paintComponent(Graphics g) {
        paintSurface(g, this, extendedOpacity);
    }

    // JMenu 自带的弹出层也使用主题背景和同一套阴影。
    static void paintSurface(Graphics g, JComponent menu, float opacity) {
        Graphics2D g2d = GraphicsUtil.setup(g.create());
        int w = menu.getWidth(), h = menu.getHeight();
        g2d.setColor(ThemeManager.colors().elevated);
        GraphicsUtil.srcOver(g2d, opacity);
        int arc = ScaleUtil.scale(10);
        g2d.fillRoundRect(SHADOW, SHADOW, w - 2 * SHADOW, h - 2 * SHADOW, arc, arc);
        // 画边框阴影
        int step = TOP_OPACITY / SHADOW;
        for (int i = 0; i < SHADOW; i++) {
            g2d.setColor(ColorUtil.deriveAlpha(Colors.BLACK, step * i));
            g2d.drawRoundRect(i, i, w - i * 2, h - i * 2, arc, arc);
        }
        g2d.dispose();
    }

    @Override
    public void addSeparator() {
        add(new CustomSeparator());
    }
}
