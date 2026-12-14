package net.doge.ui.widget.base;

import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.button.NavigationButton;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;

/**
 * 由导航容器统一移动横向下划线或纵向选中背景。
 */
public final class SlidingSelection {
    private static final long DURATION_NANOS = 200_000_000L;
    private final JComponent owner;
    private final Timer timer = new Timer(15, e -> repaintFrame());
    private NavigationButton target;
    private Rectangle start;
    private Rectangle previousFrame;
    private int startWidth, startHeight;
    private long startedAt;

    public SlidingSelection(JComponent owner) {
        this.owner = owner;
        owner.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !owner.isShowing()) {
                timer.stop();
                previousFrame = start = null;
            }
        });
    }

    // 从当前画面继续移动，连续切换时保留选中标记的位置
    public void select(NavigationButton button) {
        if (button == target) return;
        start = currentBounds();
        target = button;
        if (start != null && target != null && owner.isShowing() && !ThemeManager.reduceMotion
                && currentTargetBounds() != null) {
            startWidth = owner.getWidth();
            startHeight = owner.getHeight();
            startedAt = System.nanoTime();
            timer.restart();
        } else timer.stop();
        if (previousFrame == null) previousFrame = start;
        repaintSelection();
    }

    // 纵向背景放在文字下层，横向指示线放在标签上层。
    public boolean isBackground() {
        return target != null && !target.isUnderline();
    }

    // 限制绘制范围，防止滚动到边界时覆盖翻页按钮。
    public void paint(Graphics g) {
        Rectangle bounds = currentBounds();
        if (bounds == null || bounds.width <= 0 || target.getExtendedOpacity() <= 0f) return;
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        JViewport viewport = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, target);
        if (viewport != null && SwingUtilities.isDescendingFrom(viewport, owner)) {
            Rectangle clip = SwingUtilities.convertRectangle(viewport, viewport.getVisibleRect(), owner);
            canvas.clip(clip);
        }
        if (isBackground()) {
            canvas.translate(bounds.x, bounds.y);
            target.paintSelectionBackground(canvas, bounds.width, bounds.height, 1f);
        } else {
            canvas.setColor(target.getForeground());
            GraphicsUtil.srcOver(canvas, target.getExtendedOpacity());
            canvas.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, bounds.height, bounds.height);
        }
        canvas.dispose();
    }

    // 在容器坐标中定位，兼容跨分组切换、滚动和仅显示图标的窄侧栏。
    private Rectangle currentTargetBounds() {
        if (target == null || !target.isVisible() || !SwingUtilities.isDescendingFrom(target, owner)
                || target.getWidth() <= 0 || target.getHeight() <= 0) return null;
        if (isBackground()) return SwingUtilities.convertRectangle(target.getParent(), target.getBounds(), owner);
        int width = Math.min(target.getWidth(), target.getPreferredSize().width) - ScaleUtil.scale(14);
        if (width <= 0) return null;
        int thickness = ScaleUtil.scale(2);
        Point end = SwingUtilities.convertPoint(target, (target.getWidth() - width) / 2,
                target.getHeight() - thickness, owner);
        return new Rectangle(end.x, end.y, width, thickness);
    }

    // 布局改变或切换到减少动画模式时直接对齐目标。
    private Rectangle currentBounds() {
        Rectangle destination = currentTargetBounds();
        if (!timer.isRunning()) return destination;
        if (destination == null || ThemeManager.reduceMotion || owner.getWidth() != startWidth || owner.getHeight() != startHeight) {
            timer.stop();
            return destination;
        }
        return isBackground() ? slide(start, destination, progress()) : underline(start, destination, progress());
    }

    // 同行平移，换行时先在原行收起再在目标行展开，避免横线穿过文字。
    static Rectangle underline(Rectangle from, Rectangle to, float progress) {
        if (Math.abs(from.y - to.y) > to.height) {
            Rectangle row = progress < .5f ? from : to;
            float amount = Math.abs(2f * progress - 1f);
            int width = Math.round(row.width * smoothStep(amount));
            return new Rectangle(row.x + (row.width - width) / 2, row.y, width, row.height);
        }
        return slide(from, to, progress);
    }

    // 侧栏跨行时保持完整形状，同时插值位置和尺寸。
    static Rectangle slide(Rectangle from, Rectangle to, float progress) {
        float eased = smoothStep(progress);
        return new Rectangle(interpolate(from.x, to.x, eased), interpolate(from.y, to.y, eased),
                interpolate(from.width, to.width, eased), interpolate(from.height, to.height, eased));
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
        repaintSelection();
    }

    // 动画只刷新选中标记经过的区域，导航列表和内容区无需重绘
    private void repaintSelection() {
        Rectangle next = currentBounds();
        Rectangle dirty = previousFrame == null ? next : next == null ? previousFrame : previousFrame.union(next);
        previousFrame = next;
        if (dirty != null) owner.repaint(dirty.x - 1, dirty.y - 1, dirty.width + 2, dirty.height + 2);
    }
}
