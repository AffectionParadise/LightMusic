package net.doge.ui.playback;

import net.doge.i18n.I18n;
import net.doge.playback.PlaybackController;
import net.doge.playback.engine.PlaybackClock;
import net.doge.util.media.DurationUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

import static net.doge.infra.image.ScaleUtil.scale;

// 时间条只负责显示和预览，松手时将定位交给开始拖动的那一首歌。
public final class PlaybackProgress {
    private final JSlider bar;
    private final JLabel elapsed, end;
    private final PlaybackController controller;
    private final Supplier<PlaybackClock> session;
    private final DoubleConsumer seek;
    private PlaybackController.Binding drag;
    private double duration;
    private boolean showTotal = true;

    public PlaybackProgress(JSlider bar, JLabel elapsed, JLabel end, PlaybackController controller,
                            Supplier<PlaybackClock> session, DoubleConsumer seek) {
        this.bar = bar;
        this.elapsed = elapsed;
        this.end = end;
        this.controller = controller;
        this.session = session;
        this.seek = seek;
    }

    public void install() {
        end.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        end.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event)) setShowTotal(!showTotal);
            }
        });
        bar.setMaximum(1_000_000);
        bar.setValue(0);
        bar.setEnabled(false);
        bar.setFocusable(true);
        bar.addChangeListener(event -> changed());
        bar.registerKeyboardAction(e -> step(-5), KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), JComponent.WHEN_FOCUSED);
        bar.registerKeyboardAction(e -> step(5), KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), JComponent.WHEN_FOCUSED);
        reset(0);
    }

    public boolean isShowTotal() {
        return showTotal;
    }

    public void setShowTotal(boolean showTotal) {
        this.showTotal = showTotal;
        showLabels();
    }

    public void reset(double seconds) {
        drag = null;
        bar.setValueIsAdjusting(false);
        bar.setEnabled(false);
        bar.setValue(0);
        duration = Double.isFinite(seconds) && seconds > 0 ? seconds : 0;
        measure();
    }

    // 用实际媒体时长换算进度，避免网络接口返回的曲长与播放文件不一致。
    public void update(PlaybackController.Binding binding, double position, double seconds) {
        if (!binding.active(session.get())) return;
        bar.setEnabled(binding.canSeek());
        if (seconds > 0 && Double.isFinite(seconds) && seconds != duration) {
            duration = seconds;
            measure();
        }
        if (!bar.getValueIsAdjusting()) {
            bar.setValue(duration > 0 ? (int) Math.round(position / duration * bar.getMaximum()) : 0);
            elapsed.setText(DurationUtil.format(position));
        }
        bar.repaint();
    }

    private void step(int seconds) {
        PlaybackClock clock = session.get();
        if (clock != null && bar.isEnabled() && !bar.getValueIsAdjusting())
            seek.accept(bar.getValue() * duration / bar.getMaximum() + seconds);
    }

    private void changed() {
        showLabels();
        if (bar.getValueIsAdjusting()) {
            if (drag == null) drag = controller.current();
        } else if (drag != null) {
            PlaybackController.Binding started = drag;
            drag = null;
            if (started.active(session.get()) && started.canSeek())
                seek.accept(bar.getValue() * duration / bar.getMaximum());
        }
    }

    private void showLabels() {
        double position = bar.getValue() * duration / bar.getMaximum();
        elapsed.setText(DurationUtil.format(position));
        end.setText(endTime(duration, position, showTotal));
    }

    public static String endTime(double duration, double position, boolean showTotal) {
        return duration <= 0 ? "--:--" : showTotal ? DurationUtil.format(duration)
                : "−" + DurationUtil.format(Math.max(0, duration - position));
    }

    // 预留负号和最长分钟数，切换剩余时间时两侧保持对称。
    public void measure() {
        bar.getAccessibleContext().setAccessibleName(I18n.getText("player.playbackPosition"));
        measureTimes(elapsed, end, duration);
        showLabels();
    }

    public static void measureTimes(JLabel elapsed, JLabel end, double duration) {
        FontMetrics metrics = end.getFontMetrics(end.getFont());
        Insets insets = end.getInsets();
        String sample = "−" + DurationUtil.format(duration).replaceAll("[1-9]", "0");
        Dimension size = new Dimension(metrics.stringWidth(sample) + insets.left + insets.right + scale(4), metrics.getHeight());
        for (JLabel label : new JLabel[]{elapsed, end}) {
            label.setMinimumSize(size);
            label.setPreferredSize(size);
            label.setMaximumSize(size);
        }
    }
}
