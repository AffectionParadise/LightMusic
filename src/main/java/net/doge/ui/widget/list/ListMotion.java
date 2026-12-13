package net.doge.ui.widget.list;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

// 每个列表共用一个按需运行的动画时钟，只缓存变化中的行
final class ListMotion {
    private final CustomList<?> list;
    private final Map<Integer, Fade> hover = new HashMap<>(), selection = new HashMap<>();
    private final Map<Integer, Fade> focus = new HashMap<>(), toggles = new HashMap<>();
    private final Timer timer = new Timer(10, e -> tick());
    private int hot = -1, lead = -1;
    private Point pointer;

    ListMotion(CustomList<?> list) {
        this.list = list;
        timer.setCoalesce(true);
    }

    void move(int index, Point point) {
        pointer = point;
        if (hot == index) {
            repaint(index);
            return;
        }
        fade(hover, hot, false);
        hot = index;
        fade(hover, index, true);
    }

    void selectionChanged(int first, int last) {
        if (!SwingUtilities.isEventDispatchThread()) return;
        if (first < 0 || last < first) return;
        int previous = lead;
        lead = list.getLeadSelectionIndex();
        if (!list.isShowing()) return;
        // 焦点可能位于未选中的行（Ctrl 单击），单独平滑切换焦点框。
        if (previous != lead && list.hasFocus()) {
            fade(focus, previous, false);
            fade(focus, lead, true);
        }
        int start = Math.max(first, list.getFirstVisibleIndex());
        int end = Math.min(last, list.getLastVisibleIndex());
        if (end < start && list.getModel().getSize() > 0) {
            // 网格末行留白时 Swing 可能无法返回可见末项，仍处理视口内的选区。
            Rectangle visible = list.getVisibleRect();
            if (visible.isEmpty()) return;
            int bottom = list.locationToIndex(new Point(visible.x + visible.width - 1, visible.y + visible.height - 1));
            end = Math.min(last, bottom);
        }
        for (int i = start; i <= end; i++) {
            boolean on = list.isSelectedIndex(i);
            if (on != list.wasSelected(i)) fade(selection, i, on);
        }
    }

    private void fade(Map<Integer, Fade> map, int i, boolean on) {
        if (i < 0 || !list.isShowing()) return;
        if (CustomList.isReduceMotion()) {
            map.remove(i);
            repaint(i);
            return;
        }
        Fade old = map.get(i);
        // 松开鼠标时的汇总事件不能重启动画，快速反选从当前帧接续。
        if (old != null && old.target == (on ? 1f : 0f)) return;
        float from = old == null ? on ? 0 : 1 : old.value();
        int duration = map == selection || map == focus ? (on ? 235 : 255) : on ? 140 : 180;
        map.put(i, new Fade(from, on, duration));
        if (!timer.isRunning()) timer.start();
    }

    private void tick() {
        if (!list.isShowing()) {
            clear();
            return;
        }
        update(hover);
        update(selection);
        update(focus);
        update(toggles);
        if (hover.isEmpty() && selection.isEmpty() && focus.isEmpty() && toggles.isEmpty()) timer.stop();
    }

    private void update(Map<Integer, Fade> map) {
        Iterator<Map.Entry<Integer, Fade>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Fade> entry = it.next();
            repaint(entry.getKey());
            if (entry.getValue().done()) it.remove();
        }
    }

    private void repaint(int index) {
        if (index < 0 || index >= list.getModel().getSize()) return;
        Rectangle bounds = list.getCellBounds(index, index);
        if (bounds != null) list.repaint(bounds);
    }

    // 视口外选区改变后，旧动画的目标可能已失效，重新显示时以实际状态为准。
    private float progress(Fade fade, boolean active) {
        float target = active ? 1f : 0f;
        return fade == null || fade.target != target || CustomList.isReduceMotion() ? target : fade.value();
    }

    float hover(int index) {
        return progress(hover.get(index), hot == index);
    }

    float selection(int index, boolean selected) {
        return progress(selection.get(index), selected);
    }

    float focus(int index, boolean focused) {
        return list.hasFocus() ? progress(focus.get(index), focused) : 0f;
    }

    void toggle(int index, boolean on) {
        fade(toggles, index, on);
    }

    float toggleProgress(int index, boolean on) {
        return progress(toggles.get(index), on);
    }

    Point pointer(int index) {
        return index == hot ? pointer : null;
    }

    void clear() {
        timer.stop();
        hover.clear();
        selection.clear();
        focus.clear();
        toggles.clear();
        hot = -1;
        lead = list.getLeadSelectionIndex();
        pointer = null;
    }

    private static final class Fade {
        private final long start = System.nanoTime();
        private final float from, target;
        private final long duration;

        Fade(float from, boolean on, int ms) {
            this.from = from;
            target = on ? 1 : 0;
            duration = ms * 1000000L;
        }

        boolean done() {
            return System.nanoTime() - start >= duration;
        }

        float value() {
            float t = Math.min(1, (System.nanoTime() - start) / (float) duration);
            // 两端速度归零，选中和落选都保留可见的中间帧。
            return from + (target - from) * t * t * (3 - 2 * t);
        }
    }
}
