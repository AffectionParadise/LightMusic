package net.doge.ui.widget.panel;

import lombok.Getter;
import net.doge.ui.theme.Colors;
import net.doge.ui.background.animation.BackgroundAnimator.Pose;
import net.doge.ui.core.layout.BackgroundBorderLayout;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.panel.base.BasePanel;
import net.doge.util.core.img.ImageUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

// 主窗口和迷你窗口共用背景画布。绘制过程不做采样、模糊或纹理生成。
@Getter
public class GlobalPanel extends BasePanel {
    private BufferedImage lImg;
    private BufferedImage bgImg;
    private volatile BufferedImage blurredBgImg;
    private Color bgDominantColor = Colors.DARK_GRAY;
    private float imgOpacity;
    private Pose previous = Pose.STILL, pose = Pose.STILL;

    public GlobalPanel() {
    }

    public GlobalPanel(LayoutManager layout) {
        super(layout);
    }

    @Override
    public boolean isOptimizedDrawingEnabled() {
        return !(getLayout() instanceof BackgroundBorderLayout
                && ((BackgroundBorderLayout) getLayout()).isBackgroundVisible());
    }

    // 仅在切换静态基底时准备底栏备用模糊图和菜单主色。
    public Runnable prepareBackground(BufferedImage image) {
        Color dominant = ImageUtil.getDominantColor(image);
        BufferedImage blurred = getLayout() instanceof BackgroundBorderLayout
                ? FrostedSurface.createBackdrop(image, dominant) : null;
        return () -> {
            // 快速切歌时保存此刻实际可见的混合结果，防止闪回上一张完整封面。
            if (lImg != null && imgOpacity < 1 && getWidth() > 0 && getHeight() > 0) {
                double ratio = Math.min(1, 480d / Math.max(getWidth(), getHeight()));
                BufferedImage blended = new BufferedImage(Math.max(1, (int) (getWidth() * ratio)),
                        Math.max(1, (int) (getHeight() * ratio)), BufferedImage.TYPE_INT_RGB);
                Graphics2D canvas = blended.createGraphics();
                canvas.scale(ratio, ratio);
                paintComponent(canvas);
                canvas.dispose();
                lImg = blended;
                previous = Pose.STILL;
            } else {
                previous = pose;
                lImg = bgImg;
            }
            bgImg = image;
            bgDominantColor = dominant;
            blurredBgImg = blurred;
            imgOpacity = lImg == null ? 1 : 0;
            repaint();
        };
    }

    public void setBgImg(BufferedImage image) {
        Runnable commit = prepareBackground(image);
        if (SwingUtilities.isEventDispatchThread()) commit.run();
        else SwingUtilities.invokeLater(commit);
    }

    public void setImgOpacity(float imgOpacity) {
        this.imgOpacity = imgOpacity;
        if (imgOpacity >= 1) lImg = null;
        repaint();
    }

    // 纹理动画只替换当前图像，保留正在进行的换图过渡。
    public void showFrame(BufferedImage frame, Pose transform) {
        if (frame != null) bgImg = frame;
        pose = transform;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (bgImg == null) {
            g.setColor(ThemeManager.target().background);
            g.fillRect(0, 0, getWidth(), getHeight());
            return;
        }
        Graphics2D canvas = (Graphics2D) g.create();
        if (lImg != null && imgOpacity < 1) {
            previous.paint(canvas, lImg, getWidth(), getHeight());
            canvas.setComposite(AlphaComposite.SrcOver.derive(imgOpacity));
        }
        pose.paint(canvas, bgImg, getWidth(), getHeight());
        canvas.dispose();
    }
}
