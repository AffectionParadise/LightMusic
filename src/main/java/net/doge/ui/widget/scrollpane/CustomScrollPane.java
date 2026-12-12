package net.doge.ui.widget.scrollpane;

import lombok.Getter;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.scrollpane.scrollbar.CustomScrollBar;
import net.doge.ui.widget.scrollpane.scrollbar.ui.CustomScrollBarUI;
import net.doge.ui.widget.scrollpane.viewport.CustomViewport;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;

import javax.swing.*;
import java.awt.*;

public class CustomScrollPane extends JScrollPane implements ExtendedOpacitySupported {
    @Getter
    private final int thickness = ScaleUtil.scale(10);
    // 单位滚动长度
    private final int scrollAmount = ScaleUtil.scale(200);
    @Getter
    private float extendedOpacity = 1f;

    private Timer wheelScrollingTimer;
    private int scrollingFrom;
    private int scrollingTo;
    private long scrollingStart;
    private static final long WHEEL_DURATION = 175_000_000L;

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

        // 以实际经过的时间推进滚动，避免零延迟定时器挤占事件队列。
        wheelScrollingTimer = new Timer(16, e -> {
            if (isVBarAdjusting()) {
                stopWheelScrolling();
                return;
            }
            double t = Math.min(1, (System.nanoTime() - scrollingStart) / (double) WHEEL_DURATION);
            int next = scrollingTo + (int) Math.round((scrollingFrom - scrollingTo) * Math.pow(1 - t, 3));
            if (next != getVBarValue()) setVBarValue(next);
            if (t >= 1 || getVBarValue() == scrollingTo) stopWheelScrolling();
        });
        setWheelScrollingEnabled(false);
        addMouseWheelListener(e -> {
            if (e.isConsumed() || isVBarAdjusting()) return;
            double delta = e.getPreciseWheelRotation() * scrollAmount;
            if (delta == 0) return;
            int current = getVBarValue();
            int max = getVBarMax() - verticalScrollBar.getVisibleAmount();
            // 同向滚动累加目标，反向操作从可见位置立即折返。
            int base = wheelScrollingTimer.isRunning() && (scrollingTo - current) * delta > 0 ? scrollingTo : current;
            scrollingFrom = current;
            scrollingTo = (int) Math.max(getVBarMin(), Math.min(max, Math.round(base + delta)));
            if (scrollingFrom == scrollingTo || ThemeManager.reduceMotion) {
                stopWheelScrolling();
                setVBarValue(scrollingTo);
                return;
            }
            scrollingStart = System.nanoTime();
            if (!wheelScrollingTimer.isRunning()) wheelScrollingTimer.start();
        });

        horizontalScrollBar.setPreferredSize(new Dimension(0, thickness));
        horizontalScrollBar.setUI(new CustomScrollBarUI());
        verticalScrollBar.setPreferredSize(new Dimension(thickness, 0));
        verticalScrollBar.setUI(new CustomScrollBarUI());
    }

    // 页面关闭后不再向已移除的视口推送动画。
    @Override
    public void removeNotify() {
        stopWheelScrolling();
        super.removeNotify();
    }

    public void stopWheelScrolling() {
        wheelScrollingTimer.stop();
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
