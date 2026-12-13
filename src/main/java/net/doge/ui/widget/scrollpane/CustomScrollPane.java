package net.doge.ui.widget.scrollpane;

import lombok.Getter;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.scrollpane.scrollbar.CustomScrollBar;
import net.doge.ui.widget.scrollpane.scrollbar.ui.CustomScrollBarUI;
import net.doge.ui.widget.scrollpane.viewport.CustomViewport;

import javax.swing.*;
import java.awt.*;

public class CustomScrollPane extends JScrollPane implements ExtendedOpacitySupported {
    @Getter
    private final int thickness = ScaleUtil.scale(10);
    @Getter
    private float extendedOpacity = 1f;

    public static void setWheelStep(int pixels) {
        ScrollMotion.wheelStep = ScaleUtil.scale(pixels);
    }

    private final ScrollMotion vertical = new ScrollMotion(verticalScrollBar);
    private final ScrollMotion horizontal = new ScrollMotion(horizontalScrollBar);

    public CustomScrollPane() {
        this(null);
    }

    public CustomScrollPane(Component comp) {
        super(comp);
        init();
    }

    private void init() {
        setOpaque(false);
        // 默认有黑边，不绘制边框
        setBorder(null);

        setWheelScrollingEnabled(false);
        addMouseWheelListener(e -> {
            if (e.isConsumed()) return;
            boolean canScrollX = horizontalScrollBar.isVisible()
                    && horizontalScrollBar.getMaximum() > horizontalScrollBar.getVisibleAmount();
            boolean onlyHorizontal = verticalScrollBar.getMaximum() <= verticalScrollBar.getVisibleAmount();
            if (canScrollX && (e.isShiftDown() || onlyHorizontal)) horizontal.wheel(e);
            else vertical.wheel(e);
        });
        viewport.addContainerListener(new java.awt.event.ContainerAdapter() {
            @Override
            public void componentRemoved(java.awt.event.ContainerEvent event) {
                stopWheelScrolling();
            }
        });

        horizontalScrollBar.setPreferredSize(new Dimension(0, thickness));
        horizontalScrollBar.setUI(new CustomScrollBarUI(horizontal::block));
        verticalScrollBar.setPreferredSize(new Dimension(thickness, 0));
        verticalScrollBar.setUI(new CustomScrollBarUI(vertical::block));
    }

    // 页面关闭后不再向已移除的视口推送动画。
    @Override
    public void removeNotify() {
        stopWheelScrolling();
        super.removeNotify();
    }

    public void stopWheelScrolling() {
        vertical.stop();
        horizontal.stop();
    }

    // 垂直滚动条回到顶部
    public void scrollToTop() {
        // 防止上一页未结束的滚轮动画覆盖归零后的视口位置
        stopWheelScrolling();
        if (viewport != null && viewport.getView() != null) {
            Point position = viewport.getViewPosition();
            if (position.y != 0) viewport.setViewPosition(new Point(position.x, 0));
        }
        setVBarValue(0);
    }

    public void setVBarValue(int value) {
        vertical.stop();
        verticalScrollBar.setValue(value);
        // 修复某些情况滚动条不显示并且无法滚动
        if (value == 0 && !verticalScrollBar.isShowing()) {
            revalidate();
        }
    }

    public int getVBarValue() {
        return verticalScrollBar.getValue();
    }

    public CustomScrollBar getHBar() {
        return (CustomScrollBar) horizontalScrollBar;
    }

    public CustomScrollBar getVBar() {
        return (CustomScrollBar) verticalScrollBar;
    }

    public boolean isVBarAdjusting() {
        return verticalScrollBar.getValueIsAdjusting();
    }

    public int getVBarMin() {
        return verticalScrollBar.getMinimum();
    }

    public int getVBarMax() {
        return verticalScrollBar.getMaximum();
    }

    public void setHBarActive(boolean active) {
        ((CustomScrollBar) horizontalScrollBar).setActive(active);
    }

    public void setVBarActive(boolean active) {
        ((CustomScrollBar) verticalScrollBar).setActive(active);
    }

    @Override
    protected JViewport createViewport() {
        return new CustomViewport();
    }

    public Component getViewportView() {
        return viewport.getView();
    }

    @Override
    public JScrollBar createHorizontalScrollBar() {
        return new CustomScrollBar(CustomScrollBar.HORIZONTAL);
    }

    @Override
    public JScrollBar createVerticalScrollBar() {
        return new CustomScrollBar(CustomScrollBar.VERTICAL);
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
}
