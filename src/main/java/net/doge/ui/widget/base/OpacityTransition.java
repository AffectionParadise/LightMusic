package net.doge.ui.widget.base;

import javax.swing.*;
import java.awt.event.HierarchyEvent;

public final class OpacityTransition {
    private final int enterMillis, exitMillis;
    private long duration;

    private final JComponent component;
    private final Runnable repaint;
    private final Timer timer = new Timer(15, e -> update());
    private float progress;
    private float from;
    private float to;
    private long started;

    public OpacityTransition(JComponent component) {
        this(component, component::repaint);
    }

    // 动画可以重绘负责展示效果的父组件
    public OpacityTransition(JComponent component, Runnable repaint) {
        this(component, repaint, 180, 180);
    }

    public OpacityTransition(JComponent component, Runnable repaint, int enterMillis, int exitMillis) {
        this.component = component;
        this.repaint = repaint;
        this.enterMillis = enterMillis;
        this.exitMillis = exitMillis;
        component.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !component.isShowing() && timer.isRunning())
                finish();
        });
    }

    public float getProgress() {
        return progress;
    }

    // 页面切换时直接收起不属于目标页面的浮层
    public void jumpTo(boolean active) {
        float target = active ? 1f : 0f;
        if (progress == target && to == target) return;
        to = target;
        finish();
    }

    // 从当前透明度继续，快速切换状态时保留过渡的连续性
    public void transitionTo(boolean active) {
        float target = active ? 1f : 0f;
        if (target == to) return;
        to = target;
        if (!component.isShowing() || progress == to || net.doge.ui.theme.ThemeManager.reduceMotion) {
            finish();
            return;
        }
        from = progress;
        duration = Math.max(1L, Math.round((active ? enterMillis : exitMillis) * 1_000_000d * Math.abs(to - from)));
        started = System.nanoTime();
        timer.restart();
    }

    // 按实际耗时更新透明度，防止动画速度随绘制负载变化
    private void update() {
        float elapsed = (float) (System.nanoTime() - started) / duration;
        if (elapsed >= 1f) {
            finish();
            return;
        }
        float eased = elapsed * elapsed * (3f - 2f * elapsed);
        progress = from + (to - from) * eased;
        repaint.run();
    }

    // 在控件隐藏或过渡结束时同步最终状态
    private void finish() {
        timer.stop();
        progress = to;
        repaint.run();
    }
}
