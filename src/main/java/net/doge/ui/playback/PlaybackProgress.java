package net.doge.ui.playback;

import net.doge.i18n.I18n;
import net.doge.playback.PlaybackController;
import net.doge.playback.engine.PlaybackClock;
import net.doge.util.media.DurationUtil;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.slider.CustomSlider;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;
import java.util.function.IntSupplier;

import static net.doge.infra.image.ScaleUtil.scale;

// 时间条只负责显示和预览，松手时将定位交给开始拖动的那一首歌。
public final class PlaybackProgress {
    // 音频和视频共用右端时间，切换期间持续接收最新读数，到完全透明再换字。
    public static final class TimeLabel extends CustomLabel {
        private final OpacityTransition fade = new OpacityTransition(this, this::updateOpacity, 95, 135);
        private boolean displayedTotal = true, targetTotal = true;
        private String latest;

        public TimeLabel(String text) {
            super(text);
        }

        public void display(String text, boolean total) {
            latest = text;
            targetTotal = total;
            if (!isShowing() || ThemeManager.reduceMotion || "--:--".equals(text)) {
                displayedTotal = total;
                fade.jumpTo(false);
            } else fade.transitionTo(displayedTotal != total);
            if (displayedTotal == total && !text.equals(getText())) setText(text);
        }

        // 连续点击时从当前透明度反向，读数仅在完全隐去时切换到另一种格式。
        private void updateOpacity() {
            setOpacity(1 - fade.getProgress());
            if (opacity == 0 && displayedTotal != targetTotal) {
                displayedTotal = targetTotal;
                setText(latest);
                fade.transitionTo(false);
            }
            repaint();
        }
    }

    private final JSlider bar;
    private final JLabel elapsed, end;
    private final PlaybackController controller;
    private final Supplier<PlaybackClock> session;
    private final DoubleConsumer seek;
    private PlaybackController.Binding drag;
    private double duration;
    private boolean showTotal = true;
    private IntSupplier seekStep = () -> 5;

    public void setSeekStep(IntSupplier step) {
        seekStep = step;
    }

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
        if (bar instanceof CustomSlider)
            ((CustomSlider) bar).setTimelineStep(direction -> step(direction * seekStep.getAsInt()));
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
        PlaybackClock current = session.get();
        if (!binding.active(current)) return;
        TimeSliderUI.updateBuffer(bar, current);
        bar.setEnabled(binding.canSeek());
        if (seconds > 0 && Double.isFinite(seconds) && seconds != duration) {
            duration = seconds;
            measure();
        }
        if (!bar.getValueIsAdjusting()) {
            bar.setValue(duration > 0 ? (int) Math.round(position / duration * bar.getMaximum()) : 0);
            elapsed.setText(DurationUtil.format(position));
        }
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
            if (bar instanceof CustomSlider && ((CustomSlider) bar).isCancelling()) return;
            if (started.active(session.get()) && started.canSeek())
                seek.accept(bar.getValue() * duration / bar.getMaximum());
        }
    }

    private void showLabels() {
        double position = bar.getValue() * duration / bar.getMaximum();
        elapsed.setText(DurationUtil.format(position));
        String right = endTime(duration, position, showTotal);
        if (end instanceof TimeLabel label) label.display(right, showTotal);
        else end.setText(right);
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
