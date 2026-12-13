package net.doge.ui.widget.tooltip;

import net.doge.ui.typography.SwingText;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.Colors;
import net.doge.ui.typography.Fonts;
import net.doge.util.core.text.HtmlUtil;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class CustomToolTip extends JToolTip {
    // 最大阴影透明度
    private final int TOP_OPACITY = Math.min(100, ScaleUtil.scale(30));
    // 阴影大小像素
    private final int pixels = ScaleUtil.scale(5);
    private int maxTextWidth = ScaleUtil.scale(420);
    private String lastText;
    private Font lastFont;
    private int lastWidth;

    // 滑条靠近窗口边缘时按可用空间换行，给边框和文字内边距留出余量。
    public void fitToWidth(int width) {
        Insets insets = getInsets();
        maxTextWidth = Math.max(1, Math.min(ScaleUtil.scale(420), width - insets.left - insets.right - ScaleUtil.scale(12)));
    }

    // 标签、菜单和开关沿用按钮的透明提示样式。
    public static CustomToolTip forComponent(JComponent owner) {
        CustomToolTip tip = new CustomToolTip();
        tip.setComponent(owner);
        return tip;
    }

    public CustomToolTip() {
        init();
    }

    private void init() {
        net.doge.ui.UiAppearance.track(this);
        setOpaque(false);
        setFont(Fonts.NORMAL_TINY);
        setForeground(ThemeManager.colors().text);
        // 阴影边框
        setBorder(new EmptyBorder(pixels, pixels, pixels, pixels));
    }

    // 在所属窗口与显示器工作区的交集中放置轻量提示框，避免越界后切到独立窗口。
    public static Rectangle availableBounds(JComponent owner, JRootPane rootPane, Rectangle anchor) {
        Rectangle available = rootPane.getVisibleRect();
        if (!rootPane.isShowing()) return available;

        Point origin = rootPane.getLocationOnScreen();
        Point anchorCenter = new Point(origin.x + anchor.x + anchor.width / 2,
                origin.y + anchor.y + anchor.height / 2);
        GraphicsConfiguration screen = rootPane.getGraphicsConfiguration();
        if (screen == null || !screen.getBounds().contains(anchorCenter)) {
            for (GraphicsDevice device : GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) {
                GraphicsConfiguration candidate = device.getDefaultConfiguration();
                if (candidate.getBounds().contains(anchorCenter)) {
                    screen = candidate;
                    break;
                }
            }
        }
        if (screen == null) return available;

        Rectangle workArea = screen.getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(screen);
        workArea.setBounds(workArea.x + insets.left - origin.x, workArea.y + insets.top - origin.y,
                workArea.width - insets.left - insets.right, workArea.height - insets.top - insets.bottom);
        // 从右到左布局用提示框右端定位，定位点也需要留在当前屏幕内
        if (!owner.getComponentOrientation().isLeftToRight() && insets.right == 0) workArea.width--;
        return available.intersection(workArea);
    }

    // 提示内容过宽时先换行，再由 Swing 计算弹窗尺寸
    @Override
    public void setTipText(String text) {
        // Swing 测量位置与弹出时都会提交同一段文字，移动鼠标时复用已经排好的内容。
        if (text != null && text.equals(lastText) && getFont() == lastFont && maxTextWidth == lastWidth) return;
        lastText = text;
        lastFont = getFont();
        lastWidth = maxTextWidth;
        if (text == null) {
            super.setTipText(null);
            return;
        }
        String plain = text.startsWith("<html>") ? HtmlUtil.strip(text) : text;
        String wrapped = SwingText.wrapLineByWidth(plain, maxTextWidth, getFont().getSize());
        super.setTipText(wrapped.equals(plain) && !plain.contains("\n") ? text : SwingText.renderFontFallback(wrapped));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2d = GraphicsUtil.setup(g);
        int w = getWidth(), h = getHeight();
        g2d.setColor(ThemeManager.colors().elevated);
        GraphicsUtil.srcOver(g2d, 0.97f);
        int arc = ScaleUtil.scale(4);
        g2d.fillRoundRect(pixels, pixels, w - 2 * pixels, h - 2 * pixels, arc, arc);
        // 画边框阴影
        int step = TOP_OPACITY / pixels;
        for (int i = 0; i < pixels; i++) {
            g2d.setColor(ColorUtil.deriveAlpha(Colors.BLACK, step * i));
            g2d.drawRoundRect(i, i, w - i * 2, h - i * 2, arc, arc);
        }
        GraphicsUtil.srcOver(g2d);
        super.paintComponent(g);
    }
}
