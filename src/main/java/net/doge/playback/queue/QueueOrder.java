package net.doge.playback.queue;

import java.util.*;
import java.util.function.IntUnaryOperator;

// 预加载只查看下一项，实际切歌时才消耗随机序列中的位置。
public final class QueueOrder {
    private final List<Integer> shuffled = new ArrayList<>();
    private int cursor;

    public void clear() {
        shuffled.clear();
        cursor = 0;
    }

    public void reorder(IntUnaryOperator order) {
        shuffled.replaceAll(order::applyAsInt);
    }

    public int previous(int current, int count) {
        return count == 0 ? -1 : current <= 0 ? count - 1 : current - 1;
    }

    // 手动下一首在顺序模式下也允许回到开头。自动播放遵守停止和单曲循环选项。
    public int next(PlayMode mode, int current, int count, boolean automatic) {
        if (count == 0) return -1;
        if (automatic && (current < 0 || current >= count || mode == PlayMode.DISABLED
                || mode == PlayMode.SINGLE || mode == PlayMode.SEQUENCE && current + 1 >= count)) return -1;
        if (mode != PlayMode.SHUFFLE) return (current + 1) % count;
        if (shuffled.size() != count || cursor == count) {
            clear();
            for (int i = 0; i < count; i++) shuffled.add(i);
            Collections.shuffle(shuffled);
        }
        // 手动选曲可能恰好选中了已预加载的下一首。
        if (count > 1 && shuffled.get(cursor) == current) {
            if (cursor + 1 == count) {
                clear();
                return next(mode, current, count, automatic);
            }
            Collections.swap(shuffled, cursor, cursor + 1);
        }
        return shuffled.get(cursor);
    }

    public void accept(int index) {
        if (cursor < shuffled.size() && shuffled.get(cursor) == index) cursor++;
    }
}
