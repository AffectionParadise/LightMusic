package net.doge.ui.core.animation;

import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.core.animation.handler.ComponentChangeHandler;
import net.doge.ui.theme.ThemeManager;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

// 页面交换只对当前可见内容做一次离屏排版，后续帧不遍历隐藏的标签和渲染器。
public final class ComponentChangeFadingAnimation {
    private static final Object FRAME = new Object();
    private static final long OUT_NANOS = 135_000_000L;
    private static final long IN_NANOS = 165_000_000L;

    private final JComponent source, target;
    private final ComponentChangeHandler swap, finished;
    private final Timer timer = new Timer(15, e -> tick());
    private JComponent current;
    private long started;
    private float opacity;
    private BufferedImage frame;
    private boolean capturing;
    private double scaleX, scaleY, offsetX, offsetY;
    private int pageWidth, pageHeight;

    public ComponentChangeFadingAnimation(Component source, Component target, ComponentChangeHandler swap,
                                          ComponentChangeHandler finished) {
        this.source = (JComponent) source;
        this.target = (JComponent) target;
        this.swap = swap;
        this.finished = finished;
    }

    public void transition() {
        if (isRunning()) return;
        if (source == target || ThemeManager.reduceMotion || !source.isShowing()) {
            force();
            return;
        }
        begin(source, 1);
        timer.start();
    }

    private void begin(JComponent page, float alpha) {
        current = page;
        opacity = alpha;
        started = System.nanoTime();
        page.putClientProperty(FRAME, this);
        page.repaint();
    }

    // 按墙钟经过时间计算进度，事件线程偶尔繁忙也不会延长整段动画。
    private void tick() {
        boolean out = current == source;
        float t = Math.min(1f, (System.nanoTime() - started) / (float) (out ? OUT_NANOS : IN_NANOS));
        if (t < 1 && current.isShowing() && !ThemeManager.reduceMotion) {
            float eased = t * t * (3 - 2 * t);
            opacity = out ? 1 - eased : eased;
            current.repaint();
            return;
        }
        release();
        if (out) {
            if (swap != null) swap.handle(source, target);
            begin(target, 0);
        } else {
            timer.stop();
            if (finished != null) finished.handle(source, target);
        }
    }

    private void release() {
        current.putClientProperty(FRAME, null);
        current.repaint();
        current = null;
        if (frame != null) frame.flush();
        frame = null;
    }

    public void force() {
        boolean swapped = current != null && current == target;
        timer.stop();
        if (current != null) release();
        if (!swapped && swap != null) swap.handle(source, target);
        if (finished != null) finished.handle(source, target);
    }

    public boolean isRunning() {
        return timer.isRunning();
    }

    public static boolean active(JComponent page) {
        return page.getClientProperty(FRAME) != null;
    }

    // 仅在页面已经完成布局后取帧，窗口尺寸变化时重新捕获。
    public static boolean paintFrame(JComponent page, Graphics g) {
        ComponentChangeFadingAnimation animation = (ComponentChangeFadingAnimation) page.getClientProperty(FRAME);
        if (animation == null || animation.capturing) return false;
        int width = page.getWidth(), height = page.getHeight();
        if (width <= 0 || height <= 0 || animation.opacity <= 0) return true;
        Graphics2D screen = (Graphics2D) g;
        // 底栏模糊背景使用缩小的打印画布，不能用它创建或替换屏幕快照。
        if (page.isPaintingForPrint()) {
            if (animation.frame == null) return false;
        } else if (!animation.prepareFrame(page, screen, width, height)) return false;

        Graphics2D canvas = (Graphics2D) screen.create();
        try {
            Composite parent = screen.getComposite();
            float alpha = parent instanceof AlphaComposite ? ((AlphaComposite) parent).getAlpha() : 1f;
            canvas.setComposite(AlphaComposite.SrcOver.derive(animation.opacity * alpha));
            canvas.clipRect(0, 0, width, height);
            canvas.scale(1 / animation.scaleX, 1 / animation.scaleY);
            canvas.translate(-animation.offsetX, -animation.offsetY);
            canvas.drawImage(animation.frame, 0, 0, null);
        } finally {
            canvas.dispose();
        }
        return true;
    }

    // 使用原画布的文字度量和设备像素密度，避免切入快照时字形和间距跳变。
    private boolean prepareFrame(JComponent page, Graphics2D screen, int width, int height) {
        AffineTransform transform = screen.getTransform();
        double sx = Math.max(1, Math.abs(transform.getScaleX()));
        double sy = Math.max(1, Math.abs(transform.getScaleY()));
        // 分数倍缩放时页面原点可能落在两个物理像素之间，保留其小数偏移。
        double ox = transform.getTranslateX() - Math.floor(transform.getTranslateX());
        double oy = transform.getTranslateY() - Math.floor(transform.getTranslateY());
        if (frame != null && pageWidth == width && pageHeight == height && sx == scaleX && sy == scaleY
                && ox == offsetX && oy == offsetY) return true;
        int pixelsX = (int) Math.ceil(width * sx + ox), pixelsY = (int) Math.ceil(height * sy + oy);
        if ((long) pixelsX * pixelsY > 10_000_000L) return false;
        BufferedImage image = new BufferedImage(pixelsX, pixelsY, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D copy = image.createGraphics();
        capturing = true;
        try {
            copy.setRenderingHints(screen.getRenderingHints());
            GraphicsUtil.prepareTextLayer(copy);
            copy.setFont(screen.getFont());
            copy.setColor(screen.getColor());
            copy.translate(ox, oy);
            copy.scale(sx, sy);
            copy.setClip(0, 0, width, height);
            page.paint(copy);
        } finally {
            capturing = false;
            copy.dispose();
        }
        if (frame != null) frame.flush();
        frame = image;
        pageWidth = width;
        pageHeight = height;
        scaleX = sx;
        scaleY = sy;
        offsetX = ox;
        offsetY = oy;
        return true;
    }
}
