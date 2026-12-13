package net.doge.ui.widget.base;

import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.widget.button.NavigationButton;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;

/**
 * 在一组导航按钮之间移动同一条选中指示线。
 */
public final class SlidingUnderline {
    private static final long DURATION_NANOS = 200_000_000L;
    private final JComponent owner;
    private final Timer timer = new Timer(15, e -> repaintFrame());
    private NavigationButton target;
    private Rectangle start;
    private Rectangle previousFrame;
    private int startWidth, startHeight;
    private long startedAt;

    public SlidingUnderline(JComponent owner) {
        this.owner = owner;
        owner.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !owner.isShowing()) {
                timer.stop();
                previousFrame = start = null;
            }
        });
    }

    // 从当前画面继续移动，连续切换时保留指示线的位置
    public void select(NavigationButton button) {
        if (button == target) return;
        start = currentBounds();
        target = button;
        if (start != null && target != null && owner.isShowing()) {
            startWidth = owner.getWidth();
            startHeight = owner.getHeight();
            startedAt = System.nanoTime();
            timer.restart();
        } else timer.stop();
        if (previousFrame == null) previousFrame = start;
        repaintLine();
    }

    // 由导航容器统一绘制，指示线可以跨越按钮之间的间距
    public void paint(Graphics g) {
        Rectangle bounds = currentBounds();
        if (bounds == null || bounds.width <= 0 || target.getExtendedOpacity() <= 0f) return;
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        JViewport viewport = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, target);
        if (viewport != null && SwingUtilities.isDescendingFrom(viewport, owner)) {
            Rectangle clip = SwingUtilities.convertRectangle(viewport, viewport.getVisibleRect(), owner);
            canvas.clip(clip);
        }
        canvas.setColor(target.getForeground());
        GraphicsUtil.srcOver(canvas, target.getExtendedOpacity());
        int thickness = ScaleUtil.scale(2);
        canvas.fillRoundRect(bounds.x, bounds.y, bounds.width, thickness, thickness, thickness);
        canvas.dispose();
    }

    // 按实际帧时间插值，布局或滚动变化后仍对齐目标按钮
    private Rectangle currentBounds() {
        if (target == null || !target.isVisible() || !SwingUtilities.isDescendingFrom(target, owner)) return null;
        int width = Math.min(target.getWidth(), target.getPreferredSize().width) - ScaleUtil.scale(14);
        if (width <= 0 || target.getHeight() <= 0) return null;
        int thickness = ScaleUtil.scale(2);
        Point end = SwingUtilities.convertPoint(target, (target.getWidth() - width) / 2,
                target.getHeight() - thickness, owner);
        Rectangle destination = new Rectangle(end.x, end.y, width, thickness);
        if (!timer.isRunning()) return destination;
        if (owner.getWidth() != startWidth || owner.getHeight() != startHeight) {
            timer.stop();
            return destination;
        }
        return frame(start, destination, progress());
    }

    // 同行平移，换行时先在原行收起再在目标行展开，避免横线穿过文字。
    static Rectangle frame(Rectangle from, Rectangle to, float progress) {
        if (Math.abs(from.y - to.y) > to.height) {
            Rectangle row = progress < .5f ? from : to;
            float amount = Math.abs(2f * progress - 1f);
            int width = Math.round(row.width * smoothStep(amount));
            return new Rectangle(row.x + (row.width - width) / 2, row.y, width, row.height);
        }
        float eased = smoothStep(progress);
        return new Rectangle(interpolate(from.x, to.x, eased), interpolate(from.y, to.y, eased),
                interpolate(from.width, to.width, eased), to.height);
    }

    private static float smoothStep(float value) {
        return value * value * (3f - 2f * value);
    }

    private static int interpolate(int from, int to, float fraction) {
        return from + Math.round((to - from) * fraction);
    }

    private float progress() {
        return Math.min(1f, (float) (System.nanoTime() - startedAt) / DURATION_NANOS);
    }

    private void repaintFrame() {
        if (progress() >= 1f) timer.stop();
        repaintLine();
    }

    // 动画只刷新横线经过的区域，导航列表和内容区无需重绘
    private void repaintLine() {
        Rectangle next = currentBounds();
        Rectangle dirty = previousFrame == null ? next : next == null ? previousFrame : previousFrame.union(next);
        previousFrame = next;
        if (dirty != null) owner.repaint(dirty.x - 1, dirty.y - 1, dirty.width + 2, dirty.height + 2);
    }
}
