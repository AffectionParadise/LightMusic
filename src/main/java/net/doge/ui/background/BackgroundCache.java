package net.doge.ui.background;

import net.doge.ui.background.renderer.Artwork;
import net.doge.ui.theme.resource.ThemeRepository;
import net.doge.infra.log.LogUtil;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.IOException;
import java.util.*;

// 复用近期素材和静态帧，帧缓存按实际像素内存淘汰，动态帧不进入缓存。
public final class BackgroundCache {
    private static final long LIMIT = 32L * 1024 * 1024;
    private final Map<List<?>, BufferedImage> frames = new LinkedHashMap<>(16, .75f, true);
    private final Map<Object, Artwork> sources = new LinkedHashMap<>(4, .75f, true);
    private long bytes;

    synchronized Artwork resolve(BackgroundSettings s, BufferedImage album, BufferedImage theme) {
        Object key = theme;
        if (s.source == BackgroundSource.ALBUM && album != null) key = album;
        boolean fallback = false;
        if (s.source == BackgroundSource.IMAGE) {
            try {
                Path file = Paths.get(s.image);
                if (s.image.isEmpty() || !Files.isRegularFile(file) || Files.size(file) > 32L * 1024 * 1024)
                    throw new IOException("Missing or oversized background");
                key = Arrays.asList(file, Files.getLastModifiedTime(file), Files.size(file));
                Artwork cached = sources.get(key);
                if (cached != null) return cached;
                try (InputStream in = Files.newInputStream(file)) {
                    Artwork image = new Artwork(ThemeRepository.readImage(in, 2048), false);
                    return remember(key, image);
                }
            } catch (Exception ex) {
                key = Arrays.asList(s.image, theme);
                if (!sources.containsKey(key) && !s.image.isEmpty())
                    LogUtil.error("读取背景图片失败，使用当前主题", ex);
                fallback = true;
            }
        }
        if (s.source == BackgroundSource.COLOR) key = s.color;
        Artwork cached = sources.get(key);
        if (cached != null) return cached;
        BufferedImage source;
        if (fallback) {
            source = theme;
        } else if (key instanceof Integer) {
            source = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
            source.setRGB(0, 0, s.color);
        } else source = (BufferedImage) key;
        return remember(key, new Artwork(source, fallback));
    }

    private Artwork remember(Object key, Artwork artwork) {
        sources.put(key, artwork);
        if (sources.size() > 3) sources.remove(sources.keySet().iterator().next());
        return artwork;
    }

    synchronized BufferedImage get(List<?> key) {
        return frames.get(key);
    }

    synchronized void put(List<?> key, BufferedImage image) {
        if (frames.containsKey(key)) return;
        frames.put(key, image);
        bytes += size(image);
        Iterator<BufferedImage> iterator = frames.values().iterator();
        while (bytes > LIMIT || frames.size() > 48) {
            bytes -= size(iterator.next());
            iterator.remove();
        }
    }

    private long size(BufferedImage image) {
        return 4L * image.getWidth() * image.getHeight();
    }
}
