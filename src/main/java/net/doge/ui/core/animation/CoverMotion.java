package net.doge.ui.core.animation;

import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.panel.CustomPanel;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Supplier;

// 在窗口浮层上移动一张封面，不依赖交换页面后已被移除的源组件。
public final class CoverMotion extends CustomPanel {
    private static final Object ACTIVE = new Object();
    private static final Object HIDDEN = new Object();
    private final Timer timer = new Timer(15, e -> advance());
    private final JLayeredPane layer;
    private final Rectangle start;
    private final Supplier<Rectangle> destination;
    private final BufferedImage image;
    private final boolean round;
    private final Runnable restore;
    private long started;

    private CoverMotion(JLayeredPane layer, Rectangle start, Supplier<Rectangle> destination,
                        BufferedImage image, boolean round, Runnable restore) {
        super(null);
        this.layer = layer;
        this.start = start;
        this.destination = destination;
        this.image = image;
        this.round = round;
        this.restore = restore;
        setOpaque(false);
        setBounds(start);
    }

    // 快速反向切换时从当前可见位置继续，先还原上一次动画隐藏的控件。
    public static Rectangle cancel(JLayeredPane layer) {
        CoverMotion previous = (CoverMotion) layer.getClientProperty(ACTIVE);
        if (previous == null) return null;
        Rectangle bounds = previous.getBounds();
        previous.finish();
        return bounds;
    }

    // 标记具体的资源，复用列表渲染器时不隐藏其他封面。
    public static void hide(JComponent component, Object item) {
        component.putClientProperty(HIDDEN, item);
        component.repaint();
    }

    public static boolean hidden(JComponent component, Object item) {
        return item != null && component.getClientProperty(HIDDEN) == item;
    }

    // 坐标统一以 layered pane 为参照，首帧等待布局及滚动位置恢复。
    public static void move(JLayeredPane layer, Rectangle start, Supplier<Rectangle> destination,
                            BufferedImage image, boolean round, Runnable restore) {
        if (image == null || start == null || start.isEmpty() || !layer.isShowing() || reduced()) {
            restore.run();
            return;
        }
        CoverMotion motion = new CoverMotion(layer, start, destination, image, round, restore);
        layer.putClientProperty(ACTIVE, motion);
        layer.add(motion, JLayeredPane.DRAG_LAYER, 0);
        motion.started = System.nanoTime();
        motion.timer.start();
        motion.repaint();
    }

    private static boolean reduced() {
        return CustomList.skipAnimations();
    }

    // 终点跟随窗口尺寸、底栏伸缩和列表滚动变化。
    private void advance() {
        double t = (System.nanoTime() - started) / 300_000_000d;
        if (t >= 1 || !isShowing() || reduced()) {
            finish();
            return;
        }
        Rectangle end = destination.get();
        if (end == null || end.isEmpty()) {
            if (t > .2) finish();
            return;
        }
        double k = t * t * (3 - 2 * t);
        Rectangle previous = getBounds();
        setBounds(start.x + (int) Math.round((end.x - start.x) * k),
                start.y + (int) Math.round((end.y - start.y) * k),
                start.width + (int) Math.round((end.width - start.width) * k),
                start.height + (int) Math.round((end.height - start.height) * k));
        repaintPath(layer, previous, getBounds());
    }

    // 扩大脏区以覆盖分数缩放、取整、透明圆角与纹理采样跨出的像素。
    public static void repaintPath(JComponent owner, Rectangle previous, Rectangle next) {
        Rectangle area = next == null ? new Rectangle(previous) : previous.union(next);
        area.grow(3, 3);
        owner.repaint(area);
    }

    private void finish() {
        timer.stop();
        if (layer.getClientProperty(ACTIVE) == this) layer.putClientProperty(ACTIVE, null);
        layer.remove(this);
        repaintPath(layer, getBounds(), null);
        restore.run();
    }

    @Override
    public boolean contains(int x, int y) {
        return false;
    }

    // 用同一比例生成静态封面，位移动画结束后圆角不随位图切换。
    public static int cornerArc(int edge) {
        return Math.max(2, (int) Math.round(edge * .16));
    }

    @Override
    public void paintComponent(Graphics graphics) {
        paintArtwork(graphics, image, new Rectangle(0, 0, getWidth(), getHeight()), round);
    }

    // 新封面尚在生成阴影时沿用动画的取样范围和圆角。
    public static void paintArtwork(Graphics graphics, BufferedImage image, Rectangle area, boolean round) {
        int w = area.width, h = area.height;
        if (w <= 0 || h <= 0) return;
        Graphics2D g = (Graphics2D) graphics.create(area.x, area.y, w, h);
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double scale = Math.max((double) w / image.getWidth(), (double) h / image.getHeight());
            double iw = image.getWidth() * scale, ih = image.getHeight() * scale;
            g.setPaint(new TexturePaint(image, new Rectangle2D.Double((w - iw) / 2, (h - ih) / 2, iw, ih)));
            int arc = round ? Math.max(w, h) : cornerArc(Math.min(w, h));
            g.fillRoundRect(0, 0, w, h, arc, arc);
        } finally {
            g.dispose();
        }
    }
}
