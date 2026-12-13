package net.doge.ui.widget.popup;

import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.theme.ThemeManager;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

// 弹层和选项共用按需运行的时钟，反向播放时从当前位移和透明度继续。
public final class PopupMotion {
    private final Runnable repaint;
    private final Consumer<Boolean> finished;
    private final Timer timer = new Timer(15, e -> tick());
    private long started, rowStarted;
    private float progress, from, shift, initialShift;
    private boolean opening, moving;
    private Rectangle current, start, target;
    private BufferedImage layer;

    public PopupMotion(Runnable repaint, Consumer<Boolean> finished) {
        this.repaint = repaint;
        this.finished = finished;
    }

    // 从当前帧开始，按剩余距离缩短动画时间。
    public void run(boolean open) {
        opening = open;
        from = progress;
        initialShift = shift;
        if (open && progress == 0) initialShift = shift = ScaleUtil.scale(6);
        started = System.nanoTime();
        moving = true;
        if (ThemeManager.reduceMotion || from == (open ? 1 : 0)) tick();
        else timer.start();
    }

    // 重新打包或快速重开时继续上一个画面的位移。
    public void resume(PopupMotion previous) {
        progress = previous.progress;
        shift = previous.shift;
    }

    public float progress() {
        return progress;
    }

    public int offset() {
        return Math.round(shift);
    }

    // 允许网格内横向滑动，跨组或远距离移动时直接定位。
    public void highlight(Rectangle bounds, boolean adjacent) {
        if (java.util.Objects.equals(target, bounds)) return;
        target = bounds;
        if (adjacent && current != null && bounds != null && !ThemeManager.reduceMotion
                && Math.abs(bounds.y - current.y) <= bounds.height * 3
                && Math.abs(bounds.x - current.x) <= bounds.width * 2) {
            start = current;
            rowStarted = System.nanoTime();
            timer.start();
        } else {
            start = null;
            current = bounds;
        }
        repaint.run();
    }

    // 在文字下方绘制唯一的悬停指示块。
    public void paintHighlight(Graphics2D canvas, boolean pressed) {
        if (current == null) return;
        int arc = ScaleUtil.scale(8);
        canvas.setColor(pressed ? ThemeManager.colors().pressed : ThemeManager.colors().hover);
        canvas.fillRoundRect(current.x, current.y, current.width, current.height, arc, arc);
    }

    // 只在过渡阶段合成透明图层，静止时直接绘制并释放图层内存。
    public void paint(Graphics graphics, int w, int h, int dx, int dy, Consumer<Graphics> paint) {
        if (progress >= 1) {
            layer = null;
            paint.accept(graphics);
            return;
        }
        if (progress <= 0 || w <= 0 || h <= 0) return;
        if (layer == null || layer.getWidth() != w || layer.getHeight() != h)
            layer = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = layer.createGraphics();
        try {
            g.setComposite(AlphaComposite.Clear);
            g.fillRect(0, 0, w, h);
            GraphicsUtil.prepareTextLayer(g);
            paint.accept(GraphicsUtil.srcOver(g));
        } finally {
            g.dispose();
        }
        Graphics2D canvas = GraphicsUtil.srcOver(graphics.create(), progress);
        canvas.drawImage(layer, dx * offset(), dy * offset(), null);
        canvas.dispose();
    }

    private static int interpolate(int a, int b, float t) {
        return Math.round(a + (b - a) * t);
    }

    private static float easeOut(float t) {
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    // 用实际耗时推进动画，避免事件队列繁忙时积累帧数。
    private void tick() {
        long now = System.nanoTime();
        if (start != null) {
            float t = ThemeManager.reduceMotion ? 1 : Math.min(1, (now - rowStarted) / 115_000_000f);
            float k = easeOut(t);
            current = new Rectangle(interpolate(start.x, target.x, k), interpolate(start.y, target.y, k),
                    interpolate(start.width, target.width, k), interpolate(start.height, target.height, k));
            if (t >= 1) start = null;
        }
        if (moving) {
            float length = opening ? (1 - from) * 180_000_000f : from * 130_000_000f;
            float t = ThemeManager.reduceMotion || length <= 0 ? 1 : Math.min(1, (now - started) / length);
            float eased = opening ? easeOut(t) : t * t * t;
            progress = from + ((opening ? 1 : 0) - from) * eased;
            shift = initialShift + ((opening ? 0 : ScaleUtil.scale(4)) - initialShift) * eased;
            moving = t < 1;
            if (!moving) finished.accept(opening);
        }
        if (!moving && start == null) timer.stop();
        repaint.run();
    }

    // 卸载组件时停止所有回调并释放图层。
    public void reset() {
        timer.stop();
        moving = false;
        progress = shift = 0;
        start = current = target = null;
        layer = null;
    }
}
