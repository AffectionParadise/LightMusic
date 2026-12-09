package net.doge.ui.widget.menu;

import lombok.Getter;
import net.doge.constant.core.ui.Colors;
import net.doge.ui.MainFrame;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.menu.ui.CustomPopupMenuUI;
import net.doge.util.ui.ColorUtil;
import net.doge.util.ui.GraphicsUtil;
import net.doge.util.ui.ScaleUtil;
import net.doge.util.ui.SwingUtil;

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

    private final MainFrame f;

    // 最大阴影透明度
    private final int TOP_OPACITY = Math.min(100, ScaleUtil.scale(30));
    // 阴影大小像素
    private final int pixels = ScaleUtil.scale(10);

    public CustomPopupMenu(MainFrame f) {
        this.f = f;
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

    // 向上弹出
    public void showAbove(Component invoker, int x, int y) {
        show(invoker, x, y - getPreferredSize().height);
    }

    @Override
    public void setVisible(boolean b) {
        if (b && !isVisible()) fadeIn();
        super.setVisible(b);
        f.currPopup = b ? this : null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2d = GraphicsUtil.setup(g);
        int w = getWidth(), h = getHeight();
        g2d.setColor(f.globalPanel.getBgDominantColor());
        GraphicsUtil.srcOver(g2d, extendedOpacity);
        int arc = ScaleUtil.scale(10);
        g2d.fillRoundRect(pixels, pixels, w - 2 * pixels, h - 2 * pixels, arc, arc);
        // 画边框阴影
        int step = TOP_OPACITY / pixels;
        for (int i = 0; i < pixels; i++) {
            g2d.setColor(ColorUtil.deriveAlpha(Colors.BLACK, step * i));
            g2d.drawRoundRect(i, i, w - i * 2, h - i * 2, arc, arc);
        }
    }

    @Override
    public void addSeparator() {
        add(new CustomSeparator());
    }
}
