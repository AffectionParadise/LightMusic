package net.doge.ui.playback;

import net.doge.i18n.I18n;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.playback.engine.BufferedRange;
import net.doge.playback.engine.PlaybackClock;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.ui.widget.tooltip.CustomToolTip;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeManager;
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
    private final CustomToolTip readout = new CustomToolTip();
    private final Timer bufferAnimation = new Timer(15, e -> repaintBufferFrame());

    private RadialGradientPaint halo;
    private Color haloColor;
    private PlaybackClock bufferSession;
    private double bufferStart;
    private double bufferAnimationFrom;
    private double bufferAnimationTarget;
    private long bufferAnimationStarted;

    // 时间条按需读取当前时钟和歌词，音量条无需访问播放器。
    private TimeSliderUI(JSlider slider, Window owner, Supplier<? extends PlaybackClock> clock,
                         DoubleFunction<String> lyricAt) {
        super(slider);
        this.clock = clock;
        miniTimeline = owner instanceof MiniDialog && clock != null;
        this.lyricAt = lyricAt;
        isTimeBar = clock != null;
        readout.setComponent(slider);
        readout.setBorder(new HDEmptyBorder(9, 13, 9, 13));
        if (!isTimeBar && slider instanceof CustomSlider) ((CustomSlider) slider).setPageStep(5);
    }

    // 返回滑道副本供浮层和时间标签对齐。
    public Rectangle trackBounds() {
        return new Rectangle(trackRect);
    }

    public static TimeSliderUI music(JSlider slider, Window owner, Supplier<? extends PlaybackClock> clock,
                                     DoubleFunction<String> lyricAt) {
        return new TimeSliderUI(slider, owner, clock, lyricAt);
    }

    // 视频读数保持在视频窗口上方。
    public static TimeSliderUI video(JSlider slider, Window owner, Supplier<? extends PlaybackClock> clock) {
        return new TimeSliderUI(slider, owner, clock, null);
    }

    // 音量预览随实际所在窗口定位，迷你模式和托盘也复用同一套交互。
    public static TimeSliderUI volume(JSlider slider) {
        return new TimeSliderUI(slider, null, null, null);
    }

    // 暂停或拖动时播放位置不动，缓冲范围仍可能变化。
    public static void updateBuffer(JSlider bar, PlaybackClock current) {
        if (!(bar.getUI() instanceof TimeSliderUI)) return;
        TimeSliderUI ui = (TimeSliderUI) bar.getUI();
        BufferedRange range = current == null ? null : current.getBufferedRange();
        if (range == null) range = BufferedRange.EMPTY;
        if (range.getStart() != ui.bufferStart || range.getEnd() != ui.bufferAnimationTarget)
            bar.repaint(ui.trackRect);
    }

    // 时间条稍大，音量条更紧凑，两者保留相同的拖动命中范围。
    @Override
    protected int restingDiameter() {
        return isTimeBar ? 10 : 8;
    }

    @Override
    public void paintThumb(Graphics g) {
        if (!slider.isEnabled()) return;
        ThemeColors colors = ThemeManager.colors();
        Color accent = isTimeBar ? colors.played : colors.slider;
        Thumb bounds = thumbBounds((Graphics2D) g);
        paintHalo(g, accent, bounds);
        paintThumbIcon(g, colors.text, accent, 1f, bounds);
    }

    // 从圆心向外衰减，靠近轨道端点时收短光晕，避免越过组件边界。
    private void paintHalo(Graphics graphics, Color accent, Thumb bounds) {
        double x = bounds.x(), y = bounds.y();
        double edge = Math.min(Math.min(x, slider.getWidth() - x), Math.min(y, slider.getHeight() - y));
        int radius = (int) Math.min(edge, bounds.diameter() / 2 + ScaleUtil.scale(7));
        if (radius <= 0) return;
        if (halo == null || halo.getRadius() != radius || !accent.equals(haloColor)) {
            haloColor = accent;
            halo = new RadialGradientPaint(0, 0, radius, new float[]{0, .34f, .62f, 1},
                    new Color[]{accent, ColorUtil.deriveAlpha(accent, .65f),
                            ColorUtil.deriveAlpha(accent, .24f), ColorUtil.deriveAlpha(accent, 0)});
        }
        var canvas = (Graphics2D) graphics.create();
        try {
            canvas.translate(x, y);
            canvas.setPaint(halo);
            canvas.fillRect(-radius, -radius, 2 * radius, 2 * radius);
        } finally {
            canvas.dispose();
        }
    }

    // 未播放、已缓冲和已播放部分共用同一段滑道。
    @Override
    public void paintTrack(Graphics g) {
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        try {
            ThemeColors colors = ThemeManager.colors();
            int x = trackRect.x, width = trackRect.width;
            int height = ScaleUtil.scale(4 - (miniTimeline ? 1 : 0));
            int y = (int) Math.round(thumbRect.getCenterY() - height / 2d);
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
        if (!Double.isFinite(start) || !Double.isFinite(end) || start < 0 || end > 1 || end <= start) {
            bufferAnimation.stop();
            bufferSession = null;
            bufferStart = bufferAnimationTarget = 0;
            return 0;
        }
        boolean reset = session != bufferSession || start > bufferAnimationTarget || end < bufferStart;
        if (reset || end != bufferAnimationTarget) {
            bufferAnimationFrom = reset ? start : bufferEndAt(now);
            bufferAnimationTarget = end;
            bufferAnimationStarted = now;
            if (!ThemeManager.reduceMotion && slider.isShowing() && bufferAnimationFrom != end) bufferAnimation.start();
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
        hidePreview();
        bufferSession = null;
        super.uninstallUI(c);
    }

    // 预览取实际可定位区间，视频流的起点可以不为零。
    @Override
    protected void preview(MouseEvent event, int value, boolean adjusting) {
        if (trackRect.width <= 0 || !slider.isShowing()) return;
        String text;
        if (isTimeBar) {
            PlaybackClock session = clock.get();
            if (session == null || !session.canSeek()) {
                hidePreview();
                return;
            }
            double start = session.getSeekStartSeconds(), end = session.getSeekEndSeconds();
            if (!Double.isFinite(end) || !(end > start)) {
                hidePreview();
                return;
            }
            double seconds = start + (end - start) * value / slider.getMaximum();
            String lyric = lyricAt == null ? null : lyricAt.apply(seconds);
            text = DurationUtil.format(seconds) + (lyric == null || lyric.isEmpty() ? "" : "\n" + lyric);
        } else text = I18n.getText("player.volume") + " " + value + "%";
        if (!adjusting) {
            slider.setToolTipText(text);
            return;
        }
        // 拖动读数挂在窗口提示层，跨过滑条边界仍然跟随目标值。
        JRootPane root = slider.getRootPane();
        if (root == null) return;
        JLayeredPane layer = root.getLayeredPane();
        Rectangle anchor = SwingUtilities.convertRectangle(slider, trackRect, root);
        anchor.x = SwingUtilities.convertPoint(slider, xPositionForValue(value), 0, root).x;
        anchor.width = 1;
        Rectangle area = CustomToolTip.availableBounds(slider, root, anchor);
        if (area.isEmpty()) return;
        readout.fitToWidth(area.width);
        readout.setTipText(text);
        Dimension size = readout.getPreferredSize();
        int x = Math.max(area.x, Math.min(anchor.x - size.width / 2, area.x + area.width - size.width));
        boolean below = anchor.y - size.height < area.y;
        int y = below ? anchor.y + anchor.height : anchor.y - size.height;
        y = Math.max(area.y, Math.min(y, area.y + area.height - size.height));
        Point location = SwingUtilities.convertPoint(root, x, y, layer);
        if (readout.getParent() != layer) layer.add(readout, JLayeredPane.DRAG_LAYER, 0);
        readout.setPointer(anchor.x - x, below);
        readout.setBounds(location.x, location.y, size.width, size.height);
        readout.repaint();
    }

    @Override
    protected void hidePreview() {
        slider.setToolTipText(null);
        Container layer = readout.getParent();
        if (layer != null) {
            Rectangle area = readout.getBounds();
            layer.remove(readout);
            layer.repaint(area.x, area.y, area.width, area.height);
        }
    }
}
