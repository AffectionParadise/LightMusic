package net.doge.ui.catalog.detail;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.NetResource;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

// 列表模型只属于当前详情页，序号保留服务端排序和分页偏移。
public final class TrackPageModel extends DefaultListModel<NetMusicInfo> {
    private final List<Integer> numbers = new ArrayList<>();

    TrackPageModel(ResourceHistory.State state, int limit) {
        int index = (state.number - 1) * limit;
        for (NetResource row : state.data) {
            index++;
            if (state.matches(row)) {
                numbers.add(index);
                addElement((NetMusicInfo) row);
            }
        }
    }

    public int number(int index) {
        return index < 0 || index >= numbers.size() ? index + 1 : numbers.get(index);
    }
}
