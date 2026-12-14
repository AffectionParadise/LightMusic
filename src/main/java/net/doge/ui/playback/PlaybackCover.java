package net.doge.ui.playback;

import net.doge.app.GlobalExecutors;
import net.doge.infra.image.ImageConstants;
import net.doge.infra.image.ImageSampling;
import net.doge.infra.image.ImageUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.infra.log.LogUtil;
import net.doge.ui.core.animation.CoverMotion;
import net.doge.ui.widget.label.PreviewIcon;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.concurrent.Future;

// 播放页原图、设备尺寸和后台渲染任务由同一个对象维护。
public final class PlaybackCover {
    private final AlbumCoverLabel label;
    private BufferedImage source = ImageConstants.DEFAULT_IMG;
    private RenderKey displayed, pending;
    private Future<?> task;

    private record RenderKey(BufferedImage source, int size, int pixels) {}

    public PlaybackCover(AlbumCoverLabel label) {
        this.label = label;
        label.addPropertyChangeListener("graphicsConfiguration", event -> resize());
        label.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent event) {
                resize();
            }
        });
    }

    public BufferedImage source() {
        return source;
    }

    // 仅在事件线程切换原图和处理完成的快照。
    public void set(BufferedImage image) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> set(image));
            return;
        }
        source = image;
        resize();
    }

    // 屏幕缩放变化时保持逻辑布局，按新的物理像素数重建阴影与圆角。
    public void resize() {
        int size = Math.min(label.getWidth(), label.getHeight());
        if (size <= ScaleUtil.scale(16) || source == null) return;
        int pixels = ImageSampling.pixels(size, ScaleUtil.deviceScale(label));
        var next = new RenderKey(source, size, pixels);
        label.setPreview(displayed != null && displayed.source == source ? null : source);
        if (next.equals(pending)) return;
        if (task != null) task.cancel(false);
        pending = null;
        task = null;
        if (next.equals(displayed) || GlobalExecutors.imageExecutor.isShutdown()) return;
        pending = next;
        task = GlobalExecutors.imageExecutor.submit(() -> {
            try {
                int shadow = Math.round(PlaybackSidebar.shadowInset(size) * ((float) pixels / size));
                int edge = pixels - 2 * shadow;
                BufferedImage scaled = ImageSampling.cover(next.source, edge, edge);
                BufferedImage rounded = ImageUtil.radius(scaled, CoverMotion.cornerArc(edge));
                ImageIcon icon = new CoverIcon(ImageUtil.outerShadow(rounded, shadow), size);
                SwingUtilities.invokeLater(() -> finish(next, icon));
            } catch (RuntimeException failure) {
                SwingUtilities.invokeLater(() -> finish(next, null));
                LogUtil.error("处理播放页封面失败", failure);
            }
        });
    }

    // 即使快速切歌后回到了同一张图，也只接受最后一个任务。
    private void finish(RenderKey request, ImageIcon icon) {
        if (pending != request) return;
        pending = null;
        task = null;
        if (source != request.source || icon == null) return;
        label.setIcon(icon);
        label.setPreview(null);
        displayed = request;
    }

    // 底栏跨屏时从原图按当前显示器的像素密度重新生成缩略图。
    public static ImageIcon thumbnail(BufferedImage image) {
        return PreviewIcon.cover(image, ScaleUtil.scale(42));
    }

    // ImageIcon 交给布局的是逻辑尺寸，透视变换仍可读取高分辨率原图。
    private static final class CoverIcon extends ImageIcon {
        private final int size;

        CoverIcon(BufferedImage image, int size) {
            super(image);
            this.size = size;
        }

        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            ImageSampling.draw((Graphics2D) g, (BufferedImage) getImage(), x, y, size, size);
        }
    }
}
