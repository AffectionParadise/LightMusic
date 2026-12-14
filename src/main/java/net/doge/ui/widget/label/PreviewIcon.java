package net.doge.ui.widget.label;

import net.doge.infra.image.ImageSampling;
import net.doge.infra.image.ImageUtil;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

// 用逻辑宽高参与布局，原图仅在显示器像素密度或预览尺寸变化时重新采样。
public final class PreviewIcon extends ImageIcon {
    private final BufferedImage source;
    private final int width, height;
    private final boolean cover;
    private BufferedImage preview;

    private PreviewIcon(BufferedImage source, int width, int height, boolean cover) {
        super(source);
        this.source = source;
        this.width = width;
        this.height = height;
        this.cover = cover;
    }

    public static PreviewIcon fit(BufferedImage image, double ratio) {
        return new PreviewIcon(image, ImageSampling.pixels(image.getWidth(), ratio),
                ImageSampling.pixels(image.getHeight(), ratio), false);
    }

    public static PreviewIcon cover(BufferedImage image, int size) {
        return new PreviewIcon(image, size, size, true);
    }

    // 迷你模式切换大小时直接取原图，避免复用底栏已裁圆角的小图。
    public PreviewIcon atSize(int size) {
        return width == size && height == size ? this : cover(source, size);
    }

    @Override public int getIconWidth() { return width; }
    @Override public int getIconHeight() { return height; }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        var canvas = (Graphics2D) g;
        double scale = c != null && c.getGraphicsConfiguration() != null
                ? ScaleUtil.deviceScale(c) : Math.max(1, canvas.getTransform().getScaleX());
        int w = ImageSampling.pixels(width, scale), h = ImageSampling.pixels(height, scale);
        if (preview == null || preview.getWidth() != w || preview.getHeight() != h)
            preview = cover ? ImageUtil.radius(ImageSampling.cover(source, w, h), .2) : ImageSampling.resize(source, w, h);
        ImageSampling.draw(canvas, preview, x, y, width, height);
    }
}
