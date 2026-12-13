package net.doge.ui.catalog.renderer;

import net.doge.app.GlobalExecutors;
import net.doge.catalog.model.ArtworkQueue;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.image.ImageFiles;
import net.doge.infra.image.ImageUtil;
import net.doge.ui.widget.list.CustomList;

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
    private final Map<String, BufferedImage> cache = new LinkedHashMap<String, BufferedImage>(128, .75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> entry) {
            return size() > 192;
        }
    };
    private final Map<String, Object> pending = new HashMap<>();
    private final Map<String, Object> pendingPreviews = new HashMap<>();
    private final Map<String, BufferedImage> previews = new LinkedHashMap<String, BufferedImage>(64, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> entry) {
            return size() > 96;
        }
    };
    private static final Set<CustomList<?>> DEFERRED = Collections.newSetFromMap(new WeakHashMap<>());

    BufferedImage get(CustomList<?> list, NetMusicInfo info) {
        String key = info.toAlbumImageFileName();
        if (cache.containsKey(key)) {
            BufferedImage local = cache.get(key);
            return local != null ? local : preview(list, info.getAlbumThumbUrl());
        }
        if (pending.containsKey(key)) return null;
        Object request = new Object();
        pending.put(key, request);
        try {
            LOADER.execute(() -> {
                BufferedImage image = null;
                try {
                    if (info.hasAlbumImage()) {
                        BufferedImage full = info.getAlbumImage();
                        if (full != null) image = ImageUtil.width(full, scale(48));
                    }
                } finally {
                    BufferedImage thumbnail = image;
                    SwingUtilities.invokeLater(() -> {
                        if (pending.remove(key, request)) {
                            cache.put(key, thumbnail);
                            if (thumbnail != null || info.getAlbumThumbUrl() != null) repaint(list, key);
                        }
                        // 快速滚动挤满队列时，等释放槽位再让最新视口补交请求。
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

    // 写入完成后废弃同名文件之前的读取结果，包含仍在队列里的旧请求。
    // 磁盘未命中后，仅实际绘制的行发起预览请求，同一专辑的多行共享结果。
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
                    image = ImageUtil.width(ImageFiles.readFromUrl(url), scale(48));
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

    void invalidate(CustomList<?> list, NetMusicInfo info) {
        String key = info.toAlbumImageFileName();
        cache.remove(key);
        pending.remove(key);
        repaint(list, key);
    }

    private void repaint(CustomList<?> list, String key) {
        list.repaintVisibleRows(row -> row instanceof NetMusicInfo && key.equals(((NetMusicInfo) row).toAlbumImageFileName()));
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
