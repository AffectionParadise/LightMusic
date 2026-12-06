package net.doge.ui.widget.label;

import javax.swing.*;
import java.awt.*;

/**
 * 果冻式动画专辑封面 Label
 */
public class AlbumCoverLabel extends CustomLabel {
    // 压缩后封面稳定下来的比例
    private static final double COMPRESSED_SCALE = 0.87;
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

    // 仅在缩放过渡期间刷新封面
    private final Timer animationTimer = new Timer(FRAME_INTERVAL_MS, e -> updateScale());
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
    public void setCompressed(boolean compressed, boolean animate) {
        double target = compressed ? COMPRESSED_SCALE : 1;
        if (!animate || getIcon() == null || !isShowing()) {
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
        animationTimer.start();
    }

    // 按实际经过的时间更新横向与纵向缩放
    private void updateScale() {
        double progress = (double) (System.nanoTime() - animationStart) / ANIMATION_DURATION_NANOS;
        if (progress >= 1 || !isShowing()) finishAnimation();
        else {
            scaleX = startScaleX + (targetScale - startScaleX) * springProgress(progress, HORIZONTAL_FREQUENCY);
            scaleY = startScaleY + (targetScale - startScaleY) * springProgress(progress, VERTICAL_FREQUENCY);
        }
        repaint();
    }

    // 停止刷新，并将两轴精确对齐到目标比例
    private void finishAnimation() {
        animationTimer.stop();
        scaleX = scaleY = targetScale;
    }

    // 根据归一化时间和振荡频率计算弹簧响应
    private double springProgress(double progress, double frequency) {
        double phase = frequency * progress;
        return 1 - Math.exp(-DAMPING * progress) * (Math.cos(phase) + DAMPING / frequency * Math.sin(phase));
    }

    // 只缩放封面的绘制，保留标签在布局中的尺寸
    @Override
    protected void paintComponent(Graphics g) {
        if (scaleX == 1 && scaleY == 1) super.paintComponent(g);
        else {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double centerX = getWidth() / 2.0, centerY = getHeight() / 2.0;
            g2d.translate(centerX, centerY);
            g2d.scale(scaleX, scaleY);
            g2d.translate(-centerX, -centerY);
            super.paintComponent(g2d);
            g2d.dispose();
        }
    }
}
