package net.doge.ui.playback;

import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.playback.engine.BufferedRange;
import net.doge.playback.engine.PlaybackClock;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.dialog.TipDialog;
import net.doge.ui.widget.slider.ui.FocuslessSliderUI;
import net.doge.util.core.math.MathUtil;
import net.doge.util.media.DurationUtil;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.function.DoubleFunction;
import java.util.function.Supplier;
import javax.swing.*;

/**
 * @author Doge
 * @description 播放时间条自定义 UI
 * @date 2020/12/13
 */
public class TimeSliderUI extends FocuslessSliderUI {
    private static final long BUFFER_ANIMATION_NANOS = 220_000_000L;

    private final boolean isTimeBar;
    private final boolean miniTimeline;
    private final Supplier<? extends PlaybackClock> clock;
    private final DoubleFunction<String> lyricAt;
    private final TipDialog dialog;
    private final TipDialog lyricDialog;
    private final Timer bufferAnimation = new Timer(15, e -> repaintBufferFrame());

    private boolean drawThumb;
    private PlaybackClock bufferSession;
    private double bufferStart;
    private double bufferAnimationFrom;
    private double bufferAnimationTarget;
    private long bufferAnimationStarted;

    // 时间条按需读取当前时钟和歌词，音量条无需访问播放器。
    private TimeSliderUI(JSlider slider, Window owner, Supplier<? extends PlaybackClock> clock,
                         DoubleFunction<String> lyricAt, boolean onTop) {
        super(slider);
        this.clock = clock;
        miniTimeline = owner instanceof MiniDialog && clock != null;
        this.lyricAt = lyricAt;
        isTimeBar = clock != null;
        dialog = createReadout(owner);
        if (onTop) dialog.setAlwaysOnTop(true);
        lyricDialog = lyricAt == null ? null : createReadout(owner);
    }

    // 歌词预览只在音乐时间条启用。
    public Rectangle trackBounds() {
        return new Rectangle(trackRect);
    }

    public static TimeSliderUI music(JSlider slider, Window owner, Supplier<? extends PlaybackClock> clock,
                                     DoubleFunction<String> lyricAt) {
        return new TimeSliderUI(slider, owner, clock, lyricAt, false);
    }

    // 视频读数保持在视频窗口上方。
    public static TimeSliderUI video(JSlider slider, Window owner, Supplier<? extends PlaybackClock> clock) {
        return new TimeSliderUI(slider, owner, clock, null, true);
    }

    // 两种播放窗口共用音量滑条。
    public static TimeSliderUI volume(JSlider slider, Window owner, boolean onTop) {
        return new TimeSliderUI(slider, owner, null, null, onTop);
    }

    // 滑条读数只提供反馈，显示时不改变主窗口焦点
    private static TipDialog createReadout(Window frame) {
        TipDialog tip = new TipDialog(frame, 0);
        tip.setFocusableWindowState(false);
        tip.setAutoRequestFocus(false);
        return tip;
    }

    @Override
    protected Dimension getThumbSize() {
        return new HDDimension(12, 20);
    }

    /**
     * 自定义把手
     *
     * @param g
     */
    @Override
    public void paintThumb(Graphics g) {
        if (drawThumb) paintThumbIcon(g, 12, 0, ThemeManager.colors().slider, null, 1f);
    }

    /**
     * 自定义滑道
     *
     * @param g
     */
    @Override
    public void paintTrack(Graphics g) {
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        try {
            ThemeColors colors = ThemeManager.colors();
            int x = trackRect.x, width = trackRect.width;
            int height = ScaleUtil.scale((drawThumb || slider.getValueIsAdjusting() ? 6 : 4) - (miniTimeline ? 1 : 0));
            int y = trackRect.y + (trackRect.height - height) / 2;
            int filled = MathUtil.clamp(thumbRect.x + thumbRect.width / 2 - x, 0, width);
            GraphicsUtil.srcOver(canvas, .66f);
            canvas.setColor(colors.track);
            canvas.fillRoundRect(x, y, width, height, height, height);
            if (isTimeBar) {
                int end = (int) Math.round(animatedBufferedEnd() * width);
                int start = Math.max(filled, (int) Math.round(bufferStart * width));
                if (end > start) {
                    GraphicsUtil.srcOver(canvas, .85f);
                    canvas.setColor(colors.buffered);
                    canvas.fillRoundRect(x + start, y, end - start, height, height, height);
                }
            }
            paintFilledTrack(canvas, isTimeBar ? colors.played : colors.slider, x, y, filled, height);
        } finally {
            canvas.dispose();
        }
    }

    // 从当前绘制位置转向新目标，切歌和跳到不相连的缓存区间时从新位置开始
    private double animatedBufferedEnd() {
        PlaybackClock session = clock.get();
        BufferedRange range = session == null ? null : session.getBufferedRange();
        double start = range == null ? 0 : range.getStart();
        double end = range == null ? 0 : range.getEnd();
        long now = System.nanoTime();
        boolean reset = session != bufferSession || start > bufferAnimationTarget || end < bufferStart;
        if (reset || end != bufferAnimationTarget) {
            bufferAnimationFrom = reset ? start : bufferEndAt(now);
            bufferAnimationTarget = end;
            bufferAnimationStarted = now;
            if (slider.isShowing() && bufferAnimationFrom != end) bufferAnimation.start();
            else bufferAnimation.stop();
        }
        bufferSession = session;
        bufferStart = start;
        return bufferEndAt(now);
    }

    // 按实际经过的时间进行平滑插值，避免重绘频率影响过渡速度
    private double bufferEndAt(long now) {
        if (!bufferAnimation.isRunning()) return bufferAnimationTarget;
        double progress = Math.min(1, (double) (now - bufferAnimationStarted) / BUFFER_ANIMATION_NANOS);
        double eased = progress * progress * (3 - 2 * progress);
        return bufferAnimationFrom + (bufferAnimationTarget - bufferAnimationFrom) * eased;
    }

    // 隐藏或过渡结束时停止动画，只重绘时间条的滑道
    private void repaintBufferFrame() {
        if (!slider.isShowing() || System.nanoTime() - bufferAnimationStarted >= BUFFER_ANIMATION_NANOS)
            bufferAnimation.stop();
        if (slider.isShowing()) slider.repaint(trackRect);
    }

    @Override
    public void uninstallUI(JComponent c) {
        bufferAnimation.stop();
        if (lyricAt != null) slider.setToolTipText(null);
        bufferSession = null;
        dialog.dispose();
        if (lyricDialog != null) lyricDialog.dispose();
        super.uninstallUI(c);
    }

    @Override
    protected TrackListener createTrackListener(JSlider slider) {
        return new TrackListener() {
            private double duration() {
                PlaybackClock session = clock.get();
                return session == null ? 0 : session.getDurationSeconds();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                if (lyricAt == null || !slider.isEnabled() || slider.getValueIsAdjusting() || trackRect.width <= 0)
                    return;
                double seconds = duration() * MathUtil.clamp((e.getX() - trackRect.x) / (double) trackRect.width, 0, 1);
                String lyric = lyricAt.apply(seconds);
                slider.setToolTipText(DurationUtil.format(seconds) + (lyric.isEmpty() ? "" : "\n" + lyric));
            }

            private void update(MouseEvent e, boolean showDialog) {
                if (trackRect.width <= 0) return;
                slider.setValueIsAdjusting(true);
                slider.setValue((int) ((double) (e.getX() - trackRect.x) / trackRect.width * slider.getMaximum()));
                if (!showDialog) return;
                if (isTimeBar) {
                    double dSec = duration();
                    String dStr = DurationUtil.format(dSec);
                    double cSec = (double) slider.getValue() / slider.getMaximum() * dSec;
                    String lyric = lyricAt != null ? lyricAt.apply(cSec) : "";
                    dialog.setMessage(String.format("%s / %s", DurationUtil.format(cSec), dStr));
                    if (lyricDialog != null) {
                        lyricDialog.setMessage(SwingText.renderFontFallback(lyric));
                        lyricDialog.updateSize();
                        // 将把手坐标转为屏幕上的坐标，确定歌词对话框位置
                        Point p = new Point(thumbRect.x, thumbRect.y);
                        SwingUtilities.convertPointToScreen(p, slider);
                        lyricDialog.setLocation(p.x - lyricDialog.getWidth() / 2 + thumbRect.width / 2, p.y - lyricDialog.getHeight() - 5);
                    }
                } else dialog.setMessage(I18n.getText("player.volume") + slider.getValue());
                if (!dialog.isShowing()) dialog.showDialog();
                if (lyricDialog != null && lyricDialog.notEmpty() && !lyricDialog.isShowing())
                    lyricDialog.showDialog(false);
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (!slider.isEnabled() || !SwingUtilities.isLeftMouseButton(e)) return;
                if (lyricAt != null) {
                    slider.setToolTipText(null);
                    slider.requestFocusInWindow();
                }
                update(e, false);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (slider.isEnabled() && slider.getValueIsAdjusting()) update(e, true);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                slider.setValueIsAdjusting(false);
                // 鼠标在滑动条之外且松开时不画把手
                if (!trackRect.contains(e.getPoint())) {
                    drawThumb = false;
                    slider.repaint();
                }
                if (dialog.isShowing()) dialog.transitionClose();
                if (lyricDialog != null && lyricDialog.notEmpty() && lyricDialog.isShowing())
                    lyricDialog.transitionClose();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                // 鼠标进入时画出把手
                drawThumb = true;
                slider.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (lyricAt != null) slider.setToolTipText(null);
                // 鼠标退出时且不在拖拽状态不画把手
                if (slider.getValueIsAdjusting()) return;
                drawThumb = false;
                slider.repaint();
            }
        };
    }
}
