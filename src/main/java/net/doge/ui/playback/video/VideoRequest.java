package net.doge.ui.playback.video;

import net.doge.app.GlobalExecutors;
import net.doge.catalog.detail.ResourceDetails;
import net.doge.catalog.detail.VideoSource;
import net.doge.catalog.model.NetMvInfo;
import net.doge.playback.engine.gstreamer.GstMediaSession;

import javax.swing.*;
import java.io.File;
import java.util.concurrent.Future;
import java.util.function.Consumer;

// 一次只允许最后一条打开请求接管窗口，取消后即使提供方忽略中断也不会交接。
public final class VideoRequest {
    private long generation;
    private Future<?> pending;

    public void open(ResourceDetails details, NetMvInfo item, File file, int quality,
                     Consumer<VideoSource> complete, Consumer<RuntimeException> failed) {
        cancel();
        long ticket = generation;
        NetMvInfo snapshot = item.copyForResolution();
        pending = GlobalExecutors.requestExecutor.submit(() -> {
            try {
                VideoSource source = VideoSource.resolve(details, snapshot, file, quality);
                if (Thread.currentThread().isInterrupted()) return;
                GstMediaSession.initialize();
                SwingUtilities.invokeLater(() -> finish(ticket, () -> complete.accept(source)));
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
