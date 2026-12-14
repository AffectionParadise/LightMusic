package net.doge.ui.catalog.detail;

import net.doge.infra.image.ImageSampling;
import net.doge.infra.image.ImageUtil;

import java.awt.*;
import java.awt.image.BufferedImage;

// 详情页只保留当前封面的显示尺寸缓存，避免缩小原图时高频纹理出现锯齿或闪烁。
final class DetailArtwork {
    private BufferedImage preview;

    void clear() {
        preview = null;
    }

    // 只在最终布局或显示器 DPI 变化时重采样，动画帧共享同一份预览。
    void fill(Graphics2D g, BufferedImage original, int x, int y, int w, int h, int arc, double scale) {
        int width = Math.max(1, (int) Math.round(w * scale));
        int height = Math.max(1, (int) Math.round(h * scale));
        if (preview == null || preview.getWidth() != width || preview.getHeight() != height)
            preview = ImageUtil.radius(reduce(original, width, height), ImageSampling.pixels(arc, scale));
        ImageSampling.draw(g, preview, x, y, w, h);
    }

    // 等比居中裁剪后逐级降采样，限制超大原图的中间缓冲尺寸。
    static BufferedImage reduce(BufferedImage source, int width, int height) {
        return ImageSampling.cover(source, width, height);
    }
}
