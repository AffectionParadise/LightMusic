package net.doge.ui.widget.list.renderer.base;

import java.awt.image.BufferedImage;
import java.lang.ref.WeakReference;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

// 所有列表在 EDT 共享已缩放和裁圆角的封面，原图可随旧模型释放。
final class ListArtworkCache {
    private static final long MAX_PIXELS = 6_000_000;
    private final Map<Key, BufferedImage> previews = new LinkedHashMap<>(64, .75f, true);
    private long pixels;

    // 原图被异步替换、尺寸改变或裁剪形状变化时，旧预览不会命中。
    BufferedImage get(BufferedImage source, int width, int height, int arc) {
        return previews.get(new Key(source, width, height, arc));
    }

    // 按总像素和数量双重限制内存，拒绝缓存时绘制方仍可复用工作缓冲。
    boolean put(BufferedImage source, BufferedImage preview, int arc) {
        long size = pixels(preview);
        if (size > MAX_PIXELS) return false;
        BufferedImage previous = previews.put(new Key(source, preview.getWidth(), preview.getHeight(), arc), preview);
        pixels += size - (previous == null ? 0 : pixels(previous));
        Iterator<BufferedImage> oldest = previews.values().iterator();
        while (previews.size() > 192 || pixels > MAX_PIXELS) {
            pixels -= pixels(oldest.next());
            oldest.remove();
        }
        return true;
    }

    private static long pixels(BufferedImage image) {
        return (long) image.getWidth() * image.getHeight();
    }

    // 使用引用身份区分不同封面，避免大图被缓存键长期持有。
    private static final class Key extends WeakReference<BufferedImage> {
        private final int width, height, arc, hash;

        Key(BufferedImage image, int width, int height, int arc) {
            super(image);
            this.width = width;
            this.height = height;
            this.arc = arc;
            hash = ((System.identityHashCode(image) * 31 + width) * 31 + height) * 31 + arc;
        }

        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public boolean equals(Object obj) {
            if (obj == this) return true;
            if (!(obj instanceof Key)) return false;
            Key key = (Key) obj;
            BufferedImage source = get();
            return source != null && source == key.get() && width == key.width && height == key.height && arc == key.arc;
        }
    }
}
