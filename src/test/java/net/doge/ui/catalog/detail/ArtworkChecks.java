package net.doge.ui.catalog.detail;

import net.doge.infra.image.ImageSampling;
import net.doge.infra.image.ImageUtil;
import net.doge.infra.resources.LMDataConstants;
import net.doge.infra.resources.LMDataUtil;
import net.doge.infra.resources.manager.LMIconManager;
import net.doge.ui.core.animation.CoverMotion;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.widget.label.PreviewIcon;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

// 验证封面过渡的重绘范围、中心裁剪和分数 DPI 下的图标边缘。
public final class ArtworkChecks {
    public static void main(String[] args) {
        var view = new JComponent() {
            Rectangle dirty;
            @Override public void repaint(Rectangle area) { dirty = area; }
        };
        Rectangle old = new Rectangle(60, 15, 21, 21), next = new Rectangle(14, 32, 56, 56);
        CoverMotion.repaintPath(view, old, next);
        if (!view.dirty.contains(59, 14) || !view.dirty.contains(81, 36) || !view.dirty.contains(13, 88))
            throw new AssertionError(view.dirty);
        CoverMotion.repaintPath(view, next, null);
        if (!view.dirty.contains(70, 88) || next.width != 56) throw new AssertionError(view.dirty);

        var cover = new BufferedImage(256, 128, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 128; y++)
            for (int x = 0; x < 256; x++)
                cover.setRGB(x, y, x < 64 || x >= 192 ? 0xff0000 : ((x + y) % 2) * 0xffffff);
        var small = DetailArtwork.reduce(cover, 32, 32);
        for (int x = 0; x < 32; x++) {
            int rgb = small.getRGB(x, 16) & 0xffffff;
            if (rgb != 0x808080 && rgb != 0x7f7f7f) throw new AssertionError(Integer.toHexString(rgb));
        }
        checkShadow();
        checkIcons();
        for (double dpi : new double[]{1, 1.25, 1.5, 1.75, 2}) {
            checkEdges(dpi);
            checkPreview(dpi);
        }
    }

    // 预留阴影时不再对实体封面插值，即使是一像素宽的条纹也要保持原色。
    private static void checkShadow() {
        var cover = new BufferedImage(137, 137, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < cover.getWidth(); x++)
            cover.setRGB(x, 60, x % 2 == 0 ? Color.WHITE.getRGB() : Color.BLACK.getRGB());
        var framed = ImageUtil.outerShadow(cover, 9);
        if (framed.getWidth() != 155 || framed.getHeight() != 155) throw new AssertionError("Shadow bounds");
        for (int x = 0; x < cover.getWidth(); x++)
            if (framed.getRGB(x + 9, 69) != cover.getRGB(x, 60)) throw new AssertionError("Shadow resampled cover");
    }

    // 更换 SVG 解析器时对打包的图标逐个渲染，确保没有空白图标。
    private static void checkIcons() {
        var icons = LMDataUtil.readResource(LMDataConstants.ICON_DATA_FILE_NAME);
        if (icons.isEmpty()) throw new AssertionError("Missing icons");
        for (String key : icons.keySet()) {
            if (key.startsWith("payment.")) continue;
            var image = LMIconManager.getImage(key);
            var scaled = LMIconManager.raster(key, (int) Math.round(1.5 * Math.max(image.getWidth(), image.getHeight())));
            if (!visible(image) || !visible(scaled)) throw new AssertionError("Empty icon " + key);
        }
    }

    private static boolean visible(BufferedImage image) {
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++)
                if (image.getRGB(x, y) >>> 24 != 0) return true;
        return false;
    }

    // 缩略图只裁中心，切换迷你模式保留原图，预览和元信息展示则保留完整画面。
    private static void checkPreview(double dpi) {
        var source = new BufferedImage(480, 240, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 240; y++)
            for (int x = 0; x < 480; x++)
                source.setRGB(x, y, x < 120 || x >= 360 ? 0xff0000 : (x % 2) * 0xffffff);
        var full = PreviewIcon.fit(source, .25);
        var mini = PreviewIcon.cover(source, 42).atSize(48);
        if (full.getIconWidth() != 120 || full.getIconHeight() != 60 || mini.getImage() != source)
            throw new AssertionError("Preview lost source or aspect ratio");
        int size = ImageSampling.pixels(48, dpi);
        var image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        try {
            g.scale(dpi, dpi);
            mini.paintIcon(null, g, 0, 0);
        } finally {
            g.dispose();
        }
        if (image.getRGB(0, 0) >>> 24 != 0) throw new AssertionError("Square preview corner");
        for (int x = 1; x < size - 1; x++) {
            int rgb = image.getRGB(x, size / 2);
            if ((rgb >>> 24) != 255 || (rgb & 255) < 96 || (rgb & 255) > 160)
                throw new AssertionError("Aliased preview at " + dpi + " x=" + x + " " + Integer.toHexString(rgb));
        }
    }

    // 图标经过面板平移和缩放后仍应与原始矢量按最终像素尺寸栅格化的透明度一致。
    private static void checkEdges(double dpi) {
        var icon = ThemeIcon.load("window.close", 17);
        var image = new BufferedImage(180, 180, BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.translate(.3, .6);
            g.scale(dpi, dpi);
            icon.paintIcon(null, g, 3, 5);
        } finally {
            g.dispose();
        }
        int edge = (int) Math.round(icon.getIconWidth() * dpi);
        var raw = LMIconManager.raster("window.close", edge);
        int left = (int) Math.round(3 * dpi + .3), top = (int) Math.round(5 * dpi + .6);
        for (int x = 0; x < edge; x++)
            for (int y = 0; y < edge; y++)
                if (raw.getRGB(x, y) >>> 24 != image.getRGB(left + x, top + y) >>> 24)
                    throw new AssertionError("Icon resampled at " + dpi + " (" + x + ", " + y + ")");
    }
}
