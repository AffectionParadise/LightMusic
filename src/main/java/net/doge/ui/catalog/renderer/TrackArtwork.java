package net.doge.ui.catalog.renderer;

import net.doge.app.GlobalExecutors;
import net.doge.catalog.model.ArtworkQueue;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.infra.image.ImageFiles;
import net.doge.infra.image.ImageUtil;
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

import static net.doge.infra.image.ScaleUtil.scale;

// 优先异步读取磁盘封面，缺失时按可见行加载有限数量的专辑预览。
final class TrackArtwork {
    private static final ThreadPoolExecutor LOADER = new ThreadPoolExecutor(0, 1, 10, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(48), task -> {
        Thread worker = new Thread(task, "list-artwork");
        worker.setDaemon(true);
        return worker;
    });
    private final Map<String, BufferedImage> cache = MapUtil.lruCache(192);
    private final Map<String, Object> pending = new HashMap<>();
    private final Map<String, Object> pendingPreviews = new HashMap<>();
    private final Map<String, BufferedImage> previews = MapUtil.lruCache(96);
    private static final Set<CustomList<?>> DEFERRED = Collections.newSetFromMap(new WeakHashMap<>());

    // 本地文件使用绝对路径，网络资源沿用专辑缓存标识，列表绘制期间不访问磁盘。
    private String key(MusicResource item) {
        return item instanceof AudioFile ? "file:" + ((AudioFile) item).getAbsolutePath()
                : ((NetMusicInfo) item).toAlbumImageFileName();
    }

    BufferedImage get(CustomList<?> list, MusicResource item) {
        return get(list, item, null);
    }

    // 播放器的大图只作为缺失封面的补充，同样先在后台生成缩略图。
    BufferedImage get(CustomList<?> list, MusicResource item, BufferedImage playing) {
        String key = key(item);
        NetMusicInfo info = item instanceof NetMusicInfo ? (NetMusicInfo) item : null;
        BufferedImage cached = cache.get(key);
        if (cached != null) return cached;
        if (cache.containsKey(key) && playing == null)
            return info == null ? null : preview(list, info.getAlbumThumbUrl());
        if (pending.containsKey(key)) return null;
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
                    image = thumbnail(full);
                } finally {
                    BufferedImage result = image;
                    SwingUtilities.invokeLater(() -> {
                        if (pending.remove(key, request)) {
                            cache.put(key, result);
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
        return null;
    }

    // 与歌曲行的封面尺寸一致，避免直接把数千像素的原图缩到几十像素时产生锐利锯齿。
    private BufferedImage thumbnail(BufferedImage image) {
        return image == null ? null : ImageUtil.width(ImageUtil.cropCenterSquare(image), scale(40));
    }

    private BufferedImage preview(CustomList<?> list, String url) {
        if (url == null || !(url.startsWith("https://") || url.startsWith("http://"))) return null;
        if (previews.containsKey(url)) return previews.get(url);
        Object active = pendingPreviews.get(url);
        if (active != null) {
            ArtworkQueue.prioritize(active);
            return null;
        }
        Object ticket = new Object();
        pendingPreviews.put(url, ticket);
        try {
            ArtworkQueue.submit(GlobalExecutors.imageExecutor, ticket, () -> {
                BufferedImage image = null;
                try {
                    image = thumbnail(ImageFiles.readFromUrl(url));
                } finally {
                    BufferedImage result = image;
                    SwingUtilities.invokeLater(() -> {
                        if (!pendingPreviews.remove(url, ticket)) return;
                        previews.put(url, result);
                        if (result != null) list.repaintVisibleRows(row -> row instanceof NetMusicInfo
                                && url.equals(((NetMusicInfo) row).getAlbumThumbUrl()));
                    });
                }
            });
            ArtworkQueue.prioritize(ticket);
        } catch (RejectedExecutionException stopped) {
            pendingPreviews.remove(url);
        }
        return null;
    }

    // 复制到其他列表的曲目仍按相同的磁盘缓存键刷新。
    void invalidate(CustomList<?> list, Set<Object> items) {
        Set<String> keys = new HashSet<>();
        for (Object item : items) {
            if (!(item instanceof MusicResource)) continue;
            String key = key((MusicResource) item);
            if (!keys.add(key)) continue;
            cache.remove(key);
            pending.remove(key);
        }
        if (!keys.isEmpty())
            list.repaintVisibleRows(row -> row instanceof MusicResource && keys.contains(key((MusicResource) row)));
    }

    private void repaint(CustomList<?> list, String key) {
        list.repaintVisibleRows(row -> row instanceof MusicResource && key.equals(key((MusicResource) row)));
    }

    void modelChanged() {
        pending.clear();
        refresh();
    }

    void refresh() {
        cache.values().removeIf(Objects::isNull);
        previews.values().removeIf(Objects::isNull);
    }
}
