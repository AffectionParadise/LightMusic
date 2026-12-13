package net.doge.ui.settings;

import net.doge.i18n.I18n;
import net.doge.playback.AudioQuality;
import net.doge.playback.PlaybackPreferences;
import net.doge.playback.VideoQuality;
import net.doge.playback.audio.AudioEffectSettings;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.spinner.CustomSpinner;

import java.awt.*;

// 播放质量、切歌、恢复策略和视频偏好的编辑与应用。
final class PlaybackSettingsPage {
    private final SegmentedControl transitionMode = new SegmentedControl(I18n.getText("settings.transitionNormal"),
            I18n.getText("settings.transitionGapless"), I18n.getText("settings.transitionCrossfade"));
    private final CustomSpinner crossfadeSeconds = new CustomSpinner(5, 1, 12, 1);
    private final CustomCheckBox preloadTrack = new CustomCheckBox(I18n.getText("settings.preloadTrack"));
    private final CustomCheckBox smoothPause = new CustomCheckBox(I18n.getText("settings.smoothPause"));
    private final CustomCheckBox fadeStop = new CustomCheckBox(I18n.getText("settings.fadeStop"));
    private final CustomCheckBox replayGain = new CustomCheckBox(I18n.getText("settings.replayGain"));
    private final CustomCheckBox rememberPosition = new CustomCheckBox(I18n.getText("settings.rememberPosition"));
    private final CustomCheckBox autoResume = new CustomCheckBox(I18n.getText("settings.autoResume"));
    private final CustomCheckBox keepEffects = new CustomCheckBox(I18n.getText("settings.keepEffects"));
    private final CustomCheckBox preferLossless = new CustomCheckBox(I18n.getText("settings.preferLossless"));
    private final CustomPanel audioPlayQualityPanel = new CustomPanel();
    private final CustomLabel audioPlayQualityLabel = new CustomLabel(I18n.getText("settings.audioPlaybackQuality"));
    private final CustomComboBox<String> audioPlayQualityComboBox = new CustomComboBox<>();
    private final CustomPanel videoPlayQualityPanel = new CustomPanel();
    private final CustomLabel videoPlayQualityLabel = new CustomLabel(I18n.getText("settings.videoPlaybackQuality"));
    private final CustomComboBox<String> videoPlayQualityComboBox = new CustomComboBox<>();
    private final CustomCheckBox resumeAfterVideo = new CustomCheckBox(I18n.getText("player.resumeAfterVideo"));
    private final CustomPanel videoOnlyPanel = new CustomPanel();
    private final CustomCheckBox videoOnlyCheckBox = new CustomCheckBox(I18n.getText("settings.videoOnly"));
    private final CustomPanel fobPanel = new CustomPanel();
    private final CustomLabel fobLabel = new CustomLabel(I18n.getText("settings.seekInterval"));
    private final CustomComboBox<String> fobComboBox = new CustomComboBox<>();

    // 播放音质与控制
    void build(SettingDialog dialog, SettingsPage page, Color textColor) {
        CustomBox quality = dialog.addCard(page, "settings.playbackQuality").rows;
        dialog.addComboRow(quality, audioPlayQualityPanel, audioPlayQualityLabel, audioPlayQualityComboBox, AudioQuality.NAMES);
        dialog.addDescribedSettingRow(quality, new CustomPanel(), "settings.preferLossless.help", preferLossless);
        dialog.addComboRow(quality, videoPlayQualityPanel, videoPlayQualityLabel, videoPlayQualityComboBox, VideoQuality.NAMES);
        CustomBox controls = dialog.addCard(page, "settings.playbackControls").rows;
        dialog.addSettingRow(controls, videoOnlyPanel, videoOnlyCheckBox);
        dialog.addSettingRow(controls, new CustomPanel(), resumeAfterVideo);

        dialog.addComboRow(controls, fobPanel, fobLabel, fobComboBox, seekIntervals());

        CustomBox transition = dialog.addCard(page, "settings.trackTransition").rows;
        dialog.addDescribedSettingRow(transition, new CustomPanel(), "settings.transitionMode.help", SettingDialog.label("settings.transitionMode", textColor), transitionMode);
        dialog.addSettingRow(transition, new CustomPanel(), SettingDialog.label("settings.crossfadeDuration", textColor), crossfadeSeconds);
        crossfadeSeconds.setEnabled(false);
        transitionMode.addChangeListener(e -> crossfadeSeconds.setEnabled(
                transitionMode.getSelectedIndex() == PlaybackPreferences.Transition.CROSSFADE.ordinal()));
        dialog.addDescribedSettingRow(transition, new CustomPanel(), "settings.preloadTrack.help", preloadTrack);
        dialog.addSettingRow(controls, new CustomPanel(), smoothPause);
        dialog.addSettingRow(controls, new CustomPanel(), fadeStop);
        dialog.addDescribedSettingRow(controls, new CustomPanel(), "settings.replayGain.help", replayGain);
        dialog.addSettingRow(controls, new CustomPanel(), keepEffects);
        CustomBox restore = dialog.addCard(page, "settings.playbackRestore").rows;
        dialog.addSettingRow(restore, new CustomPanel(), rememberPosition);
        dialog.addDescribedSettingRow(restore, new CustomPanel(), "settings.autoResume.help", autoResume);
    }

    // 打开时读取当前播放器，取消后不保留上次草稿。
    void load(PlaybackPreferences playback, boolean lossless, AudioEffectSettings effects) {
        preferLossless.setSelected(lossless);
        audioPlayQualityComboBox.setSelectedIndex(AudioQuality.playQuality);
        videoPlayQualityComboBox.setSelectedIndex(VideoQuality.playQuality);
        transitionMode.setSelectedIndex(playback.transition.ordinal());
        crossfadeSeconds.setValue(playback.fadeSeconds);
        crossfadeSeconds.setEnabled(playback.transition == PlaybackPreferences.Transition.CROSSFADE);
        preloadTrack.setSelected(playback.preload);
        smoothPause.setSelected(playback.smoothPause);
        fadeStop.setSelected(playback.fadeStop);
        rememberPosition.setSelected(playback.rememberPosition);
        autoResume.setSelected(playback.autoResume);
        keepEffects.setSelected(playback.keepEffects);
        replayGain.setSelected(effects.enabled(AudioEffectSettings.Parameter.REPLAY_GAIN));
    }

    void loadControls(boolean onlyVideo, boolean resumeMusic, int seconds) {
        videoOnlyCheckBox.setSelected(onlyVideo);
        resumeAfterVideo.setSelected(resumeMusic);
        fobComboBox.setSelectedIndex(Math.max(0, Math.min(fobComboBox.getItemCount() - 1, seconds / 5 - 1)));
    }

    boolean preferLossless() {
        return preferLossless.isSelected();
    }

    PlaybackPreferences snapshot() throws java.text.ParseException {
        crossfadeSeconds.commitEdit();
        return new PlaybackPreferences(PlaybackPreferences.Transition.values()[transitionMode.getSelectedIndex()],
                crossfadeSeconds.intValue(), preloadTrack.isSelected(), smoothPause.isSelected(), fadeStop.isSelected(),
                rememberPosition.isSelected(), autoResume.isSelected(), keepEffects.isSelected());
    }

    // 所有页面通过校验后才写回播放状态。
    void apply(AudioEffectSettings effects) {
        AudioQuality.playQuality = audioPlayQualityComboBox.getSelectedIndex();
        VideoQuality.playQuality = videoPlayQualityComboBox.getSelectedIndex();
        effects.set(AudioEffectSettings.Parameter.REPLAY_GAIN, replayGain.isSelected() ? 1 : 0);
    }

    boolean videoOnly() {
        return videoOnlyCheckBox.isSelected();
    }

    boolean resumeAfterVideo() {
        return resumeAfterVideo.isSelected();
    }

    int seekSeconds() {
        return (fobComboBox.getSelectedIndex() + 1) * 5;
    }

    void refresh(SettingDialog dialog) {
        dialog.refreshChoices(fobComboBox, seekIntervals());
    }

    private String[] seekIntervals() {
        String[] seconds = new String[12];
        for (int i = 0; i < seconds.length; i++) seconds[i] = ((i + 1) * 5) + I18n.getText("unit.seconds");
        return seconds;
    }
}
