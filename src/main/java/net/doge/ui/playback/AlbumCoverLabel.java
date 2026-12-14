package net.doge.ui.playback;

import com.jhlabs.image.PerspectiveFilter;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ImageUtil;
import net.doge.infra.log.LogUtil;
import net.doge.ui.core.animation.CoverMotion;
import net.doge.ui.widget.label.CustomLabel;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.concurrent.CompletableFuture;

/**
 * 果冻式动画专辑封面 Label
 */
public class AlbumCoverLabel extends CustomLabel {
    // 压缩后封面稳定下来的比例
    private static final double COMPRESSED_SCALE = 0.8;
    // 单次动画的时长，为回弹后的收尾留出时间
    private static final long ANIMATION_DURATION_NANOS = 540000000L;
    // 阻尼越小，封面越容易越过目标比例并回弹
    private static final double DAMPING = 4.7;
    // 横向振荡频率，控制宽度回弹的节奏
    private static final double HORIZONTAL_FREQUENCY = 12;
    // 纵向振荡频率高于横向，使高度先回弹，形成压缩和拉伸
    private static final double VERTICAL_FREQUENCY = 18;
    // 动画刷新间隔，单位为毫秒
    private static final int FRAME_INTERVAL_MS = 16;
    // 鼠标移到封面边缘时的最大单轴倾角
    private static final double MAX_TILT = Math.toRadians(3);
    // 每帧跟进剩余倾角的比例
    private static final double TILT_FOLLOW = 0.40;
    // 接近目标时直接对齐，避免微小位移持续触发重绘
    private static final double TILT_EPSILON = 0.002;
    // 大于此像素数的封面放到后台投影
    private static final int INLINE_PROJECTION_PIXELS = 512 * 512;

    // 缩放与倾斜共用一个刷新计时器
    private final Timer animationTimer = new Timer(FRAME_INTERVAL_MS, e -> updateAnimation());
    private boolean jellyAnimationEnabled = true;
    private boolean hoverTiltEnabled = true;
    private boolean scaling;
    // 当前帧的横向和纵向缩放比例
    private double scaleX = 1;
    private double scaleY = 1;
    // 动画结束时两轴共用的目标比例
    private double targetScale = 1;
    // 记录过渡开始时的比例，快速切换方向时从当前形状继续
    private double startScaleX;
    private double startScaleY;
    // 记录动画开始时的单调时钟读数
    private long animationStart;
    // 鼠标在标签中的位置及当前横纵倾斜进度
    private Point pointer;
    private double tiltX;
    private double tiltY;
    // 缓存投影源与当前透视图，封面或倾角改变时才重新计算
    private final PerspectiveFilter perspectiveFilter = new PerspectiveFilter();
    private BufferedImage preview;
    private Image renderedCover;
    private BufferedImage tiltSource;
    private BufferedImage tiltedCover;
    // 后台投影使用独立缓冲区，界面可继续绘制上一帧
    private BufferedImage projectionBuffer;
    private boolean projectionPending;
    // 用于丢弃切换悬停设置前提交的后台结果
    private int tiltSettingsVersion;
    private double renderedTiltX = Double.NaN;
    private double renderedTiltY = Double.NaN;

    public AlbumCoverLabel() {
        perspectiveFilter.setClip(true);
        MouseAdapter hoverListener = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                mouseMoved(e);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                if (!hoverTiltEnabled) return;
                pointer = e.getPoint();
                animationTimer.start();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (pointer == null) return;
                pointer = null;
                animationTimer.start();
            }
        };
        addMouseListener(hoverListener);
        addMouseMotionListener(hoverListener);
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing()) {
                resetTilt();
                finishAnimation();
                animationTimer.stop();
            }
        });
    }

    // 首次进入或切歌时，避免异步处理期间空白或短暂显示上一首封面。
    public void setPreview(BufferedImage image) {
        if (preview == image) return;
        preview = image;
        repaint();
    }

    // 应用果冻动画开关并结束正在进行的缩放
    public void setJellyAnimationEnabled(boolean enabled) {
        if (jellyAnimationEnabled == enabled) return;
        jellyAnimationEnabled = enabled;
        finishAnimation();
        if (pointer != null) animationTimer.start();
        else if (tiltX == 0 && tiltY == 0) animationTimer.stop();
        repaint();
    }

    // 应用悬停倾斜开关，关闭时恢复正面并丢弃旧投影
    public void setHoverTiltEnabled(boolean enabled) {
        if (hoverTiltEnabled == enabled) return;
        hoverTiltEnabled = enabled;
        tiltSettingsVersion++;
        if (enabled) return;
        resetTilt();
        renderedCover = null;
        tiltSource = tiltedCover = projectionBuffer = null;
        if (!scaling) animationTimer.stop();
        repaint();
    }

    // 动画压缩
    public void animateCompress() {
        setCompressed(true, true);
    }

    // 动画回弹
    public void animateRebound() {
        setCompressed(false, true);
    }

    // 强制压缩
    public void forceCompress() {
        setCompressed(true, false);
    }

    // 强制回弹
    public void forceRebound() {
        setCompressed(false, false);
    }

    // compressed 决定是否压缩，animate 决定是否动画过渡
    private void setCompressed(boolean compressed, boolean animate) {
        double target = compressed ? COMPRESSED_SCALE : 1;
        if (!jellyAnimationEnabled || !animate || getIcon() == null || !isShowing()) {
            targetScale = target;
            finishAnimation();
            repaint();
            return;
        }
        if (targetScale == target) return;
        targetScale = target;
        startScaleX = scaleX;
        startScaleY = scaleY;
        animationStart = System.nanoTime();
        scaling = true;
        animationTimer.start();
    }

    // 在同一帧推进缩放和倾斜，两个效果都结束后停止刷新
    private void updateAnimation() {
        if (!isShowing() || getIcon() == null) {
            resetTilt();
            finishAnimation();
            animationTimer.stop();
        } else {
            if (scaling) updateScale();
            boolean tilting = updateTilt();
            if (!scaling && !tilting) animationTimer.stop();
        }
        repaint();
    }

    // 按实际经过的时间更新横向与纵向缩放
    private void updateScale() {
        double progress = (double) (System.nanoTime() - animationStart) / ANIMATION_DURATION_NANOS;
        if (progress >= 1) finishAnimation();
        else {
            scaleX = startScaleX + (targetScale - startScaleX) * springProgress(progress, HORIZONTAL_FREQUENCY);
            scaleY = startScaleY + (targetScale - startScaleY) * springProgress(progress, VERTICAL_FREQUENCY);
            revalidate();
        }
    }

    // 结束缩放，并将两轴精确对齐到目标比例
    private void finishAnimation() {
        scaling = false;
        scaleX = scaleY = jellyAnimationEnabled ? targetScale : 1;
        revalidate();
    }

    // 根据归一化时间和振荡频率计算弹簧响应
    private double springProgress(double progress, double frequency) {
        double phase = frequency * progress;
        return 1 - Math.exp(-DAMPING * progress) * (Math.cos(phase) + DAMPING / frequency * Math.sin(phase));
    }

    // 用鼠标在可见封面中的相对位置作为目标，移出封面时平滑回正
    private boolean updateTilt() {
        double targetX = 0, targetY = 0;
        Icon icon = getIcon();
        int edge = Math.min(getWidth(), getHeight());
        if (edge > 0 && pointer != null && icon instanceof ImageIcon && icon.getIconWidth() > 0 && icon.getIconHeight() > 0) {
            double x = 2 * (pointer.x - getWidth() / 2.0) / (edge * scaleX);
            double y = 2 * (pointer.y - getHeight() / 2.0) / (edge * scaleY);
            if (Math.abs(x) <= 1 && Math.abs(y) <= 1) {
                targetX = x;
                targetY = y;
            }
        }
        tiltX = followTilt(tiltX, targetX);
        tiltY = followTilt(tiltY, targetY);
        return tiltX != targetX || tiltY != targetY;
    }

    // 每帧缩短与目标倾角之间的差距
    private double followTilt(double current, double target) {
        double delta = target - current;
        return Math.abs(delta) <= TILT_EPSILON ? target : current + delta * TILT_FOLLOW;
    }

    // 清除鼠标跟随位置，让封面恢复正面
    private void resetTilt() {
        pointer = null;
        tiltX = tiltY = 0;
    }

    // 按横纵倾角投影封面四角，使鼠标所在的一侧向里压低
    private void updatePerspective(int width, int height, double xTilt, double yTilt) {
        double pitch = -yTilt * MAX_TILT, yaw = xTilt * MAX_TILT;
        double sinPitch = Math.sin(pitch), cosPitch = Math.cos(pitch);
        double sinYaw = Math.sin(yaw), cosYaw = Math.cos(yaw);
        double distance = Math.max(width, height) * 1.35;
        float[] corners = new float[8];
        float extent = 0.5f;
        for (int i = 0; i < 4; i++) {
            double x = (i == 0 || i == 3 ? -0.5 : 0.5) * width;
            double y = (i < 2 ? -0.5 : 0.5) * height;
            double z = y * sinPitch;
            double depth = z * cosYaw - x * sinYaw;
            double projection = distance / (distance - depth);
            float u = (float) ((x * cosYaw + z * sinYaw) * projection / width);
            float v = (float) (y * cosPitch * projection / height);
            corners[2 * i] = u;
            corners[2 * i + 1] = v;
            extent = Math.max(extent, Math.max(Math.abs(u), Math.abs(v)));
        }
        // 保持投影中心，并让四角都落在原封面范围内
        for (int i = 0; i < corners.length; i++)
            corners[i] = 0.5f + corners[i] / (2 * extent);
        perspectiveFilter.unitSquareToQuad(corners[0], corners[1], corners[2], corners[3],
                corners[4], corners[5], corners[6], corners[7]);
    }

    // 保留封面像素尺寸，倾角相同的帧直接绘制缓存
    private void paintTiltedCover(Graphics2D g2d, ImageIcon icon) {
        int width = icon.getIconWidth(), height = icon.getIconHeight();
        Image cover = icon.getImage();
        if (renderedCover != cover) {
            if (cover instanceof BufferedImage) tiltSource = (BufferedImage) cover;
            else {
                tiltSource = ImageUtil.createTransparentImage(width, height);
                Graphics2D sourceGraphics = tiltSource.createGraphics();
                sourceGraphics.drawImage(cover, 0, 0, this);
                sourceGraphics.dispose();
            }
            renderedCover = cover;
            tiltedCover = null;
            renderedTiltX = renderedTiltY = Double.NaN;
        }
        if (!projectionPending && (renderedTiltX != tiltX || renderedTiltY != tiltY)) refreshProjection();
        if (tiltedCover == null) {
            super.paintComponent(g2d);
            return;
        }
        GraphicsUtil.srcOver(g2d, getOpacity() * getExtendedOpacity());
        g2d.drawImage(tiltedCover, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, this);
    }

    // 大图每次只提交一帧，完成后再按最新倾角绘制
    private void refreshProjection() {
        BufferedImage source = tiltSource;
        double xTilt = tiltX, yTilt = tiltY;
        if ((long) source.getWidth() * source.getHeight() <= INLINE_PROJECTION_PIXELS) {
            tiltedCover = projectCover(source, tiltedCover, xTilt, yTilt);
            renderedTiltX = xTilt;
            renderedTiltY = yTilt;
            return;
        }

        BufferedImage buffer = projectionBuffer;
        projectionBuffer = null;
        projectionPending = true;
        int settingsVersion = tiltSettingsVersion;
        CompletableFuture.supplyAsync(() -> projectCover(source, buffer, xTilt, yTilt))
                .whenComplete((image, error) -> SwingUtilities.invokeLater(() -> {
                    projectionPending = false;
                    if (error != null) LogUtil.error("绘制专辑封面透视效果失败", error);
                    if (!hoverTiltEnabled) return;
                    if (settingsVersion != tiltSettingsVersion) {
                        repaint();
                        return;
                    }
                    if (tiltSource == source) {
                        projectionBuffer = tiltedCover;
                        tiltedCover = image;
                        renderedTiltX = xTilt;
                        renderedTiltY = yTilt;
                    } else projectionBuffer = image;
                    repaint();
                }));
    }

    // 直接对原尺寸封面采样，并复用同尺寸的输出缓冲区
    private BufferedImage projectCover(BufferedImage source, BufferedImage buffer, double xTilt, double yTilt) {
        int width = source.getWidth(), height = source.getHeight();
        if (buffer == null || buffer.getWidth() != width || buffer.getHeight() != height)
            buffer = ImageUtil.createTransparentImage(width, height);
        updatePerspective(width, height, xTilt, yTilt);
        return perspectiveFilter.filter(source, buffer);
    }

    private static int artworkSize(int edge) {
        return edge - 2 * PlaybackSidebar.shadowInset(edge);
    }

    // 约束在组件内部，避免回弹超调时下方的按钮超出播放区域。
    int contentWidth(int edge) {
        return Math.min(edge, (int) Math.round(artworkSize(edge) * scaleX));
    }

    // 位移动画跟随暂停缩放，排除封面位图的阴影留白。
    public Rectangle artworkBounds() {
        int edge = Math.min(getWidth(), getHeight());
        int inner = artworkSize(edge);
        int w = contentWidth(edge), h = (int) Math.round(inner * scaleY);
        return new Rectangle((getWidth() - w) / 2, (getHeight() - h) / 2, w, h);
    }

    // 从封面中心合成缩放和透视效果，保留标签在布局中的尺寸。
    @Override
    protected void paintComponent(Graphics g) {
        if (CoverMotion.hidden(this, this)) return;
        if (preview != null) {
            Graphics2D canvas = GraphicsUtil.srcOver(g.create(), getOpacity() * getExtendedOpacity());
            CoverMotion.paintArtwork(canvas, preview, artworkBounds(), false);
            canvas.dispose();
            return;
        }
        Icon icon = getIcon();
        boolean tilted = hoverTiltEnabled && (tiltX != 0 || tiltY != 0) && icon instanceof ImageIcon
                && icon.getIconWidth() > 0 && icon.getIconHeight() > 0;
        // 频谱展开和窗口缩放会先改变布局。新位图就绪前按封面主体适配旧图，避免裁掉四角。
        int edge = Math.min(getWidth(), getHeight());
        int size = icon == null ? 0 : icon.getIconWidth();
        double fit = size > 0 && size != edge ? (double) artworkSize(edge) / artworkSize(size) : 1;
        if (fit == 1 && scaleX == 1 && scaleY == 1 && !tilted) super.paintComponent(g);
        else {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, tilted
                    ? RenderingHints.VALUE_INTERPOLATION_BICUBIC : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double centerX = getWidth() / 2.0, centerY = getHeight() / 2.0;
            g2d.translate(centerX, centerY);
            g2d.scale(scaleX * fit, scaleY * fit);
            g2d.translate(-centerX, -centerY);
            if (tilted) paintTiltedCover(g2d, (ImageIcon) icon);
            else super.paintComponent(g2d);
            g2d.dispose();
        }
    }
}
