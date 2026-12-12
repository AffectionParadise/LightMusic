package net.doge.ui.settings;

import net.doge.i18n.I18n;
import net.doge.infra.io.CacheUsage;
import net.doge.infra.io.FileUtil;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.*;
import net.doge.ui.widget.textfield.CustomTextField;

import java.awt.*;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.concurrent.ExecutionException;
import javax.swing.*;

// 缓存详情只在卡片进入视口时扫描，刷新、清理和关闭都会取消旧任务。
final class CacheDetailsCard {
    private final CustomTextField cachePathTextField;
    private final SettingsCard card;
    private final CustomLabel cacheTotalValue = new CustomLabel();
    private final CustomLabel cacheImagesValue = new CustomLabel();
    private final CustomLabel cacheOtherValue = new CustomLabel();
    private final CustomLabel cacheScanStatus = new CustomLabel();
    private SwingWorker<CacheUsage, Void> cacheScan;
    private String measuredCachePath;
    private boolean cacheClearing;


    CacheDetailsCard(SettingDialog form, SettingsCard card, CustomTextField field,
                     Color textColor, Color secondaryTextColor, java.util.function.Predicate<Runnable> clearCache) {
        this.card = card;
        cachePathTextField = field;
        CustomBox summary = card.rows;
        form.addSettingRow(summary, new CustomPanel(), SettingDialog.label("settingsCacheTotal", textColor), cacheTotalValue);
        form.addSettingRow(summary, new CustomPanel(), SettingDialog.label("settingsCacheImages", textColor), cacheImagesValue);
        form.addSettingRow(summary, new CustomPanel(), SettingDialog.label("settingsCacheOther", textColor), cacheOtherValue);
        DialogButton refresh = new DialogButton(I18n.getText("refreshTip"), textColor);
        refresh.addActionListener(e -> refreshCacheDetails());
        DialogButton clear = new DialogButton(I18n.getText("settingsClearCache"), textColor);
        clear.addActionListener(e -> {
            boolean started = clearCache.test(() -> {
                if (!form.isDisplayable()) return;
                cacheClearing = false;
                clear.setEnabled(true);
                refresh.setEnabled(true);
                refreshCacheDetails();
            });
            if (!started) return;
            cacheClearing = true;
            if (cacheScan != null) cacheScan.cancel(true);
            clear.setEnabled(false);
            refresh.setEnabled(false);
            cacheScanStatus.setText(I18n.getText("settingsCacheClearing"));
        });
        form.addSettingRow(summary, new CustomPanel(), cacheScanStatus, refresh, clear);
        cacheScanStatus.setForeground(secondaryTextColor);
    }

    void visible(SettingsPage page, Rectangle viewport) {
        if (card.getParent() == page.content && card.isVisible() && viewport.intersects(card.getBounds())
                && !cachePathTextField.getText().trim().equals(measuredCachePath)) refreshCacheDetails();
    }

    void cancel() {
        if (cacheScan != null) cacheScan.cancel(true);
        cacheScan = null;
    }

    // 在后台读取当前缓存目录，避免扫描期间阻塞设置窗口
    private void refreshCacheDetails() {
        if (cacheClearing) return;
        cancel();
        String path = cachePathTextField.getText().trim();
        measuredCachePath = path;
        cacheTotalValue.setText("—");
        cacheImagesValue.setText("—");
        cacheOtherValue.setText("—");
        if (path.isEmpty()) {
            cacheScanStatus.setText(I18n.getText("settingsCacheUnavailable"));
            return;
        }
        cacheScanStatus.setText(I18n.getText("settingsCacheScanning"));
        cacheScan = new SwingWorker<CacheUsage, Void>() {
            @Override
            protected CacheUsage doInBackground() throws IOException {
                return CacheUsage.scan(Paths.get(path));
            }

            @Override
            protected void done() {
                if (cacheScan != this || isCancelled()) return;
                try {
                    CacheUsage usage = get();
                    cacheTotalValue.setText(FileUtil.getUnitString(usage.total()));
                    cacheImagesValue.setText(FileUtil.getUnitString(usage.images()));
                    cacheOtherValue.setText(FileUtil.getUnitString(usage.total() - usage.images()));
                    cacheScanStatus.setText("");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    cacheScanStatus.setText(I18n.getText("settingsCacheUnavailable"));
                }
            }
        };
        cacheScan.execute();
    }
}
