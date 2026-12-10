package net.doge.entity.core.player;

import com.sun.jna.Library;
import net.doge.constant.core.player.EqualizerData;
import net.doge.constant.core.ui.spectrum.SpectrumConstants;
import net.doge.exception.media.GstMediaException;
import net.doge.exception.media.GstMediaException.Kind;
import net.doge.util.core.log.LogUtil;
import net.doge.util.core.math.MathUtil;
import org.freedesktop.gstreamer.*;
import org.freedesktop.gstreamer.elements.PlayBin;
import org.freedesktop.gstreamer.elements.PlayFlags;
import org.freedesktop.gstreamer.event.SeekFlags;
import org.freedesktop.gstreamer.event.SeekType;
import org.freedesktop.gstreamer.lowlevel.GstNative;
import org.freedesktop.gstreamer.lowlevel.annotations.CallerOwnsReturn;
import org.freedesktop.gstreamer.query.Query;

import javax.swing.*;
import java.net.URI;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 一个音频或视频播放会话。管线操作串行执行，界面回调交给 EDT
 */
public final class GstMediaSession implements AutoCloseable {
    private static final double NANOS_PER_SECOND = 1_000_000_000d;
    private static final int GST_PERCENT_MAX = 1_000_000;
    private static final Set<SeekFlags> SEEK_FLAGS = EnumSet.of(SeekFlags.FLUSH, SeekFlags.ACCURATE);
    private static final ScheduledThreadPoolExecutor MEDIA_THREAD = new ScheduledThreadPoolExecutor(1, task -> {
        Thread thread = new Thread(task, "LightMusic GStreamer");
        thread.setDaemon(true);
        return thread;
    });

    static {
        MEDIA_THREAD.setRemoveOnCancelPolicy(true);
    }

    public interface Listener {
        default void stateChanged() {
        }

        default void timeChanged(double position, double duration, double buffered) {
        }

        default void spectrum(float[] magnitudes) {
        }

        default void ended() {
        }

        default void failed(GstMediaException failure) {
        }
    }

    private final PlayBin pipeline;
    private final Bin audioFilter;
    private final Element equalizer;
    private final Element panorama;
    private final Element videoSink;
    private final Bus bus;
    private final boolean network;
    private final AtomicBoolean closed = new AtomicBoolean();
    private final AtomicBoolean updateQueued = new AtomicBoolean();
    private final AtomicReference<float[]> magnitudes = new AtomicReference<>();
    private final ScheduledFuture<?> clock;
    private volatile Listener listener = new Listener() {
    };
    private volatile boolean playing;
    private volatile boolean desiredPlaying;
    private volatile double position;
    private volatile double duration;
    private volatile double bufferedProgress;
    private volatile boolean failed;
    private volatile boolean prepared;

    // 以下状态只在媒体线程读写
    private boolean live;
    private boolean buffering;
    private Element downloadBuffer;
    private boolean atEnd;
    private double rate = 1;
    private double appliedRate = 1;
    private Double pendingSeek;
    private long seekSettlingUntil;
    private long nextBufferQuery;
    private boolean bufferQueryAvailable = true;

    // Java 绑定尚未封装缓冲区间查询，复用其原生类型映射和所有权管理
    public interface BufferingApi extends Library {
        BufferingApi INSTANCE = GstNative.load(BufferingApi.class);

        @CallerOwnsReturn
        Query gst_query_new_buffering(Format format);

        void gst_query_parse_buffering_range(Query query, int[] format, long[] start, long[] stop, long[] estimatedTotal);

        int gst_query_get_n_buffering_ranges(Query query);

        int gst_query_parse_nth_buffering_range(Query query, int index, long[] start, long[] stop);
    }

    public static synchronized void initialize() {
        try {
            if (!Gst.isInitialized()) {
                GstNativeRuntime.prepare();
                Gst.init(Version.of(1, 20));
                GstNativeRuntime.configureAudioOutput();
            }
        } catch (RuntimeException | LinkageError failure) {
            throw new GstMediaException(Kind.RUNTIME, "GStreamer 1.20+ runtime could not be loaded", failure);
        }
    }

    public GstMediaSession(String source, boolean bilibili, Element videoSink) {
        URI uri = URI.create(source.replace(" ", "%20"));
        if (!uri.isAbsolute()) throw new IllegalArgumentException("Media URI must be absolute: " + uri);
        this.network = !"file".equalsIgnoreCase(uri.getScheme());
        this.videoSink = videoSink;
        initialize();

        try {
            pipeline = new PlayBin("lightmusic-player");
        } catch (RuntimeException | LinkageError failure) {
            throw new GstMediaException(Kind.RUNTIME, "GStreamer playbin is unavailable", failure);
        }
        Bin filter = null;
        Element eq = null, balance = null;
        try {
            Set<PlayFlags> flags = EnumSet.of(PlayFlags.AUDIO, PlayFlags.SOFT_VOLUME);
            if (network) {
                flags.add(PlayFlags.BUFFERING);
                // HTTP 渐进下载记录已缓存的区间，便于时间条显示可播放的范围
                if ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme())) {
                    flags.add(PlayFlags.DOWNLOAD);
                    watchDownloadBuffer();
                }
            }
            if (videoSink != null) {
                flags.add(PlayFlags.VIDEO);
                pipeline.setVideoSink(videoSink);
            }
            pipeline.setFlags(flags);
            if (videoSink == null) {
                filter = Gst.parseBinFromDescription("audioconvert ! audioresample ! audio/x-raw,rate=44100,channels=2"
                        + " ! scaletempo ! equalizer-10bands name=eq ! audiopanorama name=balance"
                        + " ! spectrum bands=" + SpectrumConstants.NUM_BANDS
                        + " threshold=" + SpectrumConstants.THRESHOLD + " interval="
                        + Math.round(SpectrumConstants.UPDATE_INTERVAL * NANOS_PER_SECOND), true);
                eq = filter.getElementByName("eq");
                balance = filter.getElementByName("balance");
            } else filter = Gst.parseBinFromDescription("audioconvert ! scaletempo", true);
            pipeline.set("audio-filter", filter);
            // URI 保持 UTF-8 百分号编码，避免 Windows 默认代码页破坏中文路径
            pipeline.setURI(URI.create(uri.toASCIIString()));
            if (bilibili && network)
                pipeline.connect((PlayBin.SOURCE_SETUP) (player, sourceElement) -> setReferer(sourceElement));
        } catch (RuntimeException | LinkageError failure) {
            pipeline.dispose();
            if (filter != null) filter.dispose();
            if (eq != null) eq.dispose();
            if (balance != null) balance.dispose();
            throw new GstMediaException(Kind.RUNTIME, "Required GStreamer playback plugins could not be initialized", failure);
        }
        audioFilter = filter;
        equalizer = eq;
        panorama = balance;
        bus = pipeline.getBus();
        bindBus();
        clock = MEDIA_THREAD.scheduleWithFixedDelay(this::tick, 40, 40, TimeUnit.MILLISECONDS);
    }

    // B 站资源沿用服务端所需的 Referer，其他来源使用插件默认设置
    private void setReferer(Element source) {
        if (!source.listPropertyNames().contains("extra-headers")) return;
        Structure headers = Structure.fromString("headers, Referer=(string)\"https://www.bilibili.com/\";");
        try {
            source.set("extra-headers", headers);
        } finally {
            headers.dispose();
        }
    }

    // 下载缓冲器可能在解码器就绪或产生缓冲消息前就已开始接收数据
    private void watchDownloadBuffer() {
        pipeline.connect((Bin.DEEP_ELEMENT_ADDED) (parent, child, element) -> {
            ElementFactory factory = element.getFactory();
            if (factory != null && "downloadbuffer".equals(factory.getName()))
                submit(() -> downloadBuffer = element);
        });
        pipeline.connect((Bin.DEEP_ELEMENT_REMOVED) (parent, child, element) -> submit(() -> {
            if (element.equals(downloadBuffer)) downloadBuffer = null;
        }));
    }

    private void bindBus() {
        bus.connect((Bus.STATE_CHANGED) (source, before, after, pending) -> {
            if (closed.get() || !pipeline.equals(source)) return;
            submit(() -> onStateChanged(after));
        });
        bus.connect((Bus.BUFFERING) (source, percent) -> submit(() -> onBuffering(percent)));
        bus.connect((Bus.ASYNC_DONE) source -> submit(() -> {
            if (prepared && pendingSeek != null) applySeek();
        }));
        bus.connect((Bus.EOS) source -> submit(() -> {
            atEnd = true;
            playing = desiredPlaying = false;
            post(() -> listener.ended());
        }));
        bus.connect((Bus.ERROR) (source, code, message) -> {
            if (closed.get()) return;
            String type = "";
            if (source instanceof Element) {
                ElementFactory factory = ((Element) source).getFactory();
                if (factory != null) type = factory.getKlass();
            }
            Kind kind = type.contains("Sink/Audio") ? Kind.OUTPUT
                    : network && type.contains("Source") ? Kind.NETWORK : Kind.PLAYBACK;
            String detail = source.getName() + " (" + code + "): " + message;
            submit(() -> fail(new GstMediaException(kind, detail, null)));
        });
        if (equalizer != null) bus.connect("element", (source, message) -> {
            if (closed.get()) return;
            Structure data = message.getStructure();
            if (data == null || !data.hasName("spectrum")) return;
            List<Float> values = data.getValues(Float.class, "magnitude");
            float[] levels = new float[values.size()];
            for (int i = 0; i < levels.length; i++) levels[i] = values.get(i);
            magnitudes.set(levels);
        });
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void prepare() {
        submit(() -> {
            StateChangeReturn result = pipeline.pause();
            live = result == StateChangeReturn.NO_PREROLL;
        });
    }

    public void play() {
        desiredPlaying = true;
        submit(() -> {
            if (atEnd) seekOnMediaThread(0);
            if (!buffering || live) pipeline.play();
        });
    }

    public void pause() {
        desiredPlaying = false;
        submit(() -> pipeline.pause());
    }

    public boolean isPlaying() {
        return playing && desiredPlaying && !closed.get();
    }

    public boolean isPlayRequested() {
        return desiredPlaying && !closed.get();
    }

    public boolean isPrepared() {
        return prepared;
    }

    public boolean hasFailed() {
        return failed;
    }

    public double getPositionSeconds() {
        return position;
    }

    public double getDurationSeconds() {
        return duration;
    }

    public double getBufferedSeconds() {
        return duration * bufferedProgress;
    }

    public double getBufferedProgress() {
        return bufferedProgress;
    }

    public void seek(double seconds) {
        if (Double.isFinite(seconds)) submit(() -> seekOnMediaThread(seconds));
    }

    public void setRate(double value) {
        if (!Double.isFinite(value) || value <= 0) return;
        submit(() -> {
            if (rate == value) return;
            rate = value;
            if (prepared) applySeek();
        });
    }

    public void setVolume(double value) {
        submit(() -> pipeline.setVolume(value));
    }

    public void setMute(boolean mute) {
        submit(() -> pipeline.set("mute", mute));
    }

    public void setBalance(double value) {
        if (panorama != null) submit(() -> panorama.set("panorama", MathUtil.clamp(value, -1, 1)));
    }

    public void setEqualizer(double[] values) {
        if (equalizer == null) return;
        double[] gains = values.clone();
        submit(() -> {
            for (int i = 0; i < Math.min(gains.length, EqualizerData.BAND_NUM); i++)
                equalizer.set("band" + i, MathUtil.clamp(gains[i], EqualizerData.MIN_GAIN, EqualizerData.MAX_GAIN));
        });
    }

    private void onStateChanged(State state) {
        if (state == State.PAUSED || state == State.PLAYING) {
            prepared = true;
            if (pendingSeek != null || rate != appliedRate) applySeek();
        }
        playing = state == State.PLAYING && !atEnd;
        post(() -> listener.stateChanged());
    }

    private void onBuffering(int percent) {
        if (!network || live) return;
        boolean waiting = percent < 100;
        if (buffering == waiting) return;
        buffering = waiting;
        if (waiting) pipeline.pause();
        else if (desiredPlaying) pipeline.play();
    }

    private void seekOnMediaThread(double seconds) {
        pendingSeek = Math.max(0, duration > 0 ? Math.min(seconds, duration) : seconds);
        if (prepared) applySeek();
    }

    private void applySeek() {
        double target = pendingSeek == null ? position : pendingSeek;
        long nanos = Math.round(target * NANOS_PER_SECOND);
        if (!pipeline.seek(rate, Format.TIME, SEEK_FLAGS, SeekType.SET, nanos, SeekType.NONE, -1)) return;
        position = target;
        if (network && pendingSeek != null) {
            bufferedProgress = getPositionProgress();
            nextBufferQuery = 0;
        }
        pendingSeek = null;
        appliedRate = rate;
        atEnd = false;
        seekSettlingUntil = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(100);
        publishClock();
    }

    private void tick() {
        if (closed.get() || failed) return;
        try {
            double previousPosition = position, previousDuration = duration, previousBuffer = bufferedProgress;
            if (prepared) {
                long length = pipeline.queryDuration(Format.TIME);
                long time = pipeline.queryPosition(Format.TIME);
                if (length > 0) duration = length / NANOS_PER_SECOND;
                if (time >= 0 && System.nanoTime() >= seekSettlingUntil) position = time / NANOS_PER_SECOND;
            }
            updateBufferedProgress();
            if (position != previousPosition || duration != previousDuration || bufferedProgress != previousBuffer || magnitudes.get() != null)
                publishClock();
        } catch (RuntimeException failure) {
            fail(new GstMediaException(Kind.PLAYBACK, "GStreamer playback clock failed", failure));
        }
    }

    private void updateBufferedProgress() {
        if (!network) {
            bufferedProgress = duration > 0 ? 1 : 0;
            return;
        }
        long now = System.nanoTime();
        if (!bufferQueryAvailable || now < nextBufferQuery || (!prepared && downloadBuffer == null)) return;
        nextBufferQuery = now + TimeUnit.MILLISECONDS.toNanos(300);
        double current = getPositionProgress();
        try {
            double end = current;
            if (prepared && duration > 0)
                end = queryBufferedEnd(pipeline, Format.TIME, duration * NANOS_PER_SECOND, current);
            if (end <= current) {
                // 解码器读到时长之前，先从下载缓冲器获取已下载比例
                Element source = downloadBuffer != null ? downloadBuffer : pipeline;
                end = queryBufferedEnd(source, Format.PERCENT, GST_PERCENT_MAX, current);
            }
            bufferedProgress = MathUtil.clamp(end, current, 1);
        } catch (RuntimeException | LinkageError failure) {
            bufferQueryAvailable = false;
            bufferedProgress = current;
            LogUtil.error("查询 GStreamer 缓冲进度失败", failure);
        }
    }

    private double getPositionProgress() {
        return duration > 0 ? MathUtil.clamp(position / duration, 0, 1) : 0;
    }

    // 跳播后只显示从当前位置连续可播放的区间，避免将两段缓存之间的空白画满
    private double queryBufferedEnd(Element source, Format format, double total, double current) {
        BufferingApi api = BufferingApi.INSTANCE;
        Query query = api.gst_query_new_buffering(format);
        try {
            if (!source.query(query)) return current;
            long end = Math.round(current * total);
            long[] start = {-1}, stop = {-1};
            int[] reportedFormat = {-1};
            api.gst_query_parse_buffering_range(query, reportedFormat, start, stop, null);
            if (reportedFormat[0] != format.intValue()) return current;

            int ranges = api.gst_query_get_n_buffering_ranges(query);
            if (ranges == 0) {
                if (start[0] >= 0 && start[0] <= end && stop[0] > end) return stop[0] / total;
            } else {
                for (int i = 0; i < ranges; i++) {
                    if (api.gst_query_parse_nth_buffering_range(query, i, start, stop) != 0
                            && start[0] >= 0 && start[0] <= end && stop[0] > end) end = stop[0];
                }
            }
            return end / total;
        } finally {
            query.dispose();
        }
    }

    private void publishClock() {
        if (!updateQueued.compareAndSet(false, true)) return;
        post(() -> {
            updateQueued.set(false);
            listener.timeChanged(position, duration, getBufferedSeconds());
            float[] levels = magnitudes.getAndSet(null);
            if (levels != null && isPlaying()) listener.spectrum(levels);
        });
    }

    private void fail(GstMediaException failure) {
        if (failed || closed.get()) return;
        failed = true;
        playing = desiredPlaying = false;
        post(() -> listener.failed(failure));
        try {
            pipeline.stop();
        } catch (RuntimeException error) {
            LogUtil.error("停止发生错误的 GStreamer 播放管线失败", error);
        }
    }

    private void submit(Runnable action) {
        if (closed.get()) return;
        MEDIA_THREAD.execute(() -> {
            if (closed.get() || failed) return;
            try {
                action.run();
            } catch (RuntimeException failure) {
                fail(new GstMediaException(Kind.PLAYBACK, "GStreamer pipeline operation failed", failure));
            }
        });
    }

    private void post(Runnable action) {
        SwingUtilities.invokeLater(() -> {
            if (!closed.get()) action.run();
        });
    }

    // 退出进程前给已排队的管线释放留出时间。
    public static void awaitPendingClose() {
        try {
            MEDIA_THREAD.submit(() -> {
            }).get(2, TimeUnit.SECONDS);
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException failure) {
            LogUtil.error("等待 GStreamer 播放管线释放失败", failure);
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) return;
        playing = desiredPlaying = false;
        clock.cancel(false);
        MEDIA_THREAD.execute(() -> {
            try {
                downloadBuffer = null;
                bus.setFlushing(true);
                pipeline.stop();
                bus.dispose();
                pipeline.dispose();
                if (equalizer != null) equalizer.dispose();
                if (panorama != null) panorama.dispose();
                audioFilter.dispose();
                if (videoSink != null) videoSink.dispose();
            } catch (RuntimeException failure) {
                LogUtil.error("释放 GStreamer 播放管线失败", failure);
            }
        });
    }
}
