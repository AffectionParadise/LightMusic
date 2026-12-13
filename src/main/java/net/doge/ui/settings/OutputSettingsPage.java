package net.doge.ui.settings;

import net.doge.i18n.I18n;
import net.doge.playback.engine.AudioOutputSettings;
import net.doge.playback.engine.gstreamer.AudioDevices;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.spinner.CustomSpinner;

import javax.swing.*;
import java.awt.*;
import java.util.List;

// 音频输出页维护设备列表、选择草稿和格式选项。轮询仅在对话框可见时运行。
final class OutputSettingsPage {
    private static final int[] OUTPUT_RATES = {0, 44100, 48000, 88200, 96000, 176400, 192000};
    private static final int[] OUTPUT_BITS = {0, 16, 24, 32};
    private final CustomComboBox<String> outputDevice = new CustomComboBox<>();
    private final SegmentedControl outputMode = new SegmentedControl(I18n.getText("settings.audioAutoShort"),
            I18n.getText("settings.audioWasapi"), I18n.getText("settings.audioExclusive"));
    private final CustomComboBox<String> outputRate = new CustomComboBox<>();
    private final SegmentedControl outputBits = new SegmentedControl(outputChoices(OUTPUT_BITS, " bit", "settings.audioAutoShort"));
    private final CustomSpinner resampleQuality = new CustomSpinner(4, 0, 10, 1);
    private final CustomCheckBox lowLatency = new CustomCheckBox(I18n.getText("settings.audioLowLatency"));
    private final CustomCheckBox bypassEffects = new CustomCheckBox(I18n.getText("settings.audioBypass"));
    private List<AudioDevices.Device> audioDevices = java.util.Collections.emptyList();
    private boolean offeredWasapi;

    private final Timer watch = new Timer(1000, e -> {
        if (audioDevices != AudioDevices.getDevices() || offeredWasapi != AudioDevices.supportsWasapi()) refresh();
    });

    void watch(boolean active) {
        if (active) watch.start();
        else watch.stop();
    }

    void refresh() {
        refreshAudioDeviceOptions(selectedAudioDevice(), selectedOutputMode());
    }

    AudioOutputSettings snapshot() throws java.text.ParseException {
        resampleQuality.commitEdit();
        return new AudioOutputSettings(selectedAudioDevice(), selectedOutputMode(),
                OUTPUT_RATES[outputRate.getSelectedIndex()], OUTPUT_BITS[outputBits.getSelectedIndex()],
                resampleQuality.intValue(), lowLatency.isSelected(), bypassEffects.isSelected());
    }

    void build(SettingDialog form, SettingsPage page, AudioOutputSettings output, Color textColor) {
        CustomBox device = form.addCard(page, "settings.audioDevice").rows;
        form.addDescribedComboRow(device, new CustomPanel(), "settings.audioDevice.help", SettingDialog.label("settings.audioDevice", textColor), outputDevice);
        form.addDescribedSettingRow(device, new CustomPanel(), "settings.audioExclusiveHint", SettingDialog.label("settings.audioMode", textColor), outputMode);
        form.addDescribedSettingRow(device, new CustomPanel(), "settings.audioLowLatency.help", lowLatency);
        form.addDescribedSettingRow(device, new CustomPanel(), "settings.audioBypass.help", bypassEffects);
        CustomBox format = form.addCard(page, "settings.audioFormat").rows;
        form.addDescribedComboRow(format, new CustomPanel(), "settings.audioRate.help", SettingDialog.label("settings.audioRate", textColor), outputRate,
                outputChoices(OUTPUT_RATES, " Hz", "settings.audioAuto"));
        form.addDescribedSettingRow(format, new CustomPanel(), "settings.audioDepth.help", SettingDialog.label("settings.audioDepth", textColor), outputBits);
        form.addDescribedSettingRow(format, new CustomPanel(), "settings.audioQuality.help", SettingDialog.label("settings.audioQuality", textColor), resampleQuality);
        refreshAudioDeviceOptions(output.deviceId, output.mode);
        outputRate.setSelectedIndex(optionIndex(OUTPUT_RATES, output.rate));
        outputBits.setSelectedIndex(optionIndex(OUTPUT_BITS, output.bits));
        resampleQuality.setValue(output.resampleQuality);
        lowLatency.setSelected(output.lowLatency);
        bypassEffects.setSelected(output.bypass);
    }

    private static String[] outputChoices(int[] values, String unit, String autoKey) {
        String[] options = new String[values.length];
        options[0] = I18n.getText(autoKey);
        for (int i = 1; i < values.length; i++) options[i] = values[i] + unit;
        return options;
    }

    // 刷新设备时保留待应用的选择，移除的端点回到系统默认
    private void refreshAudioDeviceOptions(String deviceId, AudioOutputSettings.Mode mode) {
        audioDevices = AudioDevices.getDevices();
        offeredWasapi = AudioDevices.supportsWasapi();
        DefaultComboBoxModel<String> devices = new DefaultComboBoxModel<>();
        devices.addElement(I18n.getText("settings.audioDefault"));
        int index = 0;
        for (AudioDevices.Device device : audioDevices) {
            devices.addElement(device.name);
            if (device.id.equals(deviceId)) index = devices.getSize() - 1;
        }
        outputDevice.setModel(devices);
        outputDevice.setSelectedIndex(index);
        String unsupported = I18n.getText("settings.audioWasapiUnavailable");
        outputMode.setOptionEnabled(AudioOutputSettings.Mode.WASAPI.ordinal(), offeredWasapi, unsupported);
        outputMode.setOptionEnabled(AudioOutputSettings.Mode.EXCLUSIVE.ordinal(), offeredWasapi, unsupported);
        outputMode.setSelectedIndex(offeredWasapi ? mode.ordinal() : 0);
    }

    private String selectedAudioDevice() {
        int index = outputDevice.getSelectedIndex();
        return index <= 0 ? "" : audioDevices.get(index - 1).id;
    }

    private AudioOutputSettings.Mode selectedOutputMode() {
        return AudioOutputSettings.Mode.values()[Math.max(0, outputMode.getSelectedIndex())];
    }

    private static int optionIndex(int[] options, int value) {
        for (int i = 0; i < options.length; i++) if (options[i] == value) return i;
        return 0;
    }
}
