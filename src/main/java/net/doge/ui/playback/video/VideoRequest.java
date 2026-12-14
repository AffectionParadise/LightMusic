package net.doge.ui.playback.video;

import net.doge.app.GlobalExecutors;
import net.doge.catalog.detail.ResourceDetails;
import net.doge.catalog.detail.VideoSource;
import net.doge.catalog.model.NetMvInfo;
import net.doge.playback.engine.gstreamer.GstMediaSession;

import javax.swing.*;
import java.io.File;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.function.Consumer;

// 一次只允许最后一条打开请求接管窗口，取消后即使提供方忽略中断也不会交接。
public final class VideoRequest {
    private long generation;
    private Future<?> pending;

    // 仅真实可见的视频视图触发，测试、纯音频和隐藏标签页无需创建视频接收端。
    public static void anticipate(JComponent view) {
        if (view.isShowing()) GstMediaSession.warmVideo(() -> new VideoFrames().createSink());
    }

    public void open(ResourceDetails details, NetMvInfo item, File file, int quality,
                     Consumer<VideoSource> complete, Consumer<RuntimeException> failed) {
        cancel();
        long ticket = generation;
        NetMvInfo snapshot = item.copyForResolution();
        // 插件发现与地址解析并行，取消单个请求不会中断整个应用共享的原生初始化。
        var engine = CompletableFuture.runAsync(GstMediaSession::initialize, GlobalExecutors.requestExecutor);
        pending = GlobalExecutors.requestExecutor.submit(() -> {
            try {
                VideoSource source = VideoSource.resolve(details, snapshot, file, quality);
                if (Thread.currentThread().isInterrupted()) return;
                engine.whenComplete((ignored, error) -> SwingUtilities.invokeLater(() -> finish(ticket, () -> {
                    if (error == null) complete.accept(source);
                    else if (error.getCause() instanceof RuntimeException cause) failed.accept(cause);
                    else failed.accept(new IllegalStateException("GStreamer initialization failed", error));
                })));
            } catch (RuntimeException failure) {
                SwingUtilities.invokeLater(() -> finish(ticket, () -> failed.accept(failure)));
            }
        });
    }

    private void finish(long ticket, Runnable action) {
        if (ticket != generation) return;
        pending = null;
        action.run();
    }

    public boolean cancel() {
        generation++;
        if (pending == null) return false;
        pending.cancel(true);
        pending = null;
        return true;
    }
}
