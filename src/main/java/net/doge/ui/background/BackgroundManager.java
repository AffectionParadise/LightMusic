package net.doge.ui.background;

import com.alibaba.fastjson2.JSONObject;
import net.doge.config.ConfigValues;
import net.doge.config.keys.AppearanceKeys;
import net.doge.infra.image.ImageUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.infra.log.LogUtil;
import net.doge.platform.window.WindowEffects;
import net.doge.ui.background.animation.BackgroundAnimator;
import net.doge.ui.background.animation.BackgroundAnimator.Pose;
import net.doge.ui.background.renderer.Artwork;
import net.doge.ui.theme.Colors;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.panel.GlobalPanel;
import net.doge.ui.widget.panel.WindowSurface;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.image.BufferedImage;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static net.doge.ui.background.BackgroundSettings.Motion.*;
import static net.doge.ui.background.BackgroundSettings.Param.*;

// 所有状态切换均在 EDT 完成，后台只保留最新的一次渲染请求。
public final class BackgroundManager {
    private final GlobalPanel panel;
    private final BooleanSupplier playing;
    private final Runnable refreshWindows;
    private final BackgroundCache cache = new BackgroundCache();
    private final BackgroundAnimator playback = new BackgroundAnimator();
    private BackgroundAnimator animator = playback;
    private final BackgroundTransition transition = new BackgroundTransition();
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(1, 1, 15, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(1), task -> {
        Thread thread = new Thread(task, "LightMusic background");
        thread.setDaemon(true);
        thread.setPriority(Thread.NORM_PRIORITY - 1);
        return thread;
    }, new ThreadPoolExecutor.DiscardOldestPolicy());
    private final Timer timer = new Timer(16, e -> tick());
    private volatile BackgroundProfiles profiles = new BackgroundProfiles();
    private boolean systemGlass, glassUpdatePending;
    private Color windowBackground;
    private volatile BufferedImage album, base, dialogBase;
    private volatile BackgroundScene scene = BackgroundScene.MAIN;
    private volatile long revision;
    private BackgroundScene editing;
    private BackgroundSettings draft, active;
    private BackgroundSnapshot snapshot;
    private JComponent preview;
    private long lastFrame;
    private boolean rendering, moving, animated, loading;
    private volatile BackgroundAnimator audioTarget;
    private int width, height;

    public BackgroundManager(GlobalPanel panel, BooleanSupplier playing, Runnable refreshWindows) {
        this.panel = panel;
        this.playing = playing;
        this.refreshWindows = refreshWindows;
        worker.allowCoreThreadTimeOut(true);
        panel.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0) return;
            visibilityChanged();
            // 从迷你模式返回时主窗口会重新创建原生句柄。
            if (panel.isShowing() && (systemGlass || panel.isSystemGlass()))
                SwingUtilities.invokeLater(() -> updateSystemGlass(true));
        });
    }

    public void load(JSONObject config) {
        profiles = BackgroundProfiles.load(config);
        systemGlass = ConfigValues.flag(config, AppearanceKeys.SYSTEM_GLASS, false);
    }

    public void save(JSONObject config) {
        profiles.save(config);
        config.put(AppearanceKeys.SYSTEM_GLASS, systemGlass);
    }

    public boolean isSystemGlassEnabled() {
        return systemGlass;
    }

    // 从桌面歌词打开设置时，主窗口可能尚未显示。此时只保存选择，显示后再应用。
    public boolean setSystemGlass(boolean enabled) {
        if (systemGlass == enabled) return true;
        systemGlass = enabled;
        updateSystemGlass(false);
        if (enabled && panel.isShowing() && !panel.isSystemGlass()) {
            systemGlass = false;
            return false;
        }
        return true;
    }

    // 恢复焦点时重新检查系统透明度、辅助功能与合成器，保留用户偏好。
    public void refreshSystemGlass() {
        if (systemGlass || panel.isSystemGlass()) updateSystemGlass(WindowEffects.linux());
    }

    // 合并最大化和尺寸变更事件，避免在布局或播放动画中访问原生窗口。
    public void glassBoundsChanged() {
        if (!panel.isSystemGlass() || glassUpdatePending) return;
        glassUpdatePending = true;
        SwingUtilities.invokeLater(() -> {
            glassUpdatePending = false;
            if (panel.isSystemGlass()) updateSystemGlass(true);
        });
    }

    private void updateSystemGlass(boolean reapply) {
        Window window = SwingUtilities.getWindowAncestor(panel);
        if (!(window instanceof JFrame) || (systemGlass && !window.isShowing())) return;
        JFrame frame = (JFrame) window;
        boolean active = panel.isSystemGlass();
        boolean enable = systemGlass && frame.isUndecorated() && WindowEffects.canRequestGlass(frame);
        if (enable == active && (!enable || !reapply)) return;
        if (enable) {
            if (!active) windowBackground = frame.getBackground();
            try {
                if (frame.isOpaque()) frame.setBackground(Colors.TRANSPARENT);
                enable = WindowSurface.applyGlass(frame, true);
            } catch (IllegalComponentStateException | UnsupportedOperationException unavailable) {
                enable = false;
            }
        }
        if (!enable) {
            if (active) WindowSurface.applyGlass(frame, false);
            frame.setBackground(windowBackground);
            // AWT 恢复不透明窗口时也会把内容层改为不透明。
            frame.getLayeredPane().setOpaque(false);
            panel.setOpaque(false);
        }
        panel.setSystemGlass(enable);
        if (active != enable) refresh(false);
        frame.repaint();
    }

    public BackgroundProfiles edit() {
        return profiles.copy();
    }

    public BackgroundScene scene() {
        return scene;
    }

    public int fadeMillis(BackgroundScene scene) {
        return panel.isSystemGlass() ? 0 : profiles.get(scene).get(FADE);
    }

    public void setScene(BackgroundScene next) {
        if (scene == next) return;
        scene = next;
        if (editing == null && !panel.isSystemGlass()) refresh(false);
    }

    public void setAlbum(BufferedImage image) {
        if (album == image) return;
        album = image;
        if (panel.isSystemGlass()) return;
        if (preview != null && draft.source == BackgroundSource.ALBUM)
            preview.putClientProperty("backgroundArtwork", image);
        refresh(false);
    }

    public void resize(int w, int h) {
        width = w;
        height = h;
        refresh(false);
    }

    // 用户确认前只预览草稿，保存配置仍取上次已应用的内容。
    public void preview(BackgroundScene selected, BackgroundSettings settings, JComponent target, boolean adjusting) {
        if (panel.isSystemGlass()) return;
        if (editing == null) animator = playback.preview();
        editing = selected;
        draft = settings.copy();
        preview = target;
        refresh(adjusting);
    }

    public void finish(BackgroundProfiles result) {
        if (result != null && !panel.isSystemGlass()) profiles = result.copy();
        animator = playback;
        animator.suspend();
        preview = null;
        editing = null;
        draft = null;
        refresh(false);
    }

    public void applyPreset(BackgroundPreset preset) {
        if (panel.isSystemGlass()) return;
        BackgroundProfiles next = edit();
        BackgroundScene target = next.inherits(scene) ? BackgroundScene.GLOBAL : scene;
        next.set(target, preset.apply(next.get(target)));
        finish(next);
    }

    private BackgroundScene activeScene() {
        return editing == null ? scene : editing;
    }

    // 获取静态缩略图，调用方在工作线程批量生成样式卡片。
    public BufferedImage thumbnail(BackgroundSettings s, int w, int h) {
        return new BackgroundSnapshot(cache, s, album, ThemeManager.displayed().getImg(), ThemeManager.target(),
                ThemeManager.readable, w, h, 240).still();
    }

    public void paintPreview(Graphics2D g, int w, int h) {
        panel.getPose().paint(g, panel.getBgImg(), w, h);
    }

    // 显示窗口前即可取得稳定底图，不在各个对话框中重复解码或做滤镜。
    public BufferedImage dialogImage() {
        if (panel.isSystemGlass()) return null;
        return dialogBase == null ? panel.getBgImg() : dialogBase;
    }

    // 迷你窗口按自身尺寸裁切，使用独立配置时再渲染静态基底。
    public BufferedImage windowImage(BackgroundScene window, int w, int h) {
        if (panel.isSystemGlass())
            return ImageUtil.radius(ImageUtil.dyeRect(w, h, ThemeManager.target().background), ScaleUtil.scale(10));
        BackgroundProfiles current = profiles;
        BufferedImage image = base;
        if (image == null || current.get(window) != current.get(scene)) {
            image = new BackgroundSnapshot(cache, current.get(window), album, ThemeManager.displayed().getImg(),
                    ThemeManager.target(), ThemeManager.readable, w, h, window == BackgroundScene.MINI ? 480 : 960).still();
        }
        return ImageUtil.radius(Artwork.cover(image, w, h, 1), ScaleUtil.scale(10));
    }

    // 鼠标拖动时降低采样尺寸，释放时使用最终画质。切换请求使旧帧立即失效。
    private void refresh(boolean adjusting) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> refresh(adjusting));
            return;
        }
        int w = width, h = height;
        if (!panel.isSystemGlass() && (w <= 0 || h <= 0)) return;
        long ticket = ++revision;
        rendering = false;
        audioTarget = null;
        timer.stop();
        if (panel.isSystemGlass()) {
            // 令切换前已提交的帧失效，保留配置、当前页面和封面以便关闭时恢复。
            worker.getQueue().clear();
            loading = moving = animated = false;
            animator.suspend();
            active = null;
            snapshot = null;
            base = dialogBase = null;
            refreshWindows.run();
            return;
        }
        loading = true;
        BackgroundProfiles current = profiles;
        BackgroundSettings s = draft == null ? current.get(scene) : draft;
        BackgroundSettings dialog = current.get(BackgroundScene.DIALOG);
        BufferedImage cover = album, theme = ThemeManager.displayed().getImg();
        ThemeColors colors = ThemeManager.target();
        boolean readable = ThemeManager.readable;
        boolean reduced = ThemeManager.reduceMotion, isPreview = editing != null;
        boolean dynamic = !reduced && activeScene().motion > 0 && s.motion != OFF && s.get(STRENGTH) > 0;
        boolean texture = dynamic && s.style.animated() && (s.motion == FLOW || s.motion == AUDIO);
        int limit = adjusting ? 320 : texture ? (s.style == BackgroundStyle.FBM || s.style == BackgroundStyle.CLOUD ? 208 : 320) : 2560;
        double time = animator.textureTime();
        worker.execute(() -> {
            if (ticket != revision) return;
            try {
                BackgroundSnapshot next = new BackgroundSnapshot(cache, s, cover, theme, colors, readable, w, h, limit);
                if (ticket != revision) return;
                BufferedImage image = texture && time > 0 ? next.frame(time) : next.still();
                if (ticket != revision) return;
                BufferedImage dialogs = isPreview || dialog == s ? image
                        : new BackgroundSnapshot(cache, dialog, cover, theme, colors, readable, w, h, 960).still();
                if (ticket != revision) return;
                Runnable commit = isPreview ? null : panel.prepareBackground(image);
                SwingUtilities.invokeLater(() -> {
                    if (ticket != revision) return;
                    loading = false;
                    active = s;
                    snapshot = next;
                    moving = dynamic;
                    animated = texture;
                    boolean unchanged = image == panel.getBgImg();
                    if (commit != null) {
                        commit.run();
                        base = image;
                        dialogBase = dialogs;
                        refreshWindows.run();
                    } else {
                        preview.putClientProperty("backgroundFallback", next.fallback);
                        panel.showFrame(image, Pose.STILL);
                    }
                    int duration = reduced || unchanged || commit == null || panel.getImgOpacity() == 1 ? 0 : s.get(FADE);
                    long now = System.nanoTime();
                    transition.begin(now, duration);
                    panel.setImgOpacity(transition.opacity(now));
                    animator.suspend();
                    lastFrame = 0;
                    show(now);
                    visibilityChanged();
                });
            } catch (RuntimeException ex) {
                LogUtil.error("生成背景失败", ex);
                SwingUtilities.invokeLater(() -> {
                    if (ticket != revision) return;
                    loading = false;
                    visibilityChanged();
                });
            }
        });
    }

    public void spectrum(float[] magnitudes, int rate) {
        BackgroundAnimator target = audioTarget;
        if (target != null) target.audio.accept(magnitudes, rate);
    }

    // 隐藏、最小化和静态背景均不消耗持续的重绘预算。
    public void visibilityChanged() {
        Window window = SwingUtilities.getWindowAncestor(panel);
        boolean hidden = !panel.isShowing() || window instanceof Frame && (((Frame) window).getExtendedState() & Frame.ICONIFIED) != 0;
        if (hidden || loading || active == null || (!moving && panel.getImgOpacity() >= 1)) {
            timer.stop();
            audioTarget = null;
            animator.suspend();
        } else {
            audioTarget = moving && active.motion == AUDIO ? animator : null;
            timer.setDelay(frameDelay());
            timer.start();
        }
    }

    private int frameDelay() {
        if (panel.getImgOpacity() < 1) return 16;
        return (1000 + active.get(FPS) - 1) / active.get(FPS);
    }

    private void tick() {
        long now = System.nanoTime();
        if (panel.getImgOpacity() < 1) panel.setImgOpacity(transition.opacity(now));
        if (!moving) {
            if (panel.getImgOpacity() >= 1) timer.stop();
            return;
        }
        if (now - lastFrame < 950_000_000L / active.get(FPS)) return;
        lastFrame = now;
        boolean paused = !playing.getAsBoolean() && editing == null && active.motion != PARALLAX;
        if (paused && animator.settled() && panel.getImgOpacity() >= 1) {
            timer.setDelay(120);
            animator.suspend();
            return;
        }
        timer.setDelay(frameDelay());
        show(now);
        if (!animated || rendering) return;
        rendering = true;
        long ticket = revision;
        double time = animator.textureTime();
        BackgroundSnapshot target = snapshot;
        worker.execute(() -> {
            if (ticket != revision) return;
            BufferedImage image;
            try {
                image = target.frame(time);
            } catch (RuntimeException ex) {
                LogUtil.error("动态背景已降级到静态画面", ex);
                SwingUtilities.invokeLater(() -> {
                    if (ticket == revision) animated = rendering = false;
                });
                return;
            }
            SwingUtilities.invokeLater(() -> {
                if (ticket != revision) return;
                rendering = false;
                if (timer.isRunning()) {
                    panel.showFrame(image, panel.getPose());
                    if (preview != null) preview.repaint();
                }
            });
        });
    }

    private void show(long now) {
        double x = 0, y = 0;
        if (moving && active.motion == PARALLAX && panel.isShowing()) {
            JComponent surface = preview != null ? preview : panel;
            Point p = surface.getMousePosition(true);
            if (p != null) {
                x = 2d * p.x / Math.max(1, surface.getWidth()) - 1;
                y = 2d * p.y / Math.max(1, surface.getHeight()) - 1;
            }
        }
        Pose pose = moving ? animator.advance(active, activeScene(), now, editing != null || playing.getAsBoolean(), x, y) : Pose.STILL;
        if (animated && pose == Pose.STILL && panel.getPose() == Pose.STILL) return;
        if (moving && active.motion == PARALLAX && panel.getPose().samePosition(pose)) return;
        panel.showFrame(null, pose);
        if (preview != null) preview.repaint();
    }
}
