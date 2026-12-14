package net.doge.ui.theme;

import net.doge.infra.image.ImageUtil;
import net.doge.infra.resources.manager.LMIconManager;
import net.doge.util.core.collection.MapUtil;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.util.Map;
import javax.swing.*;

// 仅由外部 SVG 生成，始终对原始遮罩着色，避免误染专辑图片
public final class ThemeIcon extends ImageIcon {
    private static final Map<Key, Image> cache = MapUtil.lruCache(640);
    private final Image mask;
    private final String resource;
    private final Color tint;

    // 图像资源层只缓存未着色的像素，每个组件独立持有图标。
    public static ThemeIcon load(String key) {
        return load(key, 0);
    }

    public static ThemeIcon load(String key, int size) {
        Image mask = LMIconManager.getImage(key, size);
        return new ThemeIcon(mask, mask, key, null);
    }

    // 对图标保留原始遮罩，普通图片的像素操作仍由 ImageUtil 完成。
    public static ImageIcon dye(ImageIcon icon, Color color) {
        if (icon == null) return null;
        if (icon instanceof ThemeIcon) return ((ThemeIcon) icon).tint(color);
        return new ImageIcon(ImageUtil.dye(icon.getImage(), color));
    }

    public ThemeIcon(Image mask) {
        this(mask, mask, null, null);
    }

    private ThemeIcon(Image mask, Image image, String resource, Color tint) {
        super(image);
        this.mask = mask;
        this.resource = resource;
        this.tint = tint;
    }

    public ThemeIcon tint(Color color) {
        synchronized (cache) {
            Image image = cache.computeIfAbsent(new Key(mask, color), k -> ImageUtil.dye(mask, color));
            return new ThemeIcon(mask, image, resource, color);
        }
    }

    // 从原始矢量资源按目标尺寸重新栅格化，避免重复缩放已经着色的图标。
    public ThemeIcon atSize(int size) {
        return resource == null ? this : load(resource, size);
    }

    // 从目标画笔获取实际像素比例，兼容跨屏、离屏快照及打印画布。
    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        int width = getIconWidth(), height = getIconHeight();
        if (resource != null && !resource.startsWith("payment.") && g instanceof Graphics2D canvas) {
            var transform = canvas.getTransform();
            double scale = Math.max(Math.abs(transform.getScaleX()), Math.abs(transform.getScaleY()));
            // 静态图标直接落在设备像素边界。分数 DPI 下再缩放一次会同时模糊水平和垂直笔画。
            if (scale > 0 && scale <= 4 && transform.getShearX() == 0 && transform.getShearY() == 0
                    && transform.getScaleX() > 0 && Math.abs(transform.getScaleX() - transform.getScaleY()) < 1e-6) {
                int pixels = Math.max(1, (int) Math.round(Math.max(width, height) * scale));
                Image source = pixels == Math.max(width, height) ? mask : LMIconManager.raster(resource, pixels);
                Image result = source;
                if (tint != null) synchronized (cache) {
                    result = cache.computeIfAbsent(new Key(source, tint), key -> ImageUtil.dye(source, tint));
                }
                double sx = transform.getScaleX(), sy = transform.getScaleY();
                double left = Math.round(transform.getTranslateX() + x * sx) - transform.getTranslateX();
                double top = Math.round(transform.getTranslateY() + y * sy) - transform.getTranslateY();
                canvas.drawImage(result, new AffineTransform(1 / sx, 0, 0, 1 / sy, left / sx, top / sy), c);
                return;
            }
        }
        super.paintIcon(c, g, x, y);
    }

    private static final class Key {
        final Image image;
        final Color color;

        Key(Image image, Color color) {
            this.image = image;
            this.color = color;
        }

        @Override
        public int hashCode() {
            return 31 * System.identityHashCode(image) + color.getRGB();
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key && ((Key) o).image == image && ((Key) o).color.equals(color);
        }
    }
}
