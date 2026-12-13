package net.doge.ui.playback;

import net.doge.util.core.math.MathUtil;
import net.doge.catalog.model.base.MusicResource;

import javax.swing.*;

// 在事件线程同步队列和选区，后台读取媒体时保留本次选择的对象与位置。
public final class QueueSelection {
    public final DefaultListModel<?> source;
    public final MusicResource resource;
    public final int index;

    private QueueSelection(DefaultListModel<?> source, MusicResource resource, int index) {
        this.source = source;
        this.resource = resource;
        this.index = index;
    }

    public static QueueSelection select(JList<MusicResource> queue, DefaultListModel<MusicResource> model,
                                        JList<?> list, MusicResource item, boolean insert, int current) {
        if (!SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("Queue selection must run on EDT");
        DefaultListModel<?> source = (DefaultListModel<?>) list.getModel();
        int index = list.getSelectedIndex();
        if (index < 0 || item == null) return null;
        if (insert) {
            index = model.indexOf(item);
            if (index < 0) {
                index = MathUtil.clamp(current + 1, 0, model.size());
                model.add(index, item);
            }
        } else if (source != model && !sameOrder(source, model)) {
            // 暂时解绑，避免逐项触发整张列表的测量和绘制。
            queue.setModel(new DefaultListModel<>());
            try {
                model.clear();
                model.ensureCapacity(source.size());
                for (int i = 0; i < source.size(); i++) model.addElement((MusicResource) source.get(i));
            } finally {
                queue.setModel(model);
            }
        }
        if (index >= model.size()) return null;
        if (queue.getSelectedIndex() != index) queue.setSelectedIndex(index);
        return new QueueSelection(source, model.get(index), index);
    }

    private static boolean sameOrder(DefaultListModel<?> source, DefaultListModel<MusicResource> model) {
        if (source.size() != model.size()) return false;
        for (int i = 0; i < source.size(); i++) if (source.get(i) != model.get(i)) return false;
        return true;
    }

    // 文件缺失时只移除选中的那次入队，同源队列不能重复删除。
    public void removeMissing(DefaultListModel<MusicResource> queue) {
        if (source != queue && source.size() > index && source.get(index) == resource) source.remove(index);
        if (queue.size() > index && queue.get(index) == resource) queue.remove(index);
    }
}
