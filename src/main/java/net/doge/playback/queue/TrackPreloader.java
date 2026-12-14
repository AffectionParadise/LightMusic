package net.doge.playback.queue;

import net.doge.catalog.detail.ResourceDetails;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.source.SourceResolver;
import net.doge.infra.log.LogUtil;
import net.doge.library.metadata.MediaUtil;
import net.doge.library.model.AudioFile;
import net.doge.playback.MusicPlayer;
import net.doge.playback.PlaybackEnvironment;
import net.doge.playback.PlaybackPreferences;
import net.doge.playback.engine.AudioOutputSettings;
import net.doge.playback.engine.gstreamer.GstMediaSession;
import net.doge.util.core.text.StringUtil;

import java.util.concurrent.*;
import java.util.function.Consumer;

// 按当前会话、队列位置和资源实例识别预加载任务，只有实际接管时才消费播放顺序。
public final class TrackPreloader implements AutoCloseable {
    private final MusicPlayer player;
    private final PlaybackEnvironment environment;
    private final ResourceDetails details;
    private final SourceResolver sources;
    private final Consumer<QueuedTrack> gapless;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "LightMusic next track");
        thread.setDaemon(true);
        return thread;
    });
    private volatile QueuedTrack current;

    public TrackPreloader(MusicPlayer player, PlaybackEnvironment environment, ResourceDetails details,
                          SourceResolver sources, Consumer<QueuedTrack> gapless) {
        this.player = player;
        this.environment = environment;
        this.details = details;
        this.sources = sources;
        this.gapless = gapless;
    }

    public synchronized void plan(GstMediaSession origin, MusicResource resource, int index, PlaybackPreferences settings) {
        if (worker.isShutdown()) return;
        if (current != null && current.origin == origin && current.resource == resource
                && current.index == index && current.preferences.equals(settings)) return;
        discard();
        QueuedTrack track = new QueuedTrack(origin, resource, index, settings);
        current = track;
        track.task = worker.submit(() -> prepare(track));
    }

    public QueuedTrack current() {
        return current;
    }

    // 接管前再次检查身份。成功后原子转交会话所有权，取消操作不能关闭已投入播放的管线。
    public synchronized boolean adopt(QueuedTrack track, GstMediaSession next) {
        if (current != track || track.cancelled) return false;
        synchronized (track) {
            if (!player.adoptSession(track.origin, next, track.file(), track.info())) return false;
            track.prepared = null;
            track.cancelled = true;
            current = null;
        }
        track.origin.cancelGapless();
        return true;
    }

    public synchronized void discard() {
        QueuedTrack track = current;
        if (track == null) return;
        current = null;
        synchronized (track) {
            track.cancelled = true;
            track.task.cancel(true);
            track.origin.cancelGapless();
            if (track.prepared != null) track.prepared.close();
        }
    }

    @Override
    public synchronized void close() {
        discard();
        worker.shutdownNow();
    }

    private void prepare(QueuedTrack track) {
        try {
            if (track.cancelled) return;
            AudioFile file = track.file();
            NetMusicInfo info = track.info();
            String source;
            if (file != null) {
                if (!file.exists()) return;
                if (!file.isIntegrated()) MediaUtil.fillAudioFileInfo(file);
                source = file.toURI().toString();
            } else {
                if (!player.hasCachedMedia(info)) {
                    details.fillMusicInfo(info);
                    if (track.cancelled) return;
                    NetMusicInfo resolved = info.copyForPlayback();
                    sources.fillMusicUrl(resolved, net.doge.playback.AudioQuality.request(false));
                    synchronized (track) {
                        if (track.cancelled) return;
                        info.applyPlaybackUrl(resolved);
                    }
                }
                source = info.getPlayUrl();
            }
            synchronized (track) {
                if (track.cancelled) return;
                if (StringUtil.notEmpty(source) && track.preferences.transition == PlaybackPreferences.Transition.GAPLESS
                        && track.origin.offerGapless(source, info != null && info.getSource() == NetResourceSource.BI,
                        player.getMediaCache(info), () -> gapless.accept(track))) return;
            }
            AudioOutputSettings output = environment.getMusicOutputSettings();
            if (output.mode == AudioOutputSettings.Mode.EXCLUSIVE) return;
            GstMediaSession prepared = player.createSession(file, info, output, false, false);
            synchronized (track) {
                if (track.cancelled) {
                    prepared.close();
                    return;
                }
                track.prepared = prepared;
                prepared.prepare();
            }
        } catch (Exception | LinkageError failure) {
            if (!track.cancelled) LogUtil.error("预加载下一首歌曲失败", failure);
        }
    }

    public static final class QueuedTrack {
        public final GstMediaSession origin;
        public final MusicResource resource;
        public final int index;
        public final PlaybackPreferences preferences;
        private volatile boolean cancelled;
        private volatile GstMediaSession prepared;

        private Future<?> task;

        private QueuedTrack(GstMediaSession origin, MusicResource resource, int index, PlaybackPreferences preferences) {
            this.origin = origin;
            this.resource = resource;
            this.index = index;
            this.preferences = preferences;
        }

        public AudioFile file() {
            return resource instanceof AudioFile ? (AudioFile) resource : null;
        }

        public NetMusicInfo info() {
            return resource instanceof NetMusicInfo ? (NetMusicInfo) resource : null;
        }

        // 独占输出不能同时打开两条管线，未完成预滚时仍采用正常切歌。
        public GstMediaSession ready(boolean overlap, double speed) {
            GstMediaSession next = prepared;
            if (cancelled || next == null || !next.readyForTransition()) return null;
            if (overlap && !canOverlap(origin.getDurationSeconds(), origin.getPositionSeconds(),
                    next.getDurationSeconds(), speed, preferences.fadeSeconds)) return null;
            return next;
        }
    }

    // 短曲交叉淡化最长占任一首歌的一半，速度将真实秒数转换为媒体时间。
    static boolean canOverlap(double duration, double position, double nextDuration, double speed, int seconds) {
        double remaining = duration - position;
        double fade = Math.min(seconds * speed, duration / 2);
        if (nextDuration > 0) fade = Math.min(fade, nextDuration / 2);
        return remaining > 0 && remaining <= fade;
    }
}
