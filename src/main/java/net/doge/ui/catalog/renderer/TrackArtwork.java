package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.util.core.img.ImageUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.concurrent.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 仅异步读取已有封面文件，滚动时限制解码队列及缩略图内存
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
    private final Set<String> pending = new HashSet<>();

    BufferedImage get(JList<?> list, int index, NetMusicInfo info) {
        String key = info.toAlbumImageFileName();
        if (cache.containsKey(key)) return cache.get(key);
        if (!pending.add(key)) return null;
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
                        pending.remove(key);
                        cache.put(key, thumbnail);
                        if (thumbnail != null && index < list.getModel().getSize() && list.getModel().getElementAt(index) == info) {
                            Rectangle bounds = list.getCellBounds(index, index);
                            if (bounds != null) list.repaint(bounds);
                        }
                    });
                }
            });
        } catch (RejectedExecutionException busy) {
            pending.remove(key);
        }
        return null;
    }

    void refresh() {
        cache.values().removeIf(Objects::isNull);
    }
}
