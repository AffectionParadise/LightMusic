package net.doge.ui.playback;

import com.alibaba.fastjson2.JSONObject;
import net.doge.config.ConfigValues;
import net.doge.config.keys.PlaybackKeys;
import net.doge.infra.image.GraphicsUtil;
import net.doge.playback.audio.SpectrumFrame;
import net.doge.playback.audio.VisualSpectrumProcessor;
import net.doge.playback.engine.gstreamer.GstMediaSession;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.panel.base.BasePanel;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.util.Arrays;
import java.util.concurrent.*;

import static net.doge.playback.audio.SpectrumConstants.*;

// 显示和布局只在事件线程更新。分析线程最多保留一份尚未处理的采样。
public final class SpectrumPanel extends BasePanel implements ExtendedOpacitySupported {
    private final MainFrame f;
    private final Runnable layoutChanged;
    private final SpectrumPainter painter = new SpectrumPainter(), oldPainter = new SpectrumPainter();
    private final OpacityTransition reveal = new OpacityTransition(this, this::updateReveal);
    private final Timer clock = new Timer(TIMER_INTERVAL, e -> tick());
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(0, 1, 5, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(1), task -> {
        Thread thread = new Thread(task, "spectrum-analysis");
        thread.setDaemon(true);
        return thread;
    }, new ThreadPoolExecutor.DiscardOldestPolicy());
    private final double[] from = new double[ANALYSIS_BANDS], display = new double[ANALYSIS_BANDS];
    private final double[] sampled = new double[ANALYSIS_BANDS], resized = new double[ANALYSIS_BANDS];
    private final double[] last = new double[ANALYSIS_BANDS], peaks = new double[ANALYSIS_BANDS];
    private final long[] peakUntil = new long[ANALYSIS_BANDS];
    private final SpectrumPainter peakPainter = new SpectrumPainter();
    private volatile Analysis latest;
    private Analysis shown;
    private long serial, arrival, resizedAt, switchedAt, shadeAt, lastPaint;
    private int count, style, previousStyle;
    private GstMediaSession source;
    private long generation;
    private boolean requested, revealed;
    private float extendedOpacity = 1;
    private Color shade, prior;
    int response = 1, density = 1, range = 1;
    boolean hold, saving;
    int preview = -1;
    private static final int[] LIMITS = {6000, 10000, 16000};

    // 以下历史只属于分析线程。
    private VisualSpectrumProcessor processor;
    private long processedSerial = -1, processedAt;

    private static final class Analysis {
        final long serial, time;
        final double[] levels;

        Analysis(long serial, long time, double[] levels) {
            this.serial = serial;
            this.time = time;
            this.levels = levels;
        }
    }

    public SpectrumPanel(MainFrame f, Runnable layoutChanged) {
        this.f = f;
        this.layoutChanged = layoutChanged;
        setPreferredSize(new Dimension());
        setMinimumSize(new Dimension());
        setVisible(false);
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing()) reset();
        });
    }

    public void load(JSONObject data) {
        response = ConfigValues.index(data, PlaybackKeys.SPEC_RESPONSE, 1, 3);
        density = ConfigValues.index(data, PlaybackKeys.SPEC_DENSITY, 1, 3);
        range = ConfigValues.index(data, PlaybackKeys.SPEC_RANGE, 1, 3);
        hold = ConfigValues.flag(data, PlaybackKeys.SPEC_HOLD, false);
        saving = ConfigValues.flag(data, PlaybackKeys.SPEC_SAVING, false);
        style = f.currSpecStyle = styleIndex(data.get(PlaybackKeys.SPECTRUM_STYLE));
    }

    public void save(JSONObject data) {
        data.put(PlaybackKeys.SPECTRUM_STYLE, STYLE_IDS[f.currSpecStyle]);
        data.put(PlaybackKeys.SPEC_RESPONSE, response);
        data.put(PlaybackKeys.SPEC_DENSITY, density);
        data.put(PlaybackKeys.SPEC_RANGE, range);
        data.put(PlaybackKeys.SPEC_HOLD, hold);
        data.put(PlaybackKeys.SPEC_SAVING, saving);
    }

    public void setRevealed(boolean active, boolean animate) {
        requested = active;
        if (!active) {
            showBars(false, animate);
            clock.stop();
            worker.getQueue().clear();
        } else if (f.player != null) {
            GstMediaSession current = f.player.getSession();
            SpectrumFrame frame = current == null ? null : current.lastSpectrum();
            if (current == null || !current.supportsSpectrum() || current != source && frame == null) {
                reset();
                showBars(false, animate);
            } else if (frame != null && frame.receivedNanos != arrival) accept(current, frame, frame.magnitudes());
        }
    }

    private void showBars(boolean active, boolean animate) {
        if (revealed == active && animate) return;
        revealed = active;
        if (active) setVisible(true);
        if (animate && !ThemeManager.reduceMotion) reveal.transitionTo(active);
        else reveal.jumpTo(active);
        updateReveal();
    }

    private void updateReveal() {
        float progress = reveal.getProgress();
        int height = Math.round(VIEW_HEIGHT * progress);
        if (getPreferredSize().height != height || isVisible() != (revealed || progress > 0)) {
            setPreferredSize(new Dimension(0, height));
            setMinimumSize(getPreferredSize());
            setVisible(revealed || progress > 0);
            layoutChanged.run();
        }
        repaint();
    }

    public void reset() {
        serial++;
        clock.stop();
        worker.getQueue().clear();
        shown = latest = null;
        source = null;
        count = 0;
        Arrays.fill(display, 0);
        Arrays.fill(peaks, 0);
        Arrays.fill(peakUntil, 0);
        Arrays.fill(from, 0);
        repaint();
    }

    // 背景和 Folia 的分发独立于这个入口。
    public void accept(GstMediaSession session, SpectrumFrame frame, float[] raw) {
        if (!requested || worker.isShutdown() || !f.isShowing() || (f.getExtendedState() & Frame.ICONIFIED) != 0
                || !session.isPlaying() || frame.generation != session.spectrumGeneration()
                || frame.rate <= 0 || System.nanoTime() - frame.receivedNanos > 300_000_000L) return;
        if (source != session || generation != frame.generation) {
            reset();
            source = session;
            generation = frame.generation;
        }
        showBars(true, true);
        long ticket = serial, time = frame.receivedNanos;
        int mode = response, hz = LIMITS[range];
        boolean reduced = ThemeManager.reduceMotion;
        float[] data = raw.clone();
        worker.execute(() -> {
            if (processor == null || processedSerial != ticket || frame.rate != processor.getSampleRate()
                    || time - processedAt > 350_000_000L) {
                processor = new VisualSpectrumProcessor(ANALYSIS_BANDS, 1, frame.rate);
                processedSerial = ticket;
                processedAt = 0;
            }
            processor.configure(mode, reduced, hz);
            double seconds = processedAt == 0 ? UPDATE_INTERVAL : (time - processedAt) / 1e9;
            processedAt = time;
            latest = new Analysis(ticket, time, processor.process(data, seconds));
        });
        arrival = time;
        int interval = reduced ? 80 : saving ? 33 : TIMER_INTERVAL;
        clock.setDelay(interval);
        clock.setInitialDelay(interval);
        if (!clock.isRunning()) clock.start();
    }

    private void tick() {
        GstMediaSession current = f.player.getSession();
        if (!isShowing() || !requested || (f.getExtendedState() & Frame.ICONIFIED) != 0
                || source == null || source != current || (source.isPlayRequested() && generation != source.spectrumGeneration())) {
            reset();
            return;
        }
        long now = System.nanoTime();
        Analysis next = latest;
        if (next != null && next.serial == serial && next != shown) {
            System.arraycopy(display, 0, from, 0, ANALYSIS_BANDS);
            shown = next;
        }
        long age = now - arrival;
        double fade = Math.max(0, Math.min(1, (250_000_000L - age) / 195_000_000d));
        if (shown != null) {
            double mix = ThemeManager.reduceMotion ? 1 : Math.min(1, (now - shown.time) / 36_000_000d);
            for (int i = 0; i < ANALYSIS_BANDS; i++) {
                display[i] = (from[i] + mix * (shown.levels[i] - from[i])) * fade;
                if (!hold || ThemeManager.reduceMotion) continue;
                if (display[i] >= peaks[i]) {
                    peaks[i] = display[i];
                    peakUntil[i] = now + 120_000_000L;
                } else if (now > peakUntil[i]) {
                    peaks[i] = Math.max(display[i], peaks[i] - (now - lastPaint) / 480_000_000d);
                }
                peaks[i] = Math.min(peaks[i], fade);
            }
        }
        lastPaint = now;
        if (fade == 0) {
            reset();
            if (current.isPlaying()) showBars(false, true);
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (reveal.getProgress() <= 0 || getHeight() < 1) return;
        Rectangle track = f.spectrumTrack(this);
        int width = track.width;
        int n = Math.min(ANALYSIS_BANDS, (int) ((width + BAR_GAP) / ((BAR_WIDTH + BAR_GAP) * (density == 0 ? 1.5 : density == 2 ? .75 : 1))));
        if (n < 2) return;
        long now = System.nanoTime();
        boolean reduced = ThemeManager.reduceMotion;
        if (count != n) {
            if (count > 0) SpectrumPainter.resample(last, count, resized, n);
            resizedAt = count == 0 || reduced ? 0 : now;
            count = n;
        }
        SpectrumPainter.resample(display, ANALYSIS_BANDS, sampled, n);
        double mix = Math.min(1, (now - resizedAt) / 120_000_000d);
        for (int i = 0; i < n; i++) last[i] = sampled[i] * mix + resized[i] * (1 - mix);
        int choice = reduced ? GROUND : preview >= 0 ? preview : f.currSpecStyle;
        if (style != choice) {
            previousStyle = style;
            style = choice;
            switchedAt = reduced ? 0 : now;
        }
        Color current = SpectrumPainter.primary();
        if (!current.equals(shade)) {
            prior = shade;
            shade = current;
            shadeAt = now;
        }
        double tint = Math.min(1, (now - shadeAt) / 240_000_000d);
        Color color = prior == null || reduced || tint == 1 ? shade : ColorContrast.mix(prior, shade, tint);
        float alpha = extendedOpacity * reveal.getProgress() * f.specOpacity;
        float blend = Math.min(1, (now - switchedAt) / 140_000_000f);
        Graphics2D g = GraphicsUtil.setup(graphics.create());
        try {
            g.translate(track.x, 0);
            g.scale(1, getHeight() / (double) VIEW_HEIGHT);
            if (blend < 1)
                oldPainter.draw(g, last, n, width, VIEW_HEIGHT, previousStyle, color, f.specGradient, alpha * (1 - blend));
            painter.draw(g, last, n, width, VIEW_HEIGHT, style, color, f.specGradient, alpha * blend);
            if (hold && !reduced) {
                SpectrumPainter.resample(peaks, ANALYSIS_BANDS, sampled, n);
                peakPainter.draw(g, sampled, n, width, VIEW_HEIGHT, CURVE, color, false, alpha * .45f);
            }
        } finally {
            g.dispose();
        }
    }

    @Override
    public float getExtendedOpacity() {
        return extendedOpacity;
    }

    @Override
    public void setExtendedOpacity(float value) {
        extendedOpacity = value;
    }

    @Override
    public void setTreeExtendedOpacity(float value) {
        SwingUtil.setTreeExtendedOpacity(this, value);
    }

    public void shutdown() {
        requested = false;
        reset();
        worker.shutdownNow();
    }
}
