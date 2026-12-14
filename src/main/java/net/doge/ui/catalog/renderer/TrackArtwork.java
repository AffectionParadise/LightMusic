package net.doge.ui.catalog.renderer;

import net.doge.app.GlobalExecutors;
import net.doge.catalog.model.ArtworkQueue;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.infra.image.ImageFiles;
import net.doge.infra.image.ImageSampling;
import net.doge.library.metadata.MediaUtil;
import net.doge.library.model.AudioFile;
import net.doge.ui.widget.list.CustomList;
import net.doge.util.core.collection.MapUtil;

import javax.swing.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static net.doge.infra.image.ScaleUtil.deviceScale;
import static net.doge.ui.widget.list.MusicColumnLayout.COVER_EDGE;

// 优先异步读取磁盘封面，缺失时按可见行加载有限数量的专辑预览。
final class TrackArtwork {
    private static final ThreadPoolExecutor LOADER = new ThreadPoolExecutor(0, 1, 10, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(48), task -> {
        Thread worker = new Thread(task, "list-artwork");
        worker.setDaemon(true);
        return worker;
    });
    // 按请求尺寸记录清晰度，即使上游只给了小图，也不会每帧重复解码。
    private record Thumbnail(int requested, BufferedImage image) {}

    private final Map<String, Thumbnail> cache = MapUtil.lruCache(192);
    private record AlbumKey(String id, String title, String artist) {}
    private final Map<AlbumKey, String> fileNames = MapUtil.lruCache(256);
    private final Map<String, Object> pending = new HashMap<>();
    private final Map<String, Object> pendingPreviews = new HashMap<>();
    private final Map<String, Thumbnail> previews = MapUtil.lruCache(96);
    private static final Set<CustomList<?>> DEFERRED = Collections.newSetFromMap(new WeakHashMap<>());

    // 本地文件使用绝对路径，网络资源沿用专辑缓存标识，列表绘制期间不访问磁盘。
    private String key(MusicResource item) {
        if (item instanceof AudioFile file) return "file:" + file.getAbsolutePath();
        NetMusicInfo song = (NetMusicInfo) item;
        var key = new AlbumKey(song.getId(), song.getName(), song.getArtist());
        return fileNames.computeIfAbsent(key, ignored -> song.toAlbumImageFileName());
    }

    BufferedImage get(CustomList<?> list, MusicResource item) {
        return get(list, item, null);
    }

    // 播放器的大图只作为缺失封面的补充，同样先在后台生成缩略图。
    BufferedImage get(CustomList<?> list, MusicResource item, BufferedImage playing) {
        return get(list, item, playing, ImageSampling.pixels(COVER_EDGE, deviceScale(list)));
    }

    BufferedImage get(CustomList<?> list, MusicResource item, BufferedImage playing, int size) {
        String key = key(item);
        NetMusicInfo info = item instanceof NetMusicInfo ? (NetMusicInfo) item : null;
        Thumbnail cached = cache.get(key);
        String url = info == null ? null : info.getAlbumThumbUrl();
        if (cached != null && cached.image == null && playing == null) return preview(list, url, size);
        // 同一曲目只保留最清晰的一份，升级分辨率时继续展示旧图，不回退到占位符。
        if (cached != null && cached.image != null && cached.requested >= size) return cached.image;
        Thumbnail fallback = cached != null && cached.image != null ? cached : previews.get(url);
        BufferedImage previous = fallback == null ? null : fallback.image;
        if (pending.containsKey(key)) return previous;
        Object request = new Object();
        pending.put(key, request);
        try {
            LOADER.execute(() -> {
                BufferedImage image = null;
                try {
                    BufferedImage full = playing;
                    if (full == null && info != null && info.hasAlbumImage()) full = info.getAlbumImage();
                    if (full == null && item instanceof AudioFile && ((AudioFile) item).isFile())
                        full = MediaUtil.getAlbumImage((AudioFile) item);
                    image = thumbnail(full, size);
                } finally {
                    BufferedImage result = image;
                    SwingUtilities.invokeLater(() -> {
                        if (pending.remove(key, request)) {
                            // 仅升级清晰度时，暂时读不到原图也继续保留已有缩略图。
                            boolean upgrading = cached != null && cached.requested > 0 && cached.image != null;
                            cache.put(key, new Thumbnail(size, result == null && upgrading ? cached.image : result));
                            if (result != null || info != null && info.getAlbumThumbUrl() != null) repaint(list, key);
                        }
                        if (!DEFERRED.isEmpty() && LOADER.getQueue().remainingCapacity() > 0) {
                            for (CustomList<?> waiting : DEFERRED) waiting.repaint();
                            DEFERRED.clear();
                        }
                    });
                }
            });
        } catch (RejectedExecutionException busy) {
            pending.remove(key);
            DEFERRED.add(list);
        }
        return previous;
    }

    // 与歌曲行的封面尺寸一致，避免直接把数千像素的原图缩到几十像素时产生锐利锯齿。
    private BufferedImage thumbnail(BufferedImage image, int size) {
        if (image == null) return null;
        // 直接从原图中心裁取目标像素，低分辨率来源只在最终绘制时放大。
        int edge = Math.min(size, Math.min(image.getWidth(), image.getHeight()));
        return ImageSampling.cover(image, edge, edge);
    }

    private BufferedImage preview(CustomList<?> list, String url, int size) {
        if (url == null || !(url.startsWith("https://") || url.startsWith("http://"))) return null;
        Thumbnail cached = previews.get(url);
        if (cached != null && (cached.image == null || cached.requested >= size)) return cached.image;
        BufferedImage previous = cached == null ? null : cached.image;
        Object active = pendingPreviews.get(url);
        if (active != null) {
            ArtworkQueue.prioritize(active);
            return previous;
        }
        Object ticket = new Object();
        pendingPreviews.put(url, ticket);
        try {
            ArtworkQueue.submit(GlobalExecutors.imageExecutor, ticket, () -> {
                BufferedImage image = null;
                try {
                    image = thumbnail(ImageFiles.readFromUrl(url), size);
                } finally {
                    BufferedImage result = image;
                    SwingUtilities.invokeLater(() -> {
                        if (!pendingPreviews.remove(url, ticket)) return;
                        previews.put(url, new Thumbnail(size, result == null ? previous : result));
                        if (result != null) list.repaintVisibleRows(row -> row instanceof NetMusicInfo
                                && url.equals(((NetMusicInfo) row).getAlbumThumbUrl()));
                    });
                }
            });
            ArtworkQueue.prioritize(ticket);
        } catch (RejectedExecutionException stopped) {
            pendingPreviews.remove(url);
        }
        return previous;
    }

    // 复制到其他列表的曲目仍按相同的磁盘缓存键刷新。
    void invalidate(CustomList<?> list, Set<Object> items) {
        Set<String> keys = new HashSet<>();
        for (Object item : items) {
            if (!(item instanceof MusicResource)) continue;
            String key = key((MusicResource) item);
            if (!keys.add(key)) continue;
            // 作废旧请求，但在新的磁盘读取结束前保留当前封面。
            cache.computeIfPresent(key, (k, old) -> old.image == null ? null : new Thumbnail(0, old.image));
            pending.remove(key);
        }
        if (!keys.isEmpty())
            list.repaintVisibleRows(row -> row instanceof MusicResource && keys.contains(key((MusicResource) row)));
    }

    private void repaint(CustomList<?> list, String key) {
        list.repaintVisibleRows(row -> row instanceof MusicResource && key.equals(key((MusicResource) row)));
    }

    void modelChanged() {
        fileNames.clear();
        pending.clear();
        refresh();
    }

    void refresh() {
        cache.values().removeIf(entry -> entry.image == null);
        previews.values().removeIf(entry -> entry.image == null);
    }
}
