package net.doge.ui.settings;

import com.alibaba.fastjson2.JSONObject;
import net.doge.app.GlobalExecutors;
import net.doge.config.LibraryConfig;
import net.doge.i18n.I18n;
import net.doge.infra.log.LogUtil;
import net.doge.platform.chooser.PathChooser;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.dialog.TipDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.util.core.json.JsonUtil;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.function.Consumer;

// 列表快照与恢复在事件线程执行，只有文件读写交给后台任务。
final class LibraryBackupCard {
    private final SettingDialog form;
    private final DialogButton backup;
    private final DialogButton restore;

    LibraryBackupCard(SettingDialog form, SettingsPage page, Color color,
                      Consumer<JSONObject> capture, Consumer<JSONObject> apply) {
        this.form = form;
        CustomBox rows = form.addCard(page, "settings.backupRestore").rows;
        CustomLabel label = new CustomLabel();
        label.setLocalizedHtml("", I18n.getText("settings.backupDescription"));
        backup = new DialogButton(I18n.getText("settings.backup"), color);
        restore = new DialogButton(I18n.getText("settings.restore"), color);
        backup.addActionListener(e -> save(capture));
        restore.addActionListener(e -> load(apply));
        form.addSettingRow(rows, new CustomPanel(), label);
        form.addSettingRow(rows, new CustomPanel(), backup, restore);
    }

    // 导出前先从列表生成独立数据，避免后台直接访问 Swing 模型。
    private void save(Consumer<JSONObject> capture) {
        File output = PathChooser.saveFile(form, I18n.getText("settings.saveFile"), I18n.getText("settings.jsonFile"), "json");
        if (output == null) return;
        JSONObject snapshot = new JSONObject();
        capture.accept(snapshot);
        setBusy(true);
        GlobalExecutors.requestExecutor.execute(() -> {
            boolean saved = JsonUtil.toFile(snapshot, output);
            SwingUtilities.invokeLater(() -> finish(saved ? "settings.backupSuccess" : "settings.backupFailed"));
        });
    }

    // 恢复沿用已有的列表格式和兼容读取逻辑。
    private void load(Consumer<JSONObject> apply) {
        File input = PathChooser.openFile(form, I18n.getText("settings.chooseFile"), I18n.getText("settings.jsonFile"), "json");
        if (input == null) return;
        setBusy(true);
        GlobalExecutors.requestExecutor.execute(() -> {
            JSONObject snapshot = JsonUtil.read(input);
            SwingUtilities.invokeLater(() -> {
                if (!LibraryConfig.containsLists(snapshot)) {
                    finish("settings.restoreFailed");
                    return;
                }
                try {
                    apply.accept(snapshot);
                } catch (RuntimeException error) {
                    LogUtil.error("恢复播放列表失败", error);
                    finish("settings.restoreFailed");
                    return;
                }
                finish("settings.restoreSuccess");
            });
        });
    }

    // 文件操作期间禁止同时执行另一次备份或恢复。
    private void setBusy(boolean busy) {
        backup.setEnabled(!busy);
        restore.setEnabled(!busy);
    }

    private void finish(String key) {
        setBusy(false);
        new TipDialog(form.getOwner(), I18n.getText(key), true).showDialog();
    }
}
