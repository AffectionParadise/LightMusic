package net.doge.ui.settings;

import net.doge.app.GlobalExecutors;
import net.doge.config.BehaviorConfig;
import net.doge.config.ConfigValues;
import net.doge.download.DownloadNaming;
import net.doge.i18n.I18n;
import net.doge.playback.AudioQuality;
import net.doge.playback.VideoQuality;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.textfield.filter.LimitedDocumentFilter;

// 下载任务、下载质量及歌词选项。
final class DownloadSettingsPage {
    private final CustomPanel autoDownloadLyricPanel = new CustomPanel();
    private final CustomCheckBox autoDownloadLyricCheckBox = new CustomCheckBox(I18n.getText("settings.autoDownloadLyric"));
    private final CustomPanel verbatimTimelinePanel = new CustomPanel();
    private final CustomCheckBox verbatimTimelineCheckBox = new CustomCheckBox(I18n.getText("settings.verbatimTimeline"));
    private final CustomPanel audioDownQualityPanel = new CustomPanel();
    private final CustomLabel audioDownQualityLabel = new CustomLabel(I18n.getText("settings.audioDownloadQuality"));
    private final CustomComboBox<String> audioDownQualityComboBox = new CustomComboBox<>();
    private final CustomPanel videoDownQualityPanel = new CustomPanel();
    private final CustomLabel videoDownQualityLabel = new CustomLabel(I18n.getText("settings.videoDownloadQuality"));
    private final SegmentedControl videoDownQualityOptions = new SegmentedControl(VideoQuality.NAMES);
    private final int maxConcurrentTaskCountLimit = ConfigValues.MAX_TASKS;
    private final CustomPanel maxConcurrentTaskCountPanel = new CustomPanel();
    private final CustomLabel maxConcurrentTaskCountLabel = CustomLabel.formatted("settings.maxConcurrentTaskCount", maxConcurrentTaskCountLimit);
    private final CustomTextField maxConcurrentTaskCountTextField = new CustomTextField(10);

    private final SegmentedControl namingMode = SettingDialog.choices("settings.titleFirst", "settings.artistFirst", "settings.customName");
    private final CustomTextField template = new CustomTextField(20);
    private String customTemplate = DownloadNaming.TITLE_FIRST;

    // 下载音质、任务数量及歌词下载选项
    void build(SettingDialog dialog, SettingsPage page) {
        CustomBox quality = dialog.addCard(page, "settings.mediaQuality").rows;
        dialog.addComboRow(quality, audioDownQualityPanel, audioDownQualityLabel, audioDownQualityComboBox, AudioQuality.NAMES);
        dialog.addSettingRow(quality, videoDownQualityPanel, videoDownQualityLabel, videoDownQualityOptions);
        maxConcurrentTaskCountTextField.setDocumentFilter(new LimitedDocumentFilter(1, maxConcurrentTaskCountLimit));
        dialog.addSettingRow(dialog.addCard(page, "settings.downloadTasks").rows, maxConcurrentTaskCountPanel,
                maxConcurrentTaskCountLabel, maxConcurrentTaskCountTextField);
        CustomBox files = dialog.addCard(page, "settings.downloadNames").rows;
        dialog.addSettingRow(files, new CustomPanel(), new CustomLabel(I18n.getText("settings.nameOrder")), namingMode);
        dialog.addDescribedSettingRow(files, new CustomPanel(), "settings.template.help",
                new CustomLabel(I18n.getText("settings.template")), template);
        namingMode.addChangeListener(e -> {
            if (template.isEnabled()) customTemplate = template.getText();
            int mode = namingMode.getSelectedIndex();
            template.setText(mode == 0 ? DownloadNaming.TITLE_FIRST : mode == 1 ? DownloadNaming.ARTIST_FIRST : customTemplate);
            template.setEnabled(mode == 2);
        });
        dialog.preferences.downloads(dialog, files);
        CustomBox lyrics = dialog.addCard(page, "settings.downloadLyrics").rows;
        dialog.addSettingRow(lyrics, autoDownloadLyricPanel, autoDownloadLyricCheckBox);
        dialog.addDescribedSettingRow(lyrics, verbatimTimelinePanel, "settings.verbatimTimeline.help", verbatimTimelineCheckBox);
    }

    void load(boolean downloadLyric, boolean verbatim, BehaviorConfig settings) {
        DownloadNaming naming = settings.naming;
        namingMode.setSelectedIndex(DownloadNaming.TITLE_FIRST.equals(naming.template) ? 0
                : DownloadNaming.ARTIST_FIRST.equals(naming.template) ? 1 : 2);
        customTemplate = settings.customTemplate;
        template.setText(naming.template);
        template.setEnabled(namingMode.getSelectedIndex() == 2);
        autoDownloadLyricCheckBox.setSelected(downloadLyric);
        verbatimTimelineCheckBox.setSelected(verbatim);
        audioDownQualityComboBox.setSelectedIndex(AudioQuality.downQuality);
        videoDownQualityOptions.setSelectedIndex(VideoQuality.downQuality);
        maxConcurrentTaskCountTextField.setText(String.valueOf(GlobalExecutors.downloadExecutor.getCorePoolSize()));
    }

    CustomTextField templateField() {
        return template;
    }

    boolean validNaming() {
        return namingMode.getSelectedIndex() != 2 || DownloadNaming.valid(template.getText().trim());
    }

    void applyNaming(BehaviorConfig settings) {
        settings.naming = naming();
        String custom = namingMode.getSelectedIndex() == 2 ? settings.naming.template : customTemplate.trim();
        if (DownloadNaming.valid(custom)) settings.customTemplate = custom;
    }

    private DownloadNaming naming() {
        switch (namingMode.getSelectedIndex()) {
            case 0:
                return DownloadNaming.DEFAULT;
            case 1:
                return DownloadNaming.from(DownloadNaming.ARTIST_FIRST);
            default:
                return DownloadNaming.from(template.getText().trim());
        }
    }

    CustomTextField concurrencyField() {
        return maxConcurrentTaskCountTextField;
    }

    boolean autoDownloadLyric() {
        return autoDownloadLyricCheckBox.isSelected();
    }

    boolean verbatimTimeline() {
        return verbatimTimelineCheckBox.isSelected();
    }

    void apply(int concurrency) {
        AudioQuality.downQuality = audioDownQualityComboBox.getSelectedIndex();
        VideoQuality.downQuality = videoDownQualityOptions.getSelectedIndex();
        GlobalExecutors.configureDownloads(concurrency);
    }
}
