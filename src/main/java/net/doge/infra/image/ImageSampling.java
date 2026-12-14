package net.doge.infra.image;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

// 封面和图片预览共用物理像素采样，区分位图降采样与矢量图标的原生尺寸绘制。
public final class ImageSampling {
    public static int pixels(int logical, double scale) {
        return Math.max(1, (int) Math.round(logical * scale));
    }

    // 以目标画框居中裁剪，宽高按同一比例缩放，不修改源图。
    public static BufferedImage cover(BufferedImage source, int width, int height) {
        double ratio = Math.min((double) source.getWidth() / width, (double) source.getHeight() / height);
        int w = pixels(width, ratio), h = pixels(height, ratio);
        return resize(source, (source.getWidth() - w) / 2, (source.getHeight() - h) / 2, w, h, width, height);
    }

    // 保留完整画面，适用于元信息封面、图片浏览和已经裁剪好的缩略图。
    public static BufferedImage resize(BufferedImage source, int width, int height) {
        return resize(source, 0, 0, source.getWidth(), source.getHeight(), width, height);
    }

    // 优先用整倍数的中间层缩小高频纹理，限制临时缓冲，避免一次抽样产生摩尔纹。
    private static BufferedImage resize(BufferedImage source, int x, int y, int w, int h, int width, int height) {
        if (width == source.getWidth() && height == source.getHeight()) return source;
        do {
            // 从原图开始对半采样，最后一步才取目标尺寸。反向倍增目标尺寸会在 150% 下产生条纹。
            int dw = nextSize(w, width), dh = nextSize(h, height);
            var next = new BufferedImage(dw, dh, BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g = next.createGraphics();
            try {
                g.setComposite(AlphaComposite.Src);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(source, 0, 0, dw, dh, x, y, x + w, y + h, null);
            } finally {
                g.dispose();
            }
            source = next;
            w = dw;
            h = dh;
            x = y = 0;
        } while (w != width || h != height);
        return source;
    }

    // 超大原图限制第一级临时缓冲的尺寸，避免为几十像素的小图分配整幅相片的内存。
    private static int nextSize(int current, int target) {
        return (int) Math.min(target * 8L, Math.max(current / 2, target));
    }

    // 已按最终尺寸生成的像素直接对齐屏幕网格。旋转、透视或动态缩放保留原变换。
    public static void draw(Graphics2D g, BufferedImage image, int x, int y, int width, int height) {
        var tx = g.getTransform();
        double sx = tx.getScaleX(), sy = tx.getScaleY();
        if (sx > 0 && sy > 0 && tx.getShearX() == 0 && tx.getShearY() == 0
                && image.getWidth() == pixels(width, sx) && image.getHeight() == pixels(height, sy)) {
            double left = Math.round(tx.getTranslateX() + x * sx) - tx.getTranslateX();
            double top = Math.round(tx.getTranslateY() + y * sy) - tx.getTranslateY();
            g.drawImage(image, new AffineTransform(1 / sx, 0, 0, 1 / sy, left / sx, top / sy), null);
        } else {
            var canvas = (Graphics2D) g.create();
            try {
                canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                canvas.drawImage(image, x, y, width, height, null);
            } finally {
                canvas.dispose();
            }
        }
    }
}
