package net.doge.ui.widget.panel;

import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.playback.FloatingPlaybackBar;
import net.doge.ui.theme.ThemeManager;
import net.doge.util.core.math.MathUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;

/**
 * 在圆角区域绘制已缓存的高斯模糊背景。
 */
public final class FrostedSurface {
    private static final int SAMPLE_SIZE = 144;
    private static final int RADIUS = 7;
    private static final float[] GAUSSIAN = gaussianWeights();

    private FrostedSurface() {
    }

    // 底栏和工具弹层在同一坐标系读取同一帧低分辨率背景
    public static final class ContentBackdrop {
        private static final long REFRESH_INTERVAL_NANOS = 70_000_000L;
        private final GlobalPanel content;
        private final FloatingPlaybackBar dock;
        private JComponent tools;
        private BufferedImage image;
        private Rectangle region;
        private Rectangle contentBounds;
        private long updatedAt;

        public ContentBackdrop(GlobalPanel content, FloatingPlaybackBar dock) {
            this.content = content;
            this.dock = dock;
        }

        public void setTools(JComponent tools) {
            this.tools = tools;
        }

        public void paint(Graphics g, JComponent surface, int arc, float opacity) {
            int width = surface.getWidth(), height = surface.getHeight();
            if (width <= 1 || height <= 1 || opacity <= 0) return;
            // 原生底图由系统合成，Swing 截取不到。让浮层直接透出窗口后的毛玻璃。
            if (content.isSystemGlass()) {
                image = null;
                paintOver(g, surface, content, arc, opacity);
                return;
            }
            if (!content.isShowing() || !surface.isShowing() || SwingUtilities.isDescendingFrom(surface, content)) {
                paintOver(g, surface, content, arc, opacity);
                return;
            }

            Rectangle covered = boundsInContent(surface);
            JComponent companion = surface == dock ? tools : dock;
            boolean companionVisible = companion != null && companion.isShowing()
                    && (companion != dock || dock.hasGlass());
            Rectangle page = new Rectangle(content.getSize());
            Rectangle visible = page.intersection(covered);
            if (visible.isEmpty()) return;
            Rectangle needed = companionVisible ? covered.union(boundsInContent(companion)) : covered;
            needed = needed.intersection(page);
            long now = System.nanoTime();
            boolean coversSurface = image != null && page.equals(contentBounds) && region.contains(visible);
            boolean refresh = !coversSurface || !region.contains(needed) || now - updatedAt >= REFRESH_INTERVAL_NANOS;
            visible.translate(-covered.x, -covered.y);
            Rectangle clip = g.getClipBounds();
            boolean fullPaint = clip == null || clip.contains(visible);
            // 悬停动画只重绘按钮范围，整块浮层应在同一轮绘制里换底图
            if (refresh && (fullPaint || !coversSurface)) {
                Rectangle sample = new Rectangle(needed);
                int padding = ScaleUtil.scale(32);
                sample.grow(padding, padding);
                // 窗口外的像素由卷积扩边补齐，以免背景主色渗入底栏边缘
                region = sample.intersection(page);
                image = captureBackdrop(content, region);
                contentBounds = page;
                updatedAt = System.nanoTime();
                if (!fullPaint) repaintSurfaces(surface, companionVisible ? companion : null);
                else if (companionVisible) companion.repaint();
            } else if (refresh) {
                repaintSurfaces(surface, companionVisible ? companion : null);
            }
            Rectangle textureBounds = new Rectangle(region);
            textureBounds.translate(-covered.x, -covered.y);
            Graphics2D canvas = (Graphics2D) g.create();
            // 浮层靠近窗口边缘时裁掉页面外的部分，纹理坐标仍与另一层一致
            canvas.clip(visible);
            FrostedSurface.paint(canvas, width, height, arc, opacity, content.getBgDominantColor(), image, textureBounds);
            canvas.dispose();
        }

        private Rectangle boundsInContent(JComponent surface) {
            return SwingUtilities.convertRectangle(surface, new Rectangle(surface.getSize()), content);
        }

        // 底栏和工具弹层共用一个分层面板，以同一脏区刷新两块背景
        private void repaintSurfaces(JComponent surface, JComponent companion) {
            Container parent = surface.getParent();
            if (companion != null && parent != null && companion.getParent() == parent) {
                Rectangle area = surface.getBounds().union(companion.getBounds());
                parent.repaint(area.x, area.y, area.width, area.height);
            } else surface.repaint();
        }
    }

    // 按窗口内的位置对齐背景纹理，使毛玻璃随浮层移动
    public static void paintOver(Graphics g, JComponent surface, GlobalPanel background, int arc, float opacity) {
        int width = surface.getWidth(), height = surface.getHeight();
        if (width <= 1 || height <= 1 || opacity <= 0) return;
        Rectangle bounds = null;
        if (background.isShowing() && surface.isShowing()) {
            Point point = SwingUtilities.convertPoint(background, 0, 0, surface);
            bounds = new Rectangle(point.x, point.y, background.getWidth(), background.getHeight());
        }
        paint(g, width, height, arc, opacity, background.getBgDominantColor(), background.getBlurredBgImg(), bounds);
    }

    // 沿用当前主题的文字明暗，在深浅背景上保留控件对比度
    static void paint(Graphics g, int width, int height, int arc, float opacity, Color tint,
                      BufferedImage image, Rectangle imageBounds) {
        if (width <= 1 || height <= 1 || opacity <= 0) return;
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        Shape shape = new RoundRectangle2D.Float(0.5f, 0.5f, width - 1, height - 1, arc, arc);
        Color text = ThemeManager.target().text;

        if (image != null) {
            canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            GraphicsUtil.srcOver(canvas, opacity * 0.90f);
            Rectangle texture = imageBounds == null ? new Rectangle(width, height) : imageBounds;
            canvas.setPaint(new TexturePaint(image, texture));
            canvas.fill(shape);
        } else {
            GraphicsUtil.srcOver(canvas, opacity * strength(false));
            canvas.setColor(mix(ThemeManager.target().overlay, tint, 0.15f));
            canvas.fill(shape);
        }
        GraphicsUtil.srcOver(canvas, opacity);
        canvas.setColor(ColorUtil.deriveAlpha(text, 0.26f));
        canvas.draw(shape);
        canvas.dispose();
    }

    // 缩小底图，再进行高斯卷积
    static BufferedImage createBackdrop(BufferedImage source, Color tint) {
        double scale = Math.min(1, SAMPLE_SIZE / (double) Math.max(source.getWidth(), source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        BufferedImage sample = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D canvas = sample.createGraphics();
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        canvas.drawImage(source, 0, 0, width, height, null);
        canvas.dispose();
        return blur(sample, tint, false);
    }

    // 只采样底栏覆盖的窗口内容，包含滚动中的文本及其它下层组件
    static BufferedImage captureBackdrop(GlobalPanel content, Rectangle region) {
        int width = Math.max(1, (int) Math.ceil(region.width / 4.0));
        int height = Math.max(1, (int) Math.ceil(region.height / 4.0));
        BufferedImage sample = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D snapshot = sample.createGraphics();
        Color tint = content.getBgDominantColor();
        snapshot.setColor(tint);
        snapshot.fillRect(0, 0, width, height);
        snapshot.scale(width / (double) region.width, height / (double) region.height);
        snapshot.translate(-region.x, -region.y);
        snapshot.clip(region);
        content.printAll(snapshot);
        snapshot.dispose();
        return blur(sample, tint, true);
    }

    // 扩展采样边缘后做两次一维高斯卷积，避免裁剪边缘出现暗线
    private static BufferedImage blur(BufferedImage source, Color tint, boolean capturesContent) {
        int width = source.getWidth(), height = source.getHeight();
        BufferedImage sample = new BufferedImage(width + 2 * RADIUS, height + 2 * RADIUS, BufferedImage.TYPE_INT_RGB);
        Graphics2D canvas = sample.createGraphics();
        canvas.drawImage(source, RADIUS, RADIUS, null);
        // 扩展最靠边的一行或一列，卷积后裁掉填充区
        for (int offset = 1; offset <= RADIUS; offset++) {
            canvas.copyArea(RADIUS, RADIUS, 1, height, -offset, 0);
            canvas.copyArea(RADIUS + width - 1, RADIUS, 1, height, offset, 0);
        }
        for (int offset = 1; offset <= RADIUS; offset++) {
            canvas.copyArea(0, RADIUS, sample.getWidth(), 1, 0, -offset);
            canvas.copyArea(0, RADIUS + height - 1, sample.getWidth(), 1, 0, offset);
        }
        canvas.dispose();
        BufferedImage horizontal = new ConvolveOp(new Kernel(GAUSSIAN.length, 1, GAUSSIAN), ConvolveOp.EDGE_NO_OP, null)
                .filter(sample, null);
        BufferedImage blurred = new ConvolveOp(new Kernel(1, GAUSSIAN.length, GAUSSIAN), ConvolveOp.EDGE_NO_OP, null)
                .filter(horizontal, null).getSubimage(RADIUS, RADIUS, width, height);
        canvas = blurred.createGraphics();
        GraphicsUtil.srcOver(canvas, strength(capturesContent));
        canvas.setColor(mix(ThemeManager.target().overlay, tint, 0.15f));
        canvas.fillRect(0, 0, width, height);
        canvas.dispose();
        return blurred;
    }

    private static float[] gaussianWeights() {
        float[] weights = new float[2 * RADIUS + 1];
        double sigma = RADIUS / 3.0;
        float sum = 0;
        for (int i = -RADIUS; i <= RADIUS; i++) {
            weights[i + RADIUS] = (float) Math.exp(-i * i / (2 * sigma * sigma));
            sum += weights[i + RADIUS];
        }
        for (int i = 0; i < weights.length; i++) weights[i] /= sum;
        return weights;
    }

    // 背景取样和浮层取样共用主题遮罩，确保工具栏与底栏色调一致
    private static float strength(boolean content) {
        double value = ThemeManager.displayed().opacity + (ThemeManager.glass - 1) * .18;
        if (!content) value += .18;
        if (ThemeManager.target().light) value += .08;
        return (float) MathUtil.clamp(value, .08, .96);
    }

    private static Color mix(Color base, Color tint, float amount) {
        float retained = 1 - amount;
        return new Color(Math.round(base.getRed() * retained + tint.getRed() * amount),
                Math.round(base.getGreen() * retained + tint.getGreen() * amount),
                Math.round(base.getBlue() * retained + tint.getBlue() * amount));
    }
}
