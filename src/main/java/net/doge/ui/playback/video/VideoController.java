package net.doge.ui.playback.video;

import net.doge.catalog.detail.ResourceDetails;
import net.doge.catalog.detail.VideoSource;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.log.LogUtil;
import net.doge.playback.PlaybackEnvironment;
import net.doge.playback.engine.gstreamer.GstMediaException;
import net.doge.playback.engine.gstreamer.GstMediaSession;
import net.doge.playback.engine.gstreamer.VideoStreams;

import javax.swing.*;
import java.util.concurrent.TimeUnit;

// 窗口只订阅状态，播放意图独立于缓冲和重建期间的管线状态。
public final class VideoController implements AutoCloseable {
    public interface View {
        void attach(VideoFrames video);

        void state(String key, boolean playing, boolean retry);

        void clock(double position, double duration, boolean seekable);

        void configure(GstMediaSession session);

        void streams(VideoStreams streams);
    }

    private final PlaybackEnvironment environment;
    private final ResourceDetails details;
    private final View view;
    private final VideoRequest request = new VideoRequest();
    private VideoSource source, rollback;
    private GstMediaSession current;
    private Timer retry;
    private boolean desired = true, closed, adaptive, attemptedAdaptive, ended, failed, resolving;
    private long generation, stableSince, seekUntil;
    private double position, pending = -1;
    private int networkRetries, outputRetries;
    private String status = "";
    private boolean bypassCache;

    public VideoController(PlaybackEnvironment environment, ResourceDetails details, VideoSource source, View view) {
        this.environment = environment;
        this.details = details;
        this.source = source;
        this.view = view;
    }

    public GstMediaSession session() {
        return current;
    }

    public VideoSource source() {
        return source;
    }

    public String status() {
        return status;
    }

    public int retries() {
        return networkRetries + outputRetries;
    }

    private void state(String key) {
        status = key;
        view.state(key, desired, failed);
    }

    // 初始打开、音频输出变化、质量切换和重试均由此交接会话。
    public void rebuild() {
        if (closed) return;
        long ticket = ++generation;
        cancelTasks();
        if (current != null) {
            if (pending < 0 && current.isPrepared() && !ended && !current.hasFailed())
                position = current.getPositionSeconds();
            current.close();
            current = null;
        }
        if (pending >= 0) position = pending;
        pending = -1;
        failed = false;
        stableSince = 0;
        state("video.preparing");
        VideoFrames video = new VideoFrames();
        GstMediaSession.openVideo(source.uri.toASCIIString(), source.item.getSource() == NetResourceSource.BI,
                video::createSink, environment.getAudioOutputSettings(), environment.getMediaNetworkSettings(), adaptive,
                bypassCache ? null : source.cacheKey(), environment.cacheLimitBytes(), SwingUtilities::invokeLater, session -> {
                    if (closed || generation != ticket) {
                        session.close();
                        return;
                    }
                    current = session;
                    adaptive = session.usesAdaptivePipeline();
                    view.attach(video);
                    listen(session);
                    view.configure(session);
                    if (position > 0) session.restorePlayback(position, desired);
                    else {
                        session.prepare();
                        if (desired) session.play();
                    }
                }, error -> {
                    if (!closed && generation == ticket) error(error);
                });
    }

    private void listen(GstMediaSession session) {
        session.setListener(new GstMediaSession.Listener() {
            private boolean probed;

            @Override
            public void stateChanged() {
                if (session != current || failed || ended || resolving || retry != null) return;
                if (!session.isPrepared()) state("video.preparing");
                else if (session.isNetworkLoading() && desired) state("video.buffering");
                else state(desired ? "" : "video.paused");
                if (session.isPrepared() && !probed) {
                    probed = true;
                    session.readVideoStreams(streams -> {
                        if (session == current) view.streams(streams);
                    });
                }
            }

            @Override
            public void timeChanged(double seconds, double duration, double buffered) {
                if (session != current || failed || ended || session.hasFailed()) return;
                if (!probed && session.isPrepared()) stateChanged();
                if (pending >= 0 && Math.abs(seconds - pending) > .45 && System.nanoTime() < seekUntil) return;
                pending = -1;
                position = seconds;
                view.clock(seconds, duration, session.canSeek());
                if (!session.isPlaying() || session.isNetworkLoading()) stableSince = 0;
                else {
                    rollback = null;
                    if (stableSince == 0) stableSince = System.nanoTime();
                    if (System.nanoTime() - stableSince > TimeUnit.SECONDS.toNanos(10))
                        outputRetries = networkRetries = 0;
                }
            }

            @Override
            public void ended() {
                if (session != current) return;
                ended = true;
                desired = false;
                position = 0;
                pending = -1;
                state("video.ended");
                view.clock(0, session.getDurationSeconds(), session.canSeek());
            }

            @Override
            public void failed(GstMediaException failure) {
                if (session == current) error(failure);
            }
        });
    }

    // 解析期间保留旧流。加载失败可回到旧画质，重试计数按错误类型隔离。
    public void quality(int quality) {
        if (closed || source.file != null) return;
        resolve(quality, true);
    }

    private void resolve(int quality, boolean switching) {
        cancelTasks();
        resolving = true;
        state("video.loading");
        request.open(details, source.item, source.file, quality, resolved -> {
            resolving = false;
            if (switching && current != null && !current.hasFailed()) {
                rollback = source;
                adaptive = attemptedAdaptive = false;
            }
            if (switching) bypassCache = false;
            source = resolved;
            rebuild();
        }, failure -> {
            resolving = false;
            if (switching && current != null && !current.hasFailed()) state("video.qualityFailed");
            else error(new GstMediaException(GstMediaException.Kind.NETWORK, "Video resolution", failure));
        });
    }

    private void error(GstMediaException failure) {
        if (closed || retry != null) return;
        LogUtil.error("视频播放失败 " + failure.getKind(), failure);
        // 失效缓存只重试一次原网络流，设备错误不影响缓存。
        if (!bypassCache && current != null && current.isCachedMedia()
                && failure.getKind() != GstMediaException.Kind.OUTPUT) {
            current.invalidateCachedMedia();
            bypassCache = true;
            rebuild();
            return;
        }
        if (rollback != null) {
            source = rollback;
            rollback = null;
            adaptive = false;
            rebuild();
            return;
        }
        boolean network = failure.getKind() == GstMediaException.Kind.NETWORK && source.file == null;
        if (network && !attemptedAdaptive && current != null && current.needsAdaptivePipeline()) {
            attemptedAdaptive = adaptive = true;
            rebuild();
            return;
        }
        boolean reconnect = network && ++networkRetries <= environment.getMediaNetworkSettings().retries;
        boolean reset = failure.getKind() == GstMediaException.Kind.OUTPUT && ++outputRetries <= 2;
        if (reconnect || reset) {
            state("video.retrying");
            retry = new Timer(reconnect ? Math.min(5000, 500 * networkRetries) : 300, event -> {
                if (retry != event.getSource() || closed) return;
                retry = null;
                if (reconnect) resolve(source.requestedQuality, false);
                else rebuild();
            });
            retry.setRepeats(false);
            retry.start();
        } else {
            failed = true;
            state(network ? "video.networkFailed" : failure.getKind() == GstMediaException.Kind.OUTPUT
                    ? "video.outputFailed" : "video.decodeFailed");
        }
    }

    public void retry() {
        if (!failed || closed) return;
        failed = false;
        networkRetries = outputRetries = 0;
        if (source.file == null) resolve(source.requestedQuality, false);
        else rebuild();
    }

    public void toggle() {
        if (failed) {
            retry();
            return;
        }
        desired = !desired;
        ended = false;
        if (current != null && !current.hasFailed()) {
            if (desired) current.play();
            else current.pause();
        }
        state(retry != null || resolving || current == null ? status : desired ? "" : "video.paused");
    }

    public void seek(double seconds) {
        if (current == null || !current.canSeek() || !Double.isFinite(seconds)) return;
        double end = current.getSeekEndSeconds();
        if (end <= 0) return;
        ended = false;
        pending = Math.max(current.getSeekStartSeconds(), Math.min(end, seconds));
        seekUntil = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        current.seek(pending);
    }

    public void skip(int seconds) {
        seek((pending >= 0 ? pending : position) + seconds);
    }

    private void cancelTasks() {
        if (retry != null) retry.stop();
        retry = null;
        resolving = false;
        request.cancel();
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        generation++;
        cancelTasks();
        if (current != null) current.close();
        current = null;
    }
}
