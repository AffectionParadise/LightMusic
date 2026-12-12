package net.doge.ui.download;

import net.doge.ui.widget.list.CustomList;
import net.doge.download.Task;

import javax.swing.*;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import java.awt.*;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

// 下载任务只在状态变化时重新筛选，进度更新合并到当前可见行
public final class DownloadList extends CustomList<Task> implements Task.Observer {
    private final DefaultListModel<Task> source;
    private final DefaultListModel<Task> filtered = new DefaultListModel<>();
    private final Set<Task> dirty = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean rebuild, scheduled;
    private int status = -1;

    public DownloadList(DefaultListModel<Task> source) {
        this.source = source;
        source.addListDataListener(new ListDataListener() {
            public void intervalAdded(ListDataEvent e) {
                changed(null, true);
            }

            public void intervalRemoved(ListDataEvent e) {
                changed(null, true);
            }

            public void contentsChanged(ListDataEvent e) {
                changed(null, true);
            }
        });
    }

    public void filter(int status) {
        this.status = status;
        clearSelection();
        if (status >= 0) refresh();
        setModel(status < 0 ? source : filtered);
        if (getModel().getSize() > 0) ensureIndexIsVisible(0);
    }

    // 批量更新时仍可临时卸下模型，挂回时保留筛选条件
    public void showTasks() {
        if (status >= 0) refresh();
        setModel(status < 0 ? source : filtered);
    }

    @Override
    public synchronized void changed(Task task, boolean statusChanged) {
        if (task != null) dirty.add(task);
        rebuild |= statusChanged;
        if (scheduled) return;
        scheduled = true;
        SwingUtilities.invokeLater(() -> {
            Timer timer = new Timer(50, e -> flush());
            timer.setRepeats(false);
            timer.start();
        });
    }

    private void flush() {
        boolean update;
        Set<Task> changed = Collections.newSetFromMap(new IdentityHashMap<>());
        synchronized (this) {
            scheduled = false;
            update = rebuild;
            rebuild = false;
            changed.addAll(dirty);
            dirty.clear();
        }
        if (status >= 0 && update) refresh();
        if (update && !isSelectionEmpty()) firePropertyChange("taskStatus", false, true);
        if (!isShowing() || changed.isEmpty()) return;
        int end = getLastVisibleIndex();
        for (int i = Math.max(0, getFirstVisibleIndex()); i <= end; i++) {
            if (!changed.contains(getModel().getElementAt(i))) continue;
            Rectangle bounds = getCellBounds(i, i);
            if (bounds != null) repaint(bounds);
        }
    }

    // 按任务实例保留选择，同名任务也不会被误操作
    private void refresh() {
        Set<Task> keep = Collections.newSetFromMap(new IdentityHashMap<>());
        keep.addAll(getSelectedValuesList());
        setValueIsAdjusting(true);
        try {
            filtered.clear();
            for (Object value : source.toArray()) {
                Task task = (Task) value;
                if (task.getStatus() != status) continue;
                filtered.addElement(task);
                if (getModel() == filtered && keep.contains(task))
                    addSelectionInterval(filtered.size() - 1, filtered.size() - 1);
            }
        } finally {
            setValueIsAdjusting(false);
        }
    }
}
