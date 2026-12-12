package net.doge.ui.theme;

import javax.swing.*;
import java.awt.*;

// 一个 Swing 时钟控制所有绘制层，连续换色从当前帧接续
final class ThemeTransition {
    private final Timer clock = new Timer(16, e -> tick());
    private volatile ThemeColors animated;
    private ThemeColors from, to;
    private Window owner;
    private long start;
    private int millis;

    ThemeColors current(ThemeColors fallback) {
        ThemeColors frame = animated;
        return frame == null ? fallback : frame;
    }

    void stop() {
        clock.stop();
        animated = null;
    }

    void start(Window owner, ThemeColors from, ThemeColors to, int millis) {
        this.owner = owner;
        this.from = from;
        this.to = to;
        this.millis = millis;
        if (millis <= 0 || from == to) return;
        animated = from;
        start = System.nanoTime();
        clock.start();
    }

    private void tick() {
        double t = Math.min(1, (System.nanoTime() - start) / (millis * 1000000d));
        double eased = t < .5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
        animated = t >= 1 ? null : from.transitionTo(to, eased);
        owner.repaint();
        for (Window window : owner.getOwnedWindows()) if (window.isShowing()) window.repaint();
        if (t >= 1) clock.stop();
    }
}
