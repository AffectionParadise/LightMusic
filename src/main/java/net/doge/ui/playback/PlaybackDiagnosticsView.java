package net.doge.ui.playback;

import net.doge.playback.audio.SpectrumFrame;
import net.doge.playback.engine.gstreamer.GstDiagnostics;
import net.doge.playback.engine.gstreamer.GstMediaSession;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.textarea.CustomTextArea;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

import static net.doge.i18n.I18n.getText;

/**
 * 设置页的诊断读数，只在该页打开时刷新当前会话。
 */
public final class PlaybackDiagnosticsView {
    public final CustomLabel engineVersion;
    public final CustomLabel pipelineState;
    public final DialogButton scanPlugins;
    public final DialogButton copyLog;
    public final CustomScrollPane pluginsScroll, pipelineScroll, effectsScroll, logScroll;
    private final CustomTextArea plugins, pipeline, effects, log;
    private final Supplier<GstMediaSession> currentSession;
    private final Timer refresh = new Timer(1500, event -> refresh());
    private GstMediaSession lastSession;
    private boolean reading, scanned;
    private SwingWorker<GstDiagnostics.Engine, Void> worker;

    public PlaybackDiagnosticsView(Color textColor, Supplier<GstMediaSession> currentSession) {
        this.currentSession = currentSession;
        engineVersion = new CustomLabel(getText("common.unknown"));
        engineVersion.setForeground(textColor);
        pipelineState = new CustomLabel(getText("common.unknown"));
        pipelineState.setForeground(textColor);
        scanPlugins = new DialogButton(getText("diagnostics.scanPlugins"), textColor);
        scanPlugins.addActionListener(event -> scan());
        copyLog = new DialogButton(getText("diagnostics.copyLog"), textColor);
        copyLog.addActionListener(event -> {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(GstDiagnostics.recentLog()), null);
        });
        plugins = textArea(textColor);
        pipeline = textArea(textColor);
        effects = textArea(textColor);
        log = textArea(textColor);
        pluginsScroll = scroll(plugins, 155);
        pipelineScroll = scroll(pipeline, 155);
        effectsScroll = scroll(effects, 170);
        logScroll = scroll(log, 175);
    }

    private static CustomTextArea textArea(Color color) {
        CustomTextArea area = new CustomTextArea(5, 36);
        area.setEditable(false);
        area.setForeground(color);
        return area;
    }

    private static CustomScrollPane scroll(CustomTextArea area, int height) {
        CustomScrollPane pane = new CustomScrollPane(area);
        pane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setPreferredSize(new HDDimension(160, height));
        return pane;
    }

    public void setActive(boolean active) {
        if (active) {
            refresh.start();
            refresh();
            if (!scanned) scan();
        } else refresh.stop();
    }

    // 插件加载可能涉及磁盘访问，由后台线程执行
    private void scan() {
        if (worker != null) return;
        scanPlugins.setEnabled(false);
        updateText(plugins, getText("diagnostics.scanning"));
        worker = new SwingWorker<GstDiagnostics.Engine, Void>() {
            @Override
            protected GstDiagnostics.Engine doInBackground() {
                return GstDiagnostics.inspectEngine();
            }

            @Override
            protected void done() {
                worker = null;
                scanned = true;
                scanPlugins.setEnabled(true);
                try {
                    showEngine(get());
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException failure) {
                    engineVersion.setText(getText("common.unknown"));
                    updateText(plugins, getText("diagnostics.engineUnavailable"));
                }
                refreshLog();
            }
        };
        worker.execute();
    }

    private void showEngine(GstDiagnostics.Engine engine) {
        engineVersion.setText(engine.version);
        StringBuilder report = new StringBuilder();
        report.append(getText("diagnostics.pluginMissing")).append(" (").append(engine.missing.size()).append(")\n");
        if (!engine.missing.isEmpty()) report.append(String.join(", ", engine.missing)).append('\n');
        report.append('\n').append(getText("diagnostics.pluginUnloadable")).append(" (").append(engine.unloadable.size()).append(")\n");
        if (!engine.unloadable.isEmpty()) report.append(String.join(", ", engine.unloadable)).append('\n');
        report.append('\n').append(getText("diagnostics.pluginAvailable")).append(" (").append(engine.available.size()).append(")\n");
        engine.available.forEach((factory, plugin) -> {
            report.append(factory);
            if (!plugin.isEmpty()) report.append("  ·  ").append(plugin);
            report.append('\n');
        });
        updateText(plugins, report.toString().trim());
    }

    private void refresh() {
        refreshLog();
        GstMediaSession session = currentSession.get();
        if (lastSession != session || pipeline.getText().isEmpty()) {
            lastSession = session;
            pipelineState.setText(getText("common.unknown"));
            updateText(pipeline, getText(session == null ? "diagnostics.noPipeline" : "diagnostics.readingPipeline"));
            updateText(effects, getText(session == null ? "diagnostics.noPipeline" : "diagnostics.readingPipeline"));
        }
        if (session == null || reading) return;
        reading = true;
        session.readDiagnostics(snapshot -> {
            reading = false;
            if (refresh.isRunning() && session == currentSession.get()) showSession(snapshot);
        });
    }

    private void showSession(GstDiagnostics.Session snapshot) {
        if (snapshot == null) {
            pipelineState.setText(getText("common.unknown"));
            updateText(pipeline, getText("diagnostics.pipelineUnavailable"));
            updateText(effects, getText("diagnostics.pipelineUnavailable"));
            return;
        }
        String state = snapshot.failed ? getText("diagnostics.failed") : snapshot.buffering && snapshot.requested
                ? getText("diagnostics.buffering") : snapshot.state.toString();
        String context = state + "  ·  " + String.format(Locale.ROOT, "%.2f s", snapshot.position);
        pipelineState.setText(context);
        SpectrumFrame sample = lastSession == null ? null : lastSession.lastSpectrum();
        String spectrumState = lastSession == null || !lastSession.supportsSpectrum() ? getText("diagnostics.pluginMissing")
                : sample == null || sample.rate <= 0 ? getText("common.unknown") : sample.rate + " Hz · "
                + Math.max(0, (System.nanoTime() - sample.receivedNanos) / 1_000_000) + " ms";
        updateText(pipeline, snapshot.pipeline + "\n" + getText("theme.role.spectrum") + " · " + spectrumState);
        if (!snapshot.prepared) {
            updateText(effects, getText("diagnostics.noNegotiatedAudio"));
            return;
        }
        StringBuilder report = new StringBuilder();
        report.append(getText("effects.speedMultiplier")).append("  ·  ");
        report.append(Double.isFinite(snapshot.speed) ? String.format(Locale.ROOT, "%.2f×", snapshot.speed) : getText("common.unknown"));
        if (snapshot.outputBypass) report.append('\n').append(getText("diagnostics.outputBypass"));
        snapshot.effects.forEach((effect, status) -> {
            String key;
            switch (status) {
                case ACTIVE:
                    key = "diagnostics.effectActive";
                    break;
                case BYPASSED:
                    key = "diagnostics.effectBypassed";
                    break;
                default:
                    key = "diagnostics.effectUnavailable";
            }
            report.append('\n').append(getText(effect)).append("  ·  ").append(getText(key));
        });
        updateText(effects, report.toString());
    }

    private void refreshLog() {
        String recent = GstDiagnostics.recentLog();
        updateText(log, recent.isEmpty() ? getText("diagnostics.noLog") : recent);
        copyLog.setEnabled(!recent.isEmpty());
    }

    private static void updateText(CustomTextArea area, String text) {
        if (text.equals(area.getText())) return;
        area.setText(text);
        area.setCaretPosition(0);
    }
}
