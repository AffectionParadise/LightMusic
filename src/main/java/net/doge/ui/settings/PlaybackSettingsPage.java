package net.doge.ui.settings;

import net.doge.config.BehaviorConfig;
import net.doge.i18n.I18n;
import net.doge.playback.AudioQuality;
import net.doge.playback.PlaybackPreferences;
import net.doge.playback.VideoQuality;
import net.doge.playback.audio.AudioEffectSettings;
import net.doge.ui.playback.video.VideoDialog;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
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
    private final SegmentedControl videoPlayQualityOptions = new SegmentedControl(VideoQuality.NAMES);
    private final CustomCheckBox resumeAfterVideo = new CustomCheckBox(I18n.getText("player.resumeAfterVideo"));
    private final CustomPanel videoOnlyPanel = new CustomPanel();
    private final CustomCheckBox videoOnlyCheckBox = new CustomCheckBox(I18n.getText("settings.videoOnly"));
    private final CustomPanel fobPanel = new CustomPanel();
    private final CustomLabel fobLabel = new CustomLabel(I18n.getText("settings.seekInterval"));
    private final CustomComboBox<String> fobComboBox = new CustomComboBox<>();

    private final CustomComboBox<String> doubleClick = new CustomComboBox<>();
    private final CustomCheckBox skipFailed = new CustomCheckBox(I18n.getText("settings.skipFailed"));
    private final CustomSpinner skipLimit = new CustomSpinner(3, 1, BehaviorConfig.MAX_SKIPS, 1);
    private final CustomComboBox<String> videoSeek = new CustomComboBox<>();
    private final int[] videoIntervals = VideoDialog.seekIntervals();
    private final SegmentedControl musicTime = SettingDialog.choices("settings.totalTime", "settings.remainingTime");
    private final SegmentedControl videoTime = SettingDialog.choices("settings.totalTime", "settings.remainingTime");

    // 播放音质与控制
    void build(SettingDialog dialog, SettingsPage page, Color textColor,
               AudioEffectSettings currentEffects, Runnable openEffects) {
        CustomBox quality = dialog.addCard(page, "settings.playbackQuality").rows;
        dialog.addComboRow(quality, audioPlayQualityPanel, audioPlayQualityLabel, audioPlayQualityComboBox, AudioQuality.NAMES);
        dialog.addDescribedSettingRow(quality, new CustomPanel(), "settings.preferLossless.help", preferLossless);
        dialog.addSettingRow(quality, videoPlayQualityPanel, videoPlayQualityLabel, videoPlayQualityOptions);
        CustomBox controls = dialog.addCard(page, "settings.playbackControls").rows;
        dialog.addSettingRow(controls, videoOnlyPanel, videoOnlyCheckBox);
        dialog.addSettingRow(controls, new CustomPanel(), resumeAfterVideo);

        dialog.addComboRow(controls, fobPanel, fobLabel, fobComboBox, seekIntervals());
        dialog.addComboRow(controls, new CustomPanel(), SettingDialog.label("settings.videoSeek", textColor),
                videoSeek, videoIntervals());
        dialog.addSettingRow(controls, new CustomPanel(), SettingDialog.label("settings.musicTime", textColor), musicTime);
        dialog.addSettingRow(controls, new CustomPanel(), SettingDialog.label("settings.videoTime", textColor), videoTime);

        CustomBox queue = dialog.addCard(page, "settings.queueBehavior").rows;
        dialog.addDescribedComboRow(queue, new CustomPanel(), "settings.doubleClick.help",
                SettingDialog.label("settings.doubleClick", textColor), doubleClick, queueChoices());
        dialog.addDescribedSettingRow(queue, new CustomPanel(), "settings.skipFailed.help", skipFailed);
        dialog.addSettingRow(queue, new CustomPanel(), SettingDialog.label("settings.skipLimit", textColor), skipLimit);
        skipFailed.addItemListener(e -> skipLimit.setEnabled(skipFailed.isSelected()));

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
        DialogButton effects = new DialogButton(I18n.getText("action.open"), textColor);
        effects.addActionListener(e -> {
            boolean before = currentEffects.enabled(AudioEffectSettings.Parameter.REPLAY_GAIN);
            openEffects.run();
            boolean after = currentEffects.enabled(AudioEffectSettings.Parameter.REPLAY_GAIN);
            if (before != after) replayGain.setSelected(after);
        });
        dialog.addDescribedSettingRow(controls, new CustomPanel(), "settings.livePanel.help",
                SettingDialog.label("effects.title", textColor), effects);
        CustomBox restore = dialog.addCard(page, "settings.playbackRestore").rows;
        dialog.addSettingRow(restore, new CustomPanel(), rememberPosition);
        dialog.addDescribedSettingRow(restore, new CustomPanel(), "settings.autoResume.help", autoResume);
    }

    // 打开时读取当前播放器，取消后不保留上次草稿。
    void load(PlaybackPreferences playback, boolean lossless, AudioEffectSettings effects) {
        preferLossless.setSelected(lossless);
        audioPlayQualityComboBox.setSelectedIndex(AudioQuality.playQuality);
        videoPlayQualityOptions.setSelectedIndex(VideoQuality.playQuality);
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

    void loadControls(BehaviorConfig behavior, boolean videoOnly, boolean resume,
                      int musicSeconds, int videoSeconds, boolean musicTotal, boolean videoTotal) {
        videoOnlyCheckBox.setSelected(videoOnly);
        resumeAfterVideo.setSelected(resume);
        fobComboBox.setSelectedIndex(Math.max(0, Math.min(fobComboBox.getItemCount() - 1, musicSeconds / 5 - 1)));
        videoSeek.setSelectedIndex(1);
        for (int i = 0; i < videoIntervals.length; i++)
            if (videoSeconds == videoIntervals[i]) videoSeek.setSelectedIndex(i);
        musicTime.setSelectedIndex(musicTotal ? 0 : 1);
        videoTime.setSelectedIndex(videoTotal ? 0 : 1);
        doubleClick.setSelectedIndex(behavior.doubleClick.ordinal());
        skipFailed.setSelected(behavior.skipFailed);
        skipLimit.setEnabled(behavior.skipFailed);
        skipLimit.setValue(behavior.skipLimit);
    }

    boolean preferLossless() {
        return preferLossless.isSelected();
    }

    PlaybackPreferences snapshot() throws java.text.ParseException {
        if (crossfadeSeconds.isEnabled()) crossfadeSeconds.commitEdit();
        if (skipFailed.isSelected()) skipLimit.commitEdit();
        return new PlaybackPreferences(PlaybackPreferences.Transition.values()[transitionMode.getSelectedIndex()],
                crossfadeSeconds.intValue(), preloadTrack.isSelected(), smoothPause.isSelected(), fadeStop.isSelected(),
                rememberPosition.isSelected(), autoResume.isSelected(), keepEffects.isSelected());
    }

    // 所有页面通过校验后才写回播放状态。
    boolean apply(AudioEffectSettings effects) {
        AudioQuality.playQuality = audioPlayQualityComboBox.getSelectedIndex();
        VideoQuality.playQuality = videoPlayQualityOptions.getSelectedIndex();
        if (effects.enabled(AudioEffectSettings.Parameter.REPLAY_GAIN) == replayGain.isSelected()) return false;
        effects.set(AudioEffectSettings.Parameter.REPLAY_GAIN, replayGain.isSelected() ? 1 : 0);
        return true;
    }

    boolean videoOnly() {
        return videoOnlyCheckBox.isSelected();
    }

    boolean resumeAfterVideo() {
        return resumeAfterVideo.isSelected();
    }

    int musicSeekSeconds() {
        return (fobComboBox.getSelectedIndex() + 1) * 5;
    }

    int videoSeekSeconds() {
        return videoIntervals[videoSeek.getSelectedIndex()];
    }

    boolean musicTotal() {
        return musicTime.getSelectedIndex() == 0;
    }

    boolean videoTotal() {
        return videoTime.getSelectedIndex() == 0;
    }

    void applyControls(BehaviorConfig behavior) {
        behavior.doubleClick = BehaviorConfig.QueueMode.values()[doubleClick.getSelectedIndex()];
        behavior.skipFailed = skipFailed.isSelected();
        behavior.skipLimit = skipLimit.intValue();
    }

    void refresh(SettingDialog dialog) {
        dialog.refreshChoices(fobComboBox, seekIntervals());
        dialog.refreshChoices(videoSeek, videoIntervals());
        dialog.refreshChoices(doubleClick, queueChoices());
    }

    private String[] queueChoices() {
        return new String[]{I18n.getText("settings.queueSource"), I18n.getText("settings.queueReplace"),
                I18n.getText("settings.queueNext"), I18n.getText("settings.queueAppend")};
    }

    private String[] videoIntervals() {
        String[] labels = new String[videoIntervals.length];
        for (int i = 0; i < labels.length; i++) labels[i] = videoIntervals[i] + I18n.getText("unit.seconds");
        return labels;
    }

    private String[] seekIntervals() {
        String[] seconds = new String[12];
        for (int i = 0; i < seconds.length; i++) seconds[i] = ((i + 1) * 5) + I18n.getText("unit.seconds");
        return seconds;
    }
}
