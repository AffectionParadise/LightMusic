package net.doge.playback.queue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntUnaryOperator;

// 随机队列记录实际播放路径，预加载和手动步进共用同一个候选位置。
public final class QueueOrder {
    private final List<Integer> path = new ArrayList<>();
    private int size;
    private int cursor;
    private int pending = -1;

    public void clear() {
        path.clear();
        size = cursor = 0;
        pending = -1;
    }

    // 拖动排序只移动下标，已听过的歌曲和预加载候选都保持原身份。
    public void reorder(IntUnaryOperator order) {
        path.replaceAll(order::applyAsInt);
    }

    // 用户明确指定下一批曲目时把它们排到随机轮次前面，其余曲目仍只播放一次。
    public void prioritize(int current, int count, int length) {
        clear();
        if (current < 0 || current >= count || length <= 0) return;
        size = count;
        int end = Math.min(count, current + 1 + length);
        for (int i = current; i < end; i++) path.add(i);
        int fixed = path.size();
        for (int i = 0; i < current; i++) path.add(i);
        for (int i = end; i < count; i++) path.add(i);
        Collections.shuffle(path.subList(fixed, size));
    }

    public int previous(int current, int count) {
        return previous(PlayMode.SEQUENCE, current, count);
    }

    public int previous(PlayMode mode, int current, int count) {
        if (count <= 0) return -1;
        if (mode != PlayMode.SHUFFLE || current < 0 || current >= count)
            return current <= 0 || current >= count ? count - 1 : current - 1;
        align(current, count);
        if (cursor == 0) {
            path.addAll(0, cycle(path.get(0), true));
            cursor += size;
        }
        pending = cursor - 1;
        return path.get(pending);
    }

    // 手动步进允许首尾循环，自动续播同时受播放模式和队尾约束。
    public int next(PlayMode mode, int current, int count, boolean automatic) {
        if (count <= 0 || automatic && !mode.canAdvance(current, count)) return -1;
        if (current < 0 || current >= count) return 0;
        if (mode != PlayMode.SHUFFLE) return (current + 1) % count;
        align(current, count);
        if (cursor + 1 == path.size()) path.addAll(cycle(current, false));
        pending = cursor + 1;
        return path.get(pending);
    }

    // 点播或替换队列后以当前项开局，每一轮恰好覆盖所有曲目一次。
    private void align(int current, int count) {
        if (size == count && path.get(cursor) == current) return;
        clear();
        size = count;
        for (int i = 0; i < count; i++) path.add(i);
        Collections.swap(path, 0, current);
        Collections.shuffle(path.subList(1, count));
    }

    // 跨轮时只排除边界的连续重复，不会漏掉上一轮的最后一首。
    private List<Integer> cycle(int boundary, boolean backward) {
        List<Integer> round = new ArrayList<>(size);
        for (int i = 0; i < size; i++) round.add(i);
        Collections.shuffle(round);
        int edge = backward ? size - 1 : 0;
        if (size > 1 && round.get(edge) == boundary) Collections.swap(round, edge, size - 1 - edge);
        return round;
    }

    // 确认切歌后再消耗候选，最多保留前后各一轮历史。
    public void accept(int index) {
        if (pending < 0 || path.get(pending) != index) return;
        cursor = pending;
        pending = -1;
        if (cursor >= 2 * size) {
            path.subList(0, size).clear();
            cursor -= size;
        }
        if (path.size() > 3 * size) path.subList(3 * size, path.size()).clear();
    }
}
