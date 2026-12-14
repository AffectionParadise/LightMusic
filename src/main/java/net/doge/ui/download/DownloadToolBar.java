package net.doge.ui.download;

import net.doge.download.Task;
import net.doge.download.TaskStatus;
import net.doge.i18n.I18n;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.dialog.ConfirmDialog;
import net.doge.ui.widget.dialog.ConfirmDialogOptions;
import net.doge.ui.widget.dialog.TipDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.widget.toolbar.ResponsiveToolBar;

import javax.swing.*;
import java.util.function.Consumer;

// 单项命令复用列表菜单，批量命令明确区分当前选区和全部任务。
public final class DownloadToolBar extends ResponsiveToolBar {
    private final MainFrame owner;
    private final DownloadList list;
    private final DefaultListModel<Task> model;
    private final CustomButton retry, cancel, remove, locate, retryAll, cancelAll, removeAll;
    private final CustomLabel total = new CustomLabel();

    public DownloadToolBar(MainFrame owner, DownloadList list, DefaultListModel<Task> model, CustomComboBox<String> filter,
                           Consumer<Task> restart) {
        super(owner);
        this.owner = owner;
        this.list = list;
        this.model = model;
        retry = action("action.retryDownload", "toolbar.restartSelectedTasks", () ->
                list.getSelectedValuesList().stream().filter(DownloadToolBar::retryable).forEach(restart));
        cancel = action("action.cancelTask", "toolbar.cancelSelectedTasks", () -> list.runAction(ListAction.CANCEL));
        locate = action("action.locateFile", "menu.locateFile", () -> list.runAction(ListAction.LOCATE));
        remove = action("action.remove", "toolbar.removeSelectedTasks", () -> list.runAction(ListAction.REMOVE));
        remove.putClientProperty("dangerous", true);
        retryAll = action("action.restartAll", "toolbar.restartAllTasks", () -> {
            if (confirm("download.restartAllTasks", "toolbar.restartAllTasks", false))
                for (Object item : model.toArray()) if (retryable((Task) item)) restart.accept((Task) item);
        });
        cancelAll = action("action.cancelAll", "toolbar.cancelAllTasks", () -> {
            if (confirm("download.cancelAllTasks", "toolbar.cancelAllTasks", false))
                for (Object item : model.toArray()) if (((Task) item).isProcessing()) ((Task) item).stop();
        });
        removeAll = action("action.removeAll", "toolbar.removeAllTasks", () -> {
            if (!confirm("download.removeAllTasks", "toolbar.removeAllTasks", true)) return;
            // 清理记录不能让后台任务脱离列表继续下载。保留等待和正在运行的任务。
            for (int i = model.size() - 1; i >= 0; i--)
                if (!model.get(i).isProcessing()) model.remove(i);
            new TipDialog(owner, I18n.getText("notice.clearSuccess")).showDialog();
        });
        removeAll.putClientProperty("dangerous", true);
        secondary(retryAll, cancelAll, removeAll);
        total.setFont(net.doge.ui.typography.Fonts.NORMAL_TINY);
        filter.addItem(I18n.getText("source.all"));
        int[] states = {TaskStatus.RUNNING, TaskStatus.WAITING, TaskStatus.FINISHED, TaskStatus.FAILED,
                TaskStatus.INTERRUPTED, TaskStatus.SKIPPED};
        for (int state : states) filter.addItem(TaskStatus.NAMES[state]);
        filter.addActionListener(e -> {
            int index = filter.getSelectedIndex();
            list.filter(index <= 0 ? -1 : states[index - 1]);
            refresh();
        });
        total.setOpacity(.55f);
        summary(filter, total, list);
    }

    // 完成、跳过、排队及下载中的记录不会被重试覆盖。
    public static boolean retryable(Task task) {
        return task.getStatus() == TaskStatus.FAILED || task.getStatus() == TaskStatus.INTERRUPTED;
    }

    private boolean confirm(String title, String action, boolean cleanup) {
        var options = new ConfirmDialog.Options(I18n.getText(title), I18n.getText(action)).preferCancel();
        if (cleanup) options.message(I18n.getText("confirm.keepFiles"));
        ConfirmDialog dialog = new ConfirmDialog(owner, options);
        dialog.showDialog();
        return dialog.getResponse() == ConfirmDialogOptions.YES;
    }

    @Override
    protected void updateActions() {
        retry.setEnabled(list.getSelectedValuesList().stream().anyMatch(DownloadToolBar::retryable));
        cancel.setEnabled(list.canRun(ListAction.CANCEL));
        int index = list.getSelectedIndex();
        locate.setEnabled(index >= 0 && index < list.getModel().getSize() && index == list.getMaxSelectionIndex()
                && list.getModel().getElementAt(index).isFinished());
        remove.setEnabled(list.canRun(ListAction.REMOVE));
        boolean failed = false, active = false, stopped = false;
        for (int i = 0; i < model.size() && !(failed && stopped && active); i++) {
            Task task = model.get(i);
            failed |= retryable(task);
            if (task.isProcessing()) active = true;
            else stopped = true;
        }
        retryAll.setEnabled(failed);
        cancelAll.setEnabled(active);
        removeAll.setEnabled(stopped);
        total.setFormattedText("resource.total", list.getModel().getSize());
    }
}
