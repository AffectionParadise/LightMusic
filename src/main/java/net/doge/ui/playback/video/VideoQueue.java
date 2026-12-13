package net.doge.ui.playback.video;

import net.doge.catalog.detail.VideoSource;
import net.doge.catalog.model.NetMvInfo;
import net.doge.download.Task;

import javax.swing.*;
import java.io.File;
import java.util.ArrayDeque;
import java.util.Deque;

// 视频仅沿打开时的列表向后播放，歌曲队列和用户后续选区不参与。
public final class VideoQueue {
    public static final class Entry {
        public final NetMvInfo item;
        public final File file;

        private Entry(NetMvInfo item, File file) {
            this.item = item.copyForResolution();
            this.file = file;
        }
    }

    private final Deque<Entry> entries = new ArrayDeque<>();

    private VideoQueue() {
    }

    public static VideoQueue single(Object selection) {
        VideoQueue queue = new VideoQueue();
        queue.add(selection);
        return queue;
    }

    // 首行无效时拒绝打开，不自动跳到另一首歌。
    public static VideoQueue capture(JList<?> list) {
        ListModel<?> model = list.getModel();
        int index = list.getSelectedIndex();
        VideoQueue queue = single(index < 0 ? null : model.getElementAt(index));
        if (queue.hasNext()) for (int i = index + 1; i < model.getSize(); i++) queue.add(model.getElementAt(i));
        return queue;
    }

    private void add(Object value) {
        if (value instanceof Task) {
            Task task = (Task) value;
            if (task.isFinished() && task.isMv() && task.getDest() != null)
                entries.add(new Entry((NetMvInfo) task.getResource(), new File(task.getDest())));
            return;
        }
        NetMvInfo item = value instanceof NetMvInfo ? (NetMvInfo) value : VideoSource.fromSong(value);
        if (item != null) entries.add(new Entry(item, null));
    }

    public boolean hasNext() {
        return !entries.isEmpty();
    }

    public Entry next() {
        return entries.removeFirst();
    }
}
