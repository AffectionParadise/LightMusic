package net.doge.ui.widget.scrollpane;

import net.doge.util.core.math.MathUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.theme.ThemeManager;

import javax.swing.*;
import java.awt.event.MouseWheelEvent;

// 每个滚动轴只在移动期间启动计时器。以实际帧间隔求解临界阻尼，连续输入沿用当前速度。
final class ScrollMotion {
    private static final double WHEEL_STEP = ScaleUtil.scale(200);
    private static final double FREQUENCY = 34;
    private final JScrollBar bar;
    private final Timer timer = new Timer(10, e -> tick());
    private double position, destination, velocity;
    private int lastValue;
    private long lastTick;
    private boolean applying;

    ScrollMotion(JScrollBar bar) {
        this.bar = bar;
        timer.setCoalesce(true);
        bar.addAdjustmentListener(e -> {
            if (!applying && (e.getValueIsAdjusting() || e.getValue() != lastValue)) stop();
        });
    }

    // 同方向累计亚像素输入，反向时丢弃未走完的路程，避免松手后回弹。
    void wheel(MouseWheelEvent event) {
        if (bar.getValueIsAdjusting()) return;
        double rotation = event.getPreciseWheelRotation();
        if (rotation == 0 || !Double.isFinite(rotation)) return;
        double delta = rotation * (event.getScrollType() == MouseWheelEvent.WHEEL_BLOCK_SCROLL
                ? bar.getVisibleAmount() : WHEEL_STEP);
        move(delta, true);
    }

    // 长按滑道按可见位置推进，避免预积累多页的惯性。
    void block(int direction) {
        move(direction * bar.getBlockIncrement(direction), false);
    }

    private void move(double delta, boolean accumulate) {
        int current = bar.getValue();
        if (!timer.isRunning() || (destination - current) * delta < 0) {
            velocity = 0;
            lastValue = current;
            position = destination = current;
            lastTick = System.nanoTime();
        }
        destination = clamp((accumulate ? destination : current) + delta);
        if (ThemeManager.reduceMotion || destination == current) {
            stop();
            bar.setValue((int) Math.round(destination));
        } else if (!timer.isRunning()) timer.start();
    }

    private double clamp(double value) {
        return MathUtil.clamp(value, bar.getMinimum(), bar.getMaximum() - bar.getVisibleAmount());
    }

    // 长帧按经过时间直接追上进度，不补发多次滚动和重绘事件。
    private void tick() {
        long now = System.nanoTime();
        double seconds = (now - lastTick) / 1_000_000_000d;
        lastTick = now;
        destination = clamp(destination);
        double distance = position - destination;
        double slope = velocity + FREQUENCY * distance;
        double decay = Math.exp(-FREQUENCY * seconds);
        position = clamp(destination + (distance + slope * seconds) * decay);
        velocity = (velocity - FREQUENCY * slope * seconds) * decay;
        if (ThemeManager.reduceMotion || Math.abs(position - destination) < .05
                || (position - destination) * distance <= 0) {
            position = destination;
            stop();
        }
        lastValue = (int) Math.round(position);
        if (bar.getValue() == lastValue) return;
        applying = true;
        try {
            bar.setValue(lastValue);
        } finally {
            applying = false;
        }
    }

    void stop() {
        timer.stop();
        velocity = 0;
    }
}
