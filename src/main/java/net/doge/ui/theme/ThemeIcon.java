package net.doge.ui.theme;

import net.doge.infra.image.ImageUtil;
import net.doge.infra.resources.manager.LMIconManager;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

// 仅由外部 SVG 生成，始终对原始遮罩着色，避免误染专辑图片
public final class ThemeIcon extends ImageIcon {
    private static final Map<Key, Image> cache = new LinkedHashMap<Key, Image>(128, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Image> entry) {
            return size() > 640;
        }
    };
    private final Image mask;

    // 图像资源层只缓存未着色的像素，每个组件独立持有图标。
    public static ThemeIcon load(String key) {
        return load(key, 0);
    }

    public static ThemeIcon load(String key, int size) {
        return new ThemeIcon(LMIconManager.getImage(key, size));
    }

    // 对图标保留原始遮罩，普通图片的像素操作仍由 ImageUtil 完成。
    public static ImageIcon dye(ImageIcon icon, Color color) {
        if (icon == null) return null;
        if (icon instanceof ThemeIcon) return ((ThemeIcon) icon).tint(color);
        return new ImageIcon(ImageUtil.dye(icon.getImage(), color));
    }

    public ThemeIcon(Image mask) {
        this(mask, mask);
    }

    private ThemeIcon(Image mask, Image image) {
        super(image);
        this.mask = mask;
    }

    public ThemeIcon tint(Color color) {
        synchronized (cache) {
            Image image = cache.computeIfAbsent(new Key(mask, color), k -> ImageUtil.dye(mask, color));
            return new ThemeIcon(mask, image);
        }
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
