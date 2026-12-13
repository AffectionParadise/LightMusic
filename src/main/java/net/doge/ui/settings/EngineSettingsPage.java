package net.doge.ui.settings;

import net.doge.playback.engine.MediaNetworkSettings;
import net.doge.playback.engine.gstreamer.GstMediaSession;
import net.doge.ui.playback.PlaybackDiagnosticsView;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.spinner.CustomSpinner;

import java.awt.*;
import java.util.function.Supplier;

// 高级诊断的生命周期及媒体缓冲参数。
final class EngineSettingsPage {
    private final CustomSpinner networkBuffer = new CustomSpinner(4, 1, 64, 1);
    private final CustomSpinner networkBufferSeconds = new CustomSpinner(0, 0, 30, 1);
    private SettingsPage enginePage;
    private PlaybackDiagnosticsView playbackDiagnostics;

    // 引擎信息、缓冲、音频路由和播放错误共用高级页的分组与锚点
    void build(SettingDialog dialog, SettingsPage page, Color textColor, Supplier<GstMediaSession> session) {
        enginePage = page;
        playbackDiagnostics = new PlaybackDiagnosticsView(textColor, session);
        CustomBox engine = dialog.addCard(page, "diagnostics.engine").rows;
        dialog.addSettingRow(engine, new CustomPanel(), SettingDialog.label("audio.info.engineName", textColor), playbackDiagnostics.engineVersion);
        dialog.addSettingRow(engine, new CustomPanel(), SettingDialog.label("diagnostics.pluginCheck", textColor), playbackDiagnostics.scanPlugins);
        addDiagnosticReport(engine, playbackDiagnostics.pluginsScroll);
        dialog.addSettingRow(engine, new CustomPanel(), SettingDialog.label("diagnostics.currentPipeline", textColor), playbackDiagnostics.pipelineState);
        addDiagnosticReport(engine, playbackDiagnostics.pipelineScroll);

        CustomBox buffering = dialog.addCard(page, "diagnostics.bufferingSettings").rows;
        dialog.addDescribedSettingRow(buffering, new CustomPanel(), "settings.networkBuffer.help",
                SettingDialog.label("settings.networkBuffer", textColor), networkBuffer);
        dialog.addDescribedSettingRow(buffering, new CustomPanel(), "settings.bufferSeconds.help",
                SettingDialog.label("settings.bufferSeconds", textColor), networkBufferSeconds);

        CustomBox pipeline = dialog.addCard(page, "diagnostics.audioPipeline").rows;
        dialog.addSettingRow(pipeline, new CustomPanel(), SettingDialog.label("diagnostics.effectsState", textColor));
        addDiagnosticReport(pipeline, playbackDiagnostics.effectsScroll);

        CustomBox diagnostics = dialog.addCard(page, "diagnostics.title").rows;
        dialog.addSettingRow(diagnostics, new CustomPanel(), SettingDialog.label("diagnostics.recentLog", textColor), playbackDiagnostics.copyLog);
        addDiagnosticReport(diagnostics, playbackDiagnostics.logScroll);
    }

    private void addDiagnosticReport(CustomBox box, CustomScrollPane report) {
        report.setMaximumSize(new Dimension(Integer.MAX_VALUE, report.getPreferredSize().height));
        box.add(report);
    }

    void activate(SettingsPage page) {
        if (playbackDiagnostics != null) playbackDiagnostics.setActive(page == enginePage);
    }

    void load(MediaNetworkSettings network) {
        networkBuffer.setValue(network.bufferMiB);
        networkBufferSeconds.setValue(network.bufferSeconds);
    }

    void commit() throws java.text.ParseException {
        networkBuffer.commitEdit();
        networkBufferSeconds.commitEdit();
    }

    int bufferMiB() {
        return networkBuffer.intValue();
    }

    int bufferSeconds() {
        return networkBufferSeconds.intValue();
    }
}
