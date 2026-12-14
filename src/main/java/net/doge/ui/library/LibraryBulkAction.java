package net.doge.ui.library;

import net.doge.i18n.I18n;
import net.doge.ui.widget.dialog.ConfirmDialog;
import net.doge.ui.widget.dialog.ConfirmDialogOptions;
import net.doge.ui.widget.dialog.TipDialog;

import javax.swing.*;
import java.awt.*;
import java.util.BitSet;
import java.util.HashSet;
import java.util.function.Supplier;

// 整表命令只允许操作用户确认的完整集合，禁止将筛选结果当作原列表。
public enum LibraryBulkAction {
    CLEAR("clearList", "clear", "clearSuccess"),
    DEDUPLICATE("removeDuplicates", "removeDuplicates", "duplicatesRemoved"),
    REVERSE("reverse", "reverse", "reverseSuccess");

    private final String prompt, action, success;

    LibraryBulkAction(String prompt, String action, String success) {
        this.prompt = "library.confirm." + prompt;
        this.action = "toolbar." + action;
        this.success = "notice." + success;
    }

    public void run(Window owner, Supplier<DefaultListModel<?>> active) {
        var model = active.get();
        if (model == null || model.size() < (this == CLEAR ? 1 : 2)) return;
        int size = model.size();
        var options = new ConfirmDialog.Options(I18n.getText(prompt), I18n.getText(action));
        if (this != REVERSE) options.preferCancel();
        if (this == CLEAR) options.message(I18n.getText("confirm.keepFiles"));
        var dialog = new ConfirmDialog(owner, options);
        dialog.showDialog();
        if (dialog.getResponse() != ConfirmDialogOptions.YES || active.get() != model || size != model.size()) return;
        apply(model);
        new TipDialog(owner, I18n.getText(success)).showDialog();
    }

    // 保留模型实例，让原有计数、播放索引和空状态监听器继续生效。
    <T> void apply(DefaultListModel<T> model) {
        switch (this) {
            case CLEAR -> model.clear();
            case REVERSE -> {
                for (int i = 0, j = model.size() - 1; i < j; i++, j--) {
                    T first = model.get(i);
                    model.set(i, model.get(j));
                    model.set(j, first);
                }
            }
            case DEDUPLICATE -> {
                var seen = new HashSet<T>();
                var duplicates = new BitSet();
                for (int i = 0; i < model.size(); i++)
                    if (!seen.add(model.get(i))) duplicates.set(i);
                for (int last = duplicates.length() - 1; last >= 0; ) {
                    int first = duplicates.previousClearBit(last) + 1;
                    model.removeRange(first, last);
                    last = duplicates.previousSetBit(first - 1);
                }
            }
        }
    }
}
