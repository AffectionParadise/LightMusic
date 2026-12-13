package net.doge.ui.theme;

import net.doge.infra.image.ImageUtil;
import net.doge.infra.resources.manager.LMIconManager;
import net.doge.util.core.collection.MapUtil;

import java.awt.*;
import java.util.Map;
import javax.swing.*;

// 仅由外部 SVG 生成，始终对原始遮罩着色，避免误染专辑图片
public final class ThemeIcon extends ImageIcon {
    private static final Map<Key, Image> cache = MapUtil.lruCache(640);
    private final Image mask;
    private final String resource;

    // 图像资源层只缓存未着色的像素，每个组件独立持有图标。
    public static ThemeIcon load(String key) {
        return load(key, 0);
    }

    public static ThemeIcon load(String key, int size) {
        Image mask = LMIconManager.getImage(key, size);
        return new ThemeIcon(mask, mask, key);
    }

    // 对图标保留原始遮罩，普通图片的像素操作仍由 ImageUtil 完成。
    public static ImageIcon dye(ImageIcon icon, Color color) {
        if (icon == null) return null;
        if (icon instanceof ThemeIcon) return ((ThemeIcon) icon).tint(color);
        return new ImageIcon(ImageUtil.dye(icon.getImage(), color));
    }

    public ThemeIcon(Image mask) {
        this(mask, mask, null);
    }

    private ThemeIcon(Image mask, Image image, String resource) {
        super(image);
        this.mask = mask;
        this.resource = resource;
    }

    public ThemeIcon tint(Color color) {
        synchronized (cache) {
            Image image = cache.computeIfAbsent(new Key(mask, color), k -> ImageUtil.dye(mask, color));
            return new ThemeIcon(mask, image, resource);
        }
    }

    // 从原始矢量资源按目标尺寸重新栅格化，避免重复缩放已经着色的图标。
    public ThemeIcon atSize(int size) {
        return resource == null ? this : load(resource, size);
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
