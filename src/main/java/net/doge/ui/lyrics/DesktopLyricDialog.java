package net.doge.ui.lyrics;

import net.doge.i18n.I18n;
import net.doge.lyrics.NextLyric;
import net.doge.lyrics.Statement;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.dialog.TipDialog;
import net.doge.ui.widget.dialog.base.BaseDialog;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;

import static net.doge.infra.image.ScaleUtil.scale;

// 桌面窗口只负责显示策略和定位，歌词绘制与工具条各自维护生命周期。
public class DesktopLyricDialog extends BaseDialog {
    public static final int MIN_FONT_SIZE = Fonts.DEFAULT_DESKTOP_LYRIC_SIZE - 20;
    public static final int MAX_FONT_SIZE = Fonts.DEFAULT_DESKTOP_LYRIC_SIZE + 20;
    public final DesktopLyricOptions options = new DesktopLyricOptions();
    private final MainFrame f;
    private final DesktopLyricView view = new DesktopLyricView(options);
    private final DesktopLyricToolbar toolbar;
    private final Drag drag = new Drag();
    private final Timer screens = new Timer(2000, e -> checkScreen());
    private final Timer statusDelay = new Timer(500, e -> showStatus());
    private final Timer statusEnd = new Timer(4000, e -> clearDisplay());
    private final Statement[] beats = {new Statement("•"), new Statement("• •"), new Statement("• • •")};
    private int status = Integer.MIN_VALUE;
    private String track = "";
    private List<Statement> song;
    private LyricProgress current;
    private boolean video, suppressed, through;
    private Rectangle lastArea;

    // 仅歌词区参与窗口命中，工具条单独浮动，不挤占阅读空间。
    public DesktopLyricDialog(MainFrame frame) {
        f = frame;
        setTitle(I18n.getText("lyrics.desktop.title"));
        setAutoRequestFocus(false);
        setContentPane(view);
        toolbar = new DesktopLyricToolbar(this, f, view);
        statusDelay.setRepeats(false);
        statusEnd.setRepeats(false);
        view.addMouseListener(drag);
        view.addMouseMotionListener(drag);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (f.showDesktopLyric) f.toggleDesktopLyrics();
            }
        });
    }

    // 应用桌面选项时保持底边锚点，避免字号改变时歌词向屏幕外延伸。
    public void applyOptions() {
        if (isShowing()) reflow(false);
        refreshVisibility();
        if (status == NextLyric.NOT_EXISTS && !statusDelay.isRunning()) {
            if (options.keepTitle) {
                statusEnd.stop();
                showStatus();
            } else if (current != null && !statusEnd.isRunning()) statusEnd.restart();
        }
    }

    // 根据用户开关和两种临时隐藏状态决定最终可见性。
    public void suppress(boolean hidden) {
        suppressed = hidden;
        refreshVisibility();
    }

    // 全屏视频仅临时隐藏歌词，不改动用户的原始开关。
    public void videoFullscreen(boolean enabled) {
        video = enabled;
        refreshVisibility();
    }

    // 进入隐藏状态后释放位图，重新显示时直接恢复最近一帧。
    public void refreshVisibility() {
        boolean visible = f.showDesktopLyric && !suppressed && !(video && options.hideForVideo);
        if (visible == isVisible()) return;
        if (visible) {
            reflow(true);
            setVisible(true);
            if (current != null) view.update(current);
            updateLock();
            screens.start();
        } else {
            screens.stop();
            toolbar.dismiss();
            setVisible(false);
            view.release();
        }
    }

    // 系统拒绝穿透时仍禁止拖动，并明确告知可用的解锁入口。
    public void updateLock() {
        view.interactive(!f.desktopLyricLocked);
        if (f.desktopLyricLocked) {
            drag.origin = null;
            toolbar.dismiss();
        }
        if (!isDisplayable() || through == f.desktopLyricLocked) return;
        try {
            SwingUtil.setWindowClickThrough(this, f.desktopLyricLocked);
            through = f.desktopLyricLocked;
        } catch (RuntimeException | LinkageError ex) {
            if (through) {
                super.dispose();
                through = false;
                if (f.showDesktopLyric) refreshVisibility();
            }
            new TipDialog(f, I18n.getText("lyrics.desktop.noPass"), true).showDialog();
        }
    }

    // 同步歌词窗口和独立工具条的置顶状态。
    public void updateOnTop() {
        setAlwaysOnTop(f.desktopLyricOnTop);
        toolbar.setAlwaysOnTop(f.desktopLyricOnTop);
    }

    // 刷新主题图标和文字颜色，不重新测量当前歌词。
    public void updateTheme() {
        setTitle(I18n.getText("lyrics.desktop.title"));
        view.refreshColors();
        toolbar.refresh();
    }

    // 保留历史字号范围，并继承热切换后的界面字体。
    public void updateFontSize(int value) {
        f.desktopLyricFontSize = Math.max(MIN_FONT_SIZE, Math.min(MAX_FONT_SIZE, value));
        if (isShowing()) reflow(false);
    }

    // 根据主窗口所在屏幕恢复默认位置，即使已经锁定也可调用。
    public void recenter() {
        options.screen = "";
        options.x = 5000;
        options.y = 10000;
        options.width = 0;
        f.desktopLyricX = f.desktopLyricY = -1;
        reflow(true);
    }

    // 监测拔屏和工作区改变，窗口隐藏后停止轮询。
    private void checkScreen() {
        if (drag.origin != null) return;
        GraphicsConfiguration screen = DesktopLyricPlacement.screen(f, options.screen, getBounds());
        if (!options.screen.equals(screen.getDevice().getIDstring()) || !SwingUtil.usableBounds(screen).equals(lastArea))
            reflow(true);
    }

    // 首次读取兼容旧像素坐标，之后按显示器和相对位置恢复。
    private void reflow(boolean restore) {
        Rectangle legacy = options.screen.isEmpty() && (f.desktopLyricX != -1 || f.desktopLyricY != -1)
                ? new Rectangle(f.desktopLyricX, f.desktopLyricY, scale(420), scale(90)) : null;
        GraphicsConfiguration screen = DesktopLyricPlacement.screen(f, options.screen, legacy);
        Rectangle area = SwingUtil.usableBounds(screen);
        if (!options.screen.isEmpty() && !options.screen.equals(screen.getDevice().getIDstring())) {
            options.x = 5000;
            options.y = 10000;
            restore = true;
        }
        int width = DesktopLyricPlacement.width(area, options.width);
        int height = configure(width);
        Rectangle bounds = DesktopLyricPlacement.restore(area, options, height);
        if (legacy != null && area.intersects(legacy)) bounds.setLocation(legacy.getLocation());
        else if (!restore && getWidth() > 0)
            bounds.setLocation(getX() + (getWidth() - width) / 2, getY() + getHeight() - height);
        position(screen, DesktopLyricPlacement.constrain(area, bounds, false));
        if (current != null && isShowing()) view.update(current);
    }

    // 每次变更宽度或字体只计算一次全曲需要的行高。
    private int configure(int width) {
        int size = f.desktopLyricFontSize > 0 ? f.desktopLyricFontSize : Fonts.DEFAULT_DESKTOP_LYRIC_SIZE;
        return view.configure(song, width, scale(size), Math.max(.2f, Math.min(1f, f.desktopLyricOpacity)));
    }

    // 保存屏幕相对坐标的同时兼容旧版本使用的绝对坐标。
    private void position(GraphicsConfiguration screen, Rectangle bounds) {
        setBounds(bounds);
        validate();
        lastArea = SwingUtil.usableBounds(screen);
        options.screen = screen.getDevice().getIDstring();
        DesktopLyricPlacement.remember(lastArea, bounds, options);
        f.desktopLyricX = bounds.x;
        f.desktopLyricY = bounds.y;
        toolbar.place();
    }

    // 切歌或切换翻译时清除旧提示和缓存。
    public void setSong(List<Statement> lines) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> setSong(lines));
            return;
        }
        song = lines;
        cancelStatus();
        clearDisplay();
        if (isShowing() && lines != null) reflow(false);
    }

    // 只保存当前歌曲可读信息，避免无歌词时反复显示占位文字。
    public void setTrack(String title, String artist) {
        track = title == null ? "" : title + (artist == null || artist.isEmpty() ? "" : " · " + artist);
    }

    // 延迟显示消息避免快速加载或切歌时闪烁。
    public void status(int state) {
        if (status == state) return;
        cancelStatus();
        clearDisplay();
        status = state;
        statusDelay.restart();
    }

    // 纯音乐或无歌词时短暂展示曲名，加载提示保留至请求完成。
    private void showStatus() {
        String value = status == NextLyric.LOADING ? I18n.getText("lyrics.loading")
                : status == NextLyric.BAD_FORMAT ? I18n.getText("lyrics.unsynchronized") : track;
        if (value.isEmpty() || status == Integer.MIN_VALUE) return;
        display(new LyricProgress(new Statement(value), null, 1, 1, true));
        if (status != NextLyric.LOADING && !options.keepTitle) statusEnd.restart();
    }

    // 进入真实歌词时间轴后立即取消消息，不允许旧定时器擦掉新行。
    private void cancelStatus() {
        status = Integer.MIN_VALUE;
        statusDelay.stop();
        statusEnd.stop();
    }

    // 隐藏当前内容，保留已经测量好的窗口大小。
    private void clearDisplay() {
        current = null;
        view.release();
    }

    // 倒计时只在明确的空白间奏中显示，暂停和定位立即取消。
    public void update(LyricProgress value, boolean playing) {
        if (status != Integer.MIN_VALUE) cancelStatus();
        if (options.countdown && playing && !value.seek) {
            double remaining = value.elapsed < 0 ? -value.elapsed : value.line.isEmpty() && value.next != null
                    ? value.next.getTime() - value.line.getTime() - value.elapsed : 0;
            if (remaining > 0 && remaining <= 3) {
                display(new LyricProgress(beats[(int) Math.ceil(remaining) - 1], null, 1, 1, false));
                return;
            }
        }
        display(value);
    }

    // 隐藏时只保留时间，不进行任何字形绘制。
    private void display(LyricProgress value) {
        current = value;
        if (isShowing()) view.update(value);
    }

    // 依据指针所在显示器移动或调整宽度，Shift 拖动时保留纵坐标。
    private final class Drag extends MouseAdapter {
        private Point origin;
        private Rectangle initial;
        private int side;
        private boolean moved;

        // 仅两侧窄边可调整宽度。
        private int edge(int x) {
            return x < scale(14) ? -1 : x >= view.getWidth() - scale(14) ? 1 : 0;
        }

        @Override
        public void mouseMoved(MouseEvent e) {
            if (f.desktopLyricLocked) return;
            view.setCursor(Cursor.getPredefinedCursor(edge(e.getX()) == 0 ? Cursor.MOVE_CURSOR : Cursor.E_RESIZE_CURSOR));
        }

        @Override
        public void mousePressed(MouseEvent e) {
            if (f.desktopLyricLocked || !SwingUtilities.isLeftMouseButton(e)) return;
            origin = e.getLocationOnScreen();
            initial = getBounds();
            side = edge(e.getX());
            moved = false;
            toolbar.hold(true);
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            if (origin == null) return;
            origin = null;
            toolbar.hold(false);
            if (moved && side != 0) reflow(false);
        }

        @Override
        public void mouseDragged(MouseEvent e) {
            if (origin == null || f.desktopLyricLocked) return;
            Point p = e.getLocationOnScreen();
            if (!moved && origin.distance(p) < scale(5)) return;
            moved = true;
            GraphicsConfiguration screen = DesktopLyricPlacement.screen(f, "", new Rectangle(p.x, p.y, 1, 1));
            Rectangle area = SwingUtil.usableBounds(screen);
            Rectangle target = new Rectangle(initial);
            int dx = p.x - origin.x;
            if (side == 0) target.translate(dx, e.isShiftDown() ? 0 : p.y - origin.y);
            else {
                Rectangle safe = DesktopLyricPlacement.safe(area);
                int fixed = side < 0 ? initial.x + initial.width : initial.x;
                int limit = side < 0 ? fixed - safe.x : safe.x + safe.width - fixed;
                int width = Math.min(limit, DesktopLyricPlacement.width(area, Math.max(1, initial.width + side * dx)));
                options.width = target.width = Math.max(1, width);
                if (side < 0) target.x = fixed - target.width;
            }
            position(screen, DesktopLyricPlacement.constrain(area, target, side == 0));
        }
    }
}
