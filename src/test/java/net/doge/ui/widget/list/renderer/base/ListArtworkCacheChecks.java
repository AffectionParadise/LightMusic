package net.doge.ui.widget.list.renderer.base;

import java.awt.image.BufferedImage;

// 保护滚动缓存的尺寸、裁剪形状和容量限制，封面替换后必须立即重新渲染。
public final class ListArtworkCacheChecks {
    public static void main(String[] args) {
        ListArtworkCache cache = new ListArtworkCache();
        BufferedImage[] sources = new BufferedImage[193];
        BufferedImage preview = image(32);
        for (int i = 0; i < sources.length; i++) sources[i] = image(2);
        for (int i = 0; i < 192; i++) cache.put(sources[i], preview, 6);
        require(cache.get(sources[0], 32, 32, 6) == preview, "missing preview");
        require(cache.get(sources[0], 31, 32, 6) == null, "width");
        require(cache.get(sources[0], 32, 31, 6) == null, "height");
        require(cache.get(sources[0], 32, 32, 32) == null, "shape");
        require(cache.get(image(2), 32, 32, 6) == null, "replacement");
        cache.put(sources[192], preview, 6);
        require(cache.get(sources[1], 32, 32, 6) == null, "least recently used");
        require(cache.get(sources[0], 32, 32, 6) == preview, "retained preview");
        BufferedImage large = image(256);
        for (int i = 0; i < 100; i++) cache.put(sources[i], large, 10);
        require(cache.get(sources[0], 256, 256, 10) == null, "pixel budget");
        require(cache.get(sources[99], 256, 256, 10) == large, "recent replacement");
    }

    private static BufferedImage image(int size) {
        return new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB_PRE);
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
