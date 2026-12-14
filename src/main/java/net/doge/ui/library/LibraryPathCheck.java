package net.doge.ui.library;

import net.doge.catalog.model.base.MusicResource;
import net.doge.i18n.I18n;
import net.doge.library.model.AudioFile;
import net.doge.ui.widget.dialog.ConfirmDialog;
import net.doge.ui.widget.dialog.ConfirmDialogOptions;
import net.doge.ui.widget.dialog.TipDialog;

import javax.swing.*;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

// 在后台检查可见的本地条目，不把离线磁盘、权限问题或网络歌曲当作可自动清理的文件。
public final class LibraryPathCheck {
    private boolean checking;

    public boolean running() {
        return checking;
    }

    public void start(Window owner, JList<MusicResource> list, Executor executor, Runnable refresh) {
        var model = list.getModel();
        if (checking || model.getSize() == 0) return;
        var tracks = new ArrayList<MusicResource>(model.getSize());
        for (int i = 0; i < model.getSize(); i++) tracks.add(model.getElementAt(i));
        checking = true;
        refresh.run();
        executor.execute(() -> {
            var missing = unavailable(tracks);
            SwingUtilities.invokeLater(() -> {
                checking = false;
                refresh.run();
                if (!current(list, model, tracks)) return;
                if (missing.isEmpty()) {
                    new TipDialog(owner, I18n.getText("library.pathsAvailable")).showDialog();
                    return;
                }
                var dialog = new ConfirmDialog(owner, new ConfirmDialog.Options(
                        String.format(I18n.getText("library.pathsUnavailable"), missing.size()), I18n.getText("library.selectUnavailable"))
                        .message(I18n.getText("library.pathCheckHint"))
                        .items(missing.stream().map(i -> ((AudioFile) tracks.get(i)).getAbsolutePath()).toList()));
                dialog.showDialog();
                if (dialog.getResponse() != ConfirmDialogOptions.YES || !current(list, model, tracks)) return;
                list.setSelectedIndices(missing.stream().mapToInt(Integer::intValue).toArray());
                list.ensureIndexIsVisible(missing.getFirst());
            });
        });
    }

    // 仅收集不可访问的路径，不读取音频内容，也不触发网络曲目的解析。
    static List<Integer> unavailable(List<MusicResource> tracks) {
        var result = new ArrayList<Integer>();
        for (int i = 0; i < tracks.size(); i++) {
            if (Thread.currentThread().isInterrupted()) break;
            if (tracks.get(i) instanceof AudioFile file && (!file.isFile() || !file.canRead())) result.add(i);
        }
        return result;
    }

    // 切换歌单、筛选或排序后，旧索引不能用于选中新的列表项。
    private boolean current(JList<MusicResource> list, ListModel<MusicResource> model, List<MusicResource> tracks) {
        if (!list.isShowing() || list.getModel() != model || model.getSize() != tracks.size()) return false;
        for (int i = 0; i < tracks.size(); i++)
            if (tracks.get(i) != model.getElementAt(i)) return false;
        return true;
    }
}
