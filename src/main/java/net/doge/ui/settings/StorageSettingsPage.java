package net.doge.ui.settings;

import net.doge.config.ConfigValues;
import net.doge.i18n.I18n;
import net.doge.infra.io.FileUtil;
import net.doge.platform.SimplePath;
import net.doge.playback.PlaybackPreferences;
import net.doge.playback.engine.AudioOutputSettings;
import net.doge.playback.engine.MediaNetworkSettings;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.spinner.CustomSpinner;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.textfield.filter.LimitedDocumentFilter;

import java.awt.*;
import java.io.File;
import java.util.function.Predicate;

// 网络、缓存、目录及备份设置的视图和目录校验。
final class StorageSettingsPage {
    private final CustomSpinner networkRetries = new CustomSpinner(2, 0, 5, 1);
    private final CustomSpinner networkTimeout = new CustomSpinner(15, 3, 120, 1);
    private final CustomTextField networkProxy = new CustomTextField(20);
    private final CustomCheckBox mediaDiskCache = new CustomCheckBox(I18n.getText("settings.mediaDiskCache"));
    private CacheDetailsCard cacheDetails;
    private final CustomPanel musicDownPanel = new CustomPanel();
    private final CustomLabel musicDownLabel = new CustomLabel(I18n.getText("settings.musicDirectory"));
    private final CustomTextField musicDownPathTextField = new CustomTextField(20);
    private final CustomPanel mvDownPanel = new CustomPanel();
    private final CustomLabel mvDownLabel = new CustomLabel(I18n.getText("settings.videoDirectory"));
    private final CustomTextField mvDownPathTextField = new CustomTextField(20);
    private final CustomPanel cachePanel = new CustomPanel();
    private final CustomLabel cacheLabel = new CustomLabel(I18n.getText("settings.cache"));
    private final CustomTextField cachePathTextField = new CustomTextField(20);
    private final int maxCacheSizeLimit = ConfigValues.MAX_CACHE_MB;
    private final CustomPanel maxCacheSizePanel = new CustomPanel();
    private final CustomLabel maxCacheSizeLabel = CustomLabel.formatted("settings.maxCacheSize", maxCacheSizeLimit);
    private final CustomTextField maxCacheSizeTextField = new CustomTextField(10);

    // 缓存配置、实际占用和播放列表备份依次排列
    void build(SettingDialog dialog, SettingsPage page, Color textColor, Color secondaryTextColor,
               Predicate<Runnable> clearCache) {
        CustomBox network = dialog.addCard(page, "settings.mediaNetwork").rows;
        dialog.addDescribedSettingRow(network, new CustomPanel(), "settings.networkRetries.help",
                SettingDialog.label("settings.networkRetries", textColor), networkRetries);
        dialog.addDescribedSettingRow(network, new CustomPanel(), "settings.networkTimeout.help",
                SettingDialog.label("settings.networkTimeout", textColor), networkTimeout);
        dialog.addDescribedSettingRow(network, new CustomPanel(), "settings.networkProxy.help",
                SettingDialog.label("settings.networkProxy", textColor), networkProxy);
        CustomBox cache = dialog.addCard(page, "settings.mediaCache").rows;
        dialog.addDescribedSettingRow(cache, new CustomPanel(), "settings.mediaDiskCache.help", mediaDiskCache);
        dialog.addDirectoryRow(cache, cachePanel, cacheLabel, cachePathTextField);
        maxCacheSizeTextField.setDocumentFilter(new LimitedDocumentFilter(0, maxCacheSizeLimit));
        dialog.addDescribedSettingRow(cache, maxCacheSizePanel, "settings.maxCacheSize.help", maxCacheSizeLabel, maxCacheSizeTextField);
        dialog.preferences.cache(dialog, cache);
        CustomBox downloads = dialog.addCard(page, "settings.downloadDirectories").rows;
        dialog.addDirectoryRow(downloads, musicDownPanel, musicDownLabel, musicDownPathTextField);
        dialog.addDirectoryRow(downloads, mvDownPanel, mvDownLabel, mvDownPathTextField);

        cacheDetails = new CacheDetailsCard(dialog, dialog.addCard(page, "settings.cacheDetails"), cachePathTextField,
                textColor, secondaryTextColor, clearCache);
        dialog.addBackupCard(page);
    }

    void visible(SettingsPage page, Rectangle visible) {
        if (cacheDetails != null) cacheDetails.visible(page, visible);
    }

    void cancel() {
        if (cacheDetails != null) cacheDetails.cancel();
    }

    void load(MediaNetworkSettings network, long cacheLimit) {
        musicDownPathTextField.setText(new File(SimplePath.downloadMusicPath).getAbsolutePath());
        mvDownPathTextField.setText(new File(SimplePath.downloadMvPath).getAbsolutePath());
        cachePathTextField.setText(new File(SimplePath.cachePath).getAbsolutePath());
        maxCacheSizeTextField.setText(String.valueOf(cacheLimit));
        networkRetries.setValue(network.retries);
        networkTimeout.setValue(network.timeout);
        networkProxy.setText(network.proxy);
        mediaDiskCache.setSelected(network.diskCache);
    }

    MediaNetworkSettings snapshot(EngineSettingsPage engine, boolean lossless) throws java.text.ParseException {
        networkRetries.commitEdit();
        networkTimeout.commitEdit();
        return new MediaNetworkSettings(networkRetries.intValue(), networkTimeout.intValue(),
                engine.bufferMiB(), engine.bufferSeconds(), networkProxy.getText(), mediaDiskCache.isSelected(), lossless);
    }

    boolean validProxy(SettingDialog dialog) {
        return MediaNetworkSettings.validProxy(networkProxy.getText())
                || dialog.showInvalidSetting("settings.networkInvalidProxy", networkProxy);
    }

    SettingsDraft draft(String tasks, String history, String searches, MediaNetworkSettings network,
                        PlaybackPreferences playback, AudioOutputSettings output) {
        return new SettingsDraft(musicDownPathTextField.getText(), mvDownPathTextField.getText(),
                cachePathTextField.getText(), maxCacheSizeTextField.getText(), tasks, history, searches, network, playback, output);
    }

    boolean validDirectories(SettingDialog dialog, SettingsDraft draft) {
        if (!draft.music.isDirectory())
            return dialog.showInvalidSetting("settings.invalid.musicDirectory", musicDownPathTextField);
        if (!draft.video.isDirectory())
            return dialog.showInvalidSetting("settings.invalid.videoDirectory", mvDownPathTextField);
        if (!draft.cache.isDirectory()) return dialog.showInvalidSetting("settings.invalid.cache", cachePathTextField);
        if (draft.cacheMiB < 0)
            return dialog.showInvalidSetting("settings.invalid.maxCacheSize", maxCacheSizeTextField);
        return true;
    }

    boolean applyDirectories(long previousLimit, SettingsDraft draft) {
        SimplePath.downloadMusicPath = draft.music.getAbsolutePath();
        SimplePath.downloadMvPath = draft.video.getAbsolutePath();
        long cacheLimit = draft.cacheMiB;
        boolean cacheChanged = previousLimit != cacheLimit || !new File(SimplePath.cachePath).getAbsoluteFile().equals(draft.cache.getAbsoluteFile());
        SimplePath.cachePath = draft.cache.getAbsolutePath();
        FileUtil.mkDir(SimplePath.getImageCacheDirectory());
        return cacheChanged;
    }
}
