package net.doge.playback.engine.gstreamer;

import com.sun.jna.Library;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.PointerByReference;
import net.doge.infra.log.LogUtil;
import net.doge.playback.audio.AudioEffectSettings;
import net.doge.playback.audio.SpectrumFrame;
import net.doge.playback.cache.PlaybackCache;
import net.doge.playback.engine.*;
import net.doge.playback.engine.gstreamer.GstMediaException.Kind;
import net.doge.util.core.math.MathUtil;
import org.freedesktop.gstreamer.*;
import org.freedesktop.gstreamer.elements.AppSink;
import org.freedesktop.gstreamer.elements.PlayBin;
import org.freedesktop.gstreamer.elements.PlayFlags;
import org.freedesktop.gstreamer.event.Event;
import org.freedesktop.gstreamer.event.EventType;
import org.freedesktop.gstreamer.event.SeekFlags;
import org.freedesktop.gstreamer.event.SeekType;
import org.freedesktop.gstreamer.lowlevel.GstAPI.GErrorStruct;
import org.freedesktop.gstreamer.lowlevel.GstAPI.GstCallback;
import org.freedesktop.gstreamer.lowlevel.GstNative;
import org.freedesktop.gstreamer.lowlevel.annotations.CallerOwnsReturn;
import org.freedesktop.gstreamer.message.Message;
import org.freedesktop.gstreamer.query.Query;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static org.freedesktop.gstreamer.lowlevel.GlibAPI.GLIB_API;
import static org.freedesktop.gstreamer.lowlevel.GstMessageAPI.GSTMESSAGE_API;

/**
 * 一个音频或视频播放会话。管线操作串行执行，回调交给调用方指定的执行器
 */
public final class GstMediaSession implements AutoCloseable, PlaybackClock {
    private static final double NANOS_PER_SECOND = 1_000_000_000d;
    private static final int GST_PERCENT_MAX = 1_000_000;
    private static final long BUFFER_QUERY_INTERVAL_NANOS = TimeUnit.MILLISECONDS.toNanos(250);
    private static final long FADE_STEP_MILLIS = 8;
    private final OutputRecovery recovery = new OutputRecovery();
    private final Executor callbacks;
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

        default void spectrum(SpectrumFrame frame) {
            spectrum(frame.magnitudes(), frame.rate);
        }

        default void spectrum(float[] magnitudes, int sampleRate) {
        }

        default void ended() {
        }

        default void failed(GstMediaException failure) {
        }
    }

    private final Pipeline pipeline;
    private final AudioFilter audioFilter;
    private final Element videoSink;
    private final Bus bus;
    private final boolean network;
    private final boolean bilibili;
    private final boolean adaptive;
    private final String engineVersion;
    private final MediaNetworkSettings networkSettings;
    private volatile PlaybackCache.Entry cacheEntry;
    private final PlaybackCache.Lease cacheLease;
    private volatile boolean detectedHls;
    private String completeCachePath;
    private boolean cacheSubmitted;
    private URI downloadUri;
    private final AudioOutputSettings outputSettings;
    private AudioOutputSettings effectiveOutput;
    private volatile int outputAttempt;
    private final AtomicBoolean closed = new AtomicBoolean();
    private final AtomicBoolean updateQueued = new AtomicBoolean();
    private final AtomicReference<SpectrumFrame> magnitudes = new AtomicReference<>();
    private final AtomicLong spectrumGeneration = new AtomicLong();
    private volatile SpectrumFrame lastSpectrum;
    private final AtomicReference<AudioEffectSettings> pendingEffects = new AtomicReference<>();
    private final ScheduledFuture<?> clock;
    private volatile Listener listener = new Listener() {
    };
    private volatile boolean playing;
    private volatile boolean desiredPlaying;
    private volatile double position;
    private volatile double duration;
    private volatile BufferedRange bufferedRange = BufferedRange.EMPTY;
    private volatile boolean failed;
    private volatile boolean prepared;
    private volatile boolean buffering;
    private volatile int spectrumRate;
    private final Object gaplessLock = new Object();
    private GaplessTrack queuedTrack;
    private volatile GaplessTrack switchingTrack;
    private volatile URI currentUri;

    // 以下状态只在媒体线程读写
    private boolean live;
    private double volume = 1;
    private volatile double gain = 1;
    private long pendingFadeIn;
    private ScheduledFuture<?> fade;
    private ScheduledFuture<?> deviceRetry;
    private boolean waitingForAudioDevice;
    private boolean restoringOutputPosition;
    private String openedDefaultDevice = "";
    private volatile String disconnectedDeviceId = "";
    private Pad pcmPad;
    private volatile PcmFade pcmFade;
    private Pad fadeOutputPad;
    private Pad.PROBE fadeOutputProbe;
    private Element downloadBuffer;
    private Element lastDownloadBuffer;
    private boolean atEnd;
    private double speed = 1;
    private double appliedSpeed = 1;
    private Double pendingSeek;
    private volatile long seekSettlingUntil;
    private long nextBufferQuery;
    private boolean bufferQueryAvailable = true;
    private boolean timeBufferingKnown;
    private boolean detailsReadFailed;
    private boolean diagnosticsReadFailed;

    public interface SourceSetup extends GstCallback {
        void setup(Pipeline pipeline, Element source);
    }

    public interface HaveType extends GstCallback {
        void found(Element element, int probability, Caps format);
    }

    // Java 绑定尚未封装缓冲区间查询，复用其原生类型映射和所有权管理
    public interface BufferingApi extends Library {
        BufferingApi INSTANCE = GstNative.load(BufferingApi.class);

        @CallerOwnsReturn
        Query gst_query_new_buffering(Format format);

        void gst_query_parse_buffering_range(Query query, int[] format, long[] start, long[] stop, long[] estimatedTotal);

        int gst_query_get_n_buffering_ranges(Query query);

        int gst_query_parse_nth_buffering_range(Query query, int index, long[] start, long[] stop);

        boolean gst_pad_peer_query_duration(Pad pad, Format format, long[] duration);
    }

    public interface AudioTimingApi extends Library {
        AudioTimingApi INSTANCE = GstNative.load(AudioTimingApi.class);

        void gst_event_parse_segment(Event event, PointerByReference segment);

        long gst_segment_to_stream_time(Pointer segment, Format format, long position);
    }

    private static boolean ownsRuntime, shuttingDown;

    public static synchronized void initialize() {
        if (shuttingDown) throw new IllegalStateException("GStreamer is shutting down");
        try {
            if (!Gst.isInitialized()) {
                GstNativeRuntime.prepare();
                Gst.init(Version.of(1, 20));
                ownsRuntime = true;
                String pluginPath = System.getProperty("lightmusic.gstreamer.plugin.path");
                if (pluginPath != null && !pluginPath.trim().isEmpty())
                    Registry.get().scanPath(pluginPath.trim());
                GstNativeRuntime.configureAudioOutput();
            }
        } catch (RuntimeException | LinkageError failure) {
            throw initializationFailure("GStreamer 1.20+ runtime could not be loaded", failure);
        }
    }

    private static GstMediaException initializationFailure(String message, Throwable failure) {
        GstMediaException exception = new GstMediaException(Kind.RUNTIME, message, failure);
        GstDiagnostics.recordFailure("GStreamer", exception);
        return exception;
    }

    // 查询当前运行时是否已安装可选的音频插件
    public static boolean supportsAudioEffect(String factory) {
        initialize();
        return AudioFilter.isAvailable(factory);
    }

    public GstMediaSession(String source, boolean bilibili, Element videoSink) {
        this(source, bilibili, videoSink, new AudioOutputSettings());
    }

    public GstMediaSession(String source, boolean bilibili, Element videoSink, AudioOutputSettings outputSettings) {
        this(source, bilibili, videoSink, outputSettings, new MediaNetworkSettings(), null, null, false);
    }

    public GstMediaSession(String source, boolean bilibili, Element videoSink, AudioOutputSettings outputSettings,
                           MediaNetworkSettings networkSettings, PlaybackCache.Entry cacheEntry, PlaybackCache.Lease cacheLease,
                           boolean forceAdaptive) {
        this(source, bilibili, videoSink, outputSettings, networkSettings, cacheEntry, cacheLease, forceAdaptive, Runnable::run);
    }

    // 窗口负责投递到 EDT，无窗口调用方可以直接接收事件。
    public GstMediaSession(String source, boolean bilibili, Element videoSink, AudioOutputSettings outputSettings,
                           MediaNetworkSettings networkSettings, PlaybackCache.Entry cacheEntry, PlaybackCache.Lease cacheLease,
                           boolean forceAdaptive, Executor callbacks) {
        this.callbacks = callbacks;
        URI uri = URI.create(source.replace(" ", "%20"));
        if (!uri.isAbsolute()) throw new IllegalArgumentException("Media URI must be absolute: " + uri);
        this.network = !"file".equalsIgnoreCase(uri.getScheme());
        this.bilibili = bilibili;
        this.videoSink = videoSink;
        this.outputSettings = outputSettings;
        this.networkSettings = networkSettings;
        this.cacheEntry = cacheEntry;
        this.cacheLease = cacheLease;
        currentUri = URI.create(uri.toASCIIString());
        initialize();
        engineVersion = Gst.getVersionString();
        effectiveOutput = AudioDevices.negotiate(outputSettings);
        String path = uri.getPath();
        adaptive = network && (forceAdaptive || path != null && path.toLowerCase(Locale.ROOT).endsWith(".m3u8"))
                && adaptiveAvailable();

        try {
            pipeline = adaptive ? (Pipeline) ElementFactory.make("playbin3", "lightmusic-player") : new PlayBin("lightmusic-player");
        } catch (RuntimeException | LinkageError failure) {
            throw initializationFailure("GStreamer playbin is unavailable", failure);
        }
        AudioFilter filter = null;
        try {
            Set<PlayFlags> flags = EnumSet.of(PlayFlags.AUDIO, PlayFlags.SOFT_VOLUME);
            if (network) {
                flags.add(PlayFlags.BUFFERING);
                pipeline.set("buffer-size", networkSettings.bufferMiB * 1024 * 1024);
                if (networkSettings.bufferSeconds > 0)
                    pipeline.set("buffer-duration", TimeUnit.SECONDS.toNanos(networkSettings.bufferSeconds));
                // HTTP 渐进下载记录已缓存的区间，便于时间条显示可播放的范围
                if (!adaptive && ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
                    flags.add(PlayFlags.DOWNLOAD);
                    watchDownloadBuffer();
                }
                SourceSetup setup = (owner, element) -> configureSource(element);
                pipeline.connect("source-setup", SourceSetup.class, setup, setup);
                pipeline.connect((Bin.DEEP_ELEMENT_ADDED) (parent, child, element) -> configureNetworkElement(element));
            }
            if (videoSink != null) {
                flags.add(PlayFlags.VIDEO);
                pipeline.set("video-sink", videoSink);
            }
            if (pipeline instanceof PlayBin) ((PlayBin) pipeline).setFlags(flags);
            else pipeline.set("flags", flags.stream().mapToInt(PlayFlags::intValue).reduce(0, (a, b) -> a | b));
            filter = new AudioFilter(videoSink == null, outputSettings);
            pipeline.set("audio-filter", filter.bin);
            if (Platform.isWindows())
                pipeline.connect((Bin.DEEP_ELEMENT_ADDED) (parent, child, element) -> AudioDevices.configureSharedPlaybackSink(element));
            installSink(effectiveOutput);
            // URI 保持 UTF-8 百分号编码，避免 Windows 默认代码页破坏中文路径
            pipeline.set("uri", currentUri.toASCIIString());
            if (videoSink == null && pipeline instanceof PlayBin)
                ((PlayBin) pipeline).connect((PlayBin.ABOUT_TO_FINISH) sourceBin -> queueNextUri());
        } catch (RuntimeException | LinkageError failure) {
            pipeline.dispose();
            if (filter != null) filter.close();
            throw initializationFailure("Required GStreamer playback plugins could not be initialized", failure);
        }
        audioFilter = filter;
        bus = pipeline.getBus();
        bindBus();
        clock = MEDIA_THREAD.scheduleWithFixedDelay(this::tick, 40, 40, TimeUnit.MILLISECONDS);
    }

    // soup 与 curl 的 timeout 都以秒计，重试预算由应用统一控制
    private static boolean lizhiMedia(URI uri) {
        return uri != null && "media.tinglizhi.com".equalsIgnoreCase(uri.getHost());
    }

    private void configureSource(Element source) {
        ElementFactory factory = source.getFactory();
        if (factory == null) return;
        String name = factory.getName();
        if ("souphttpsrc".equals(name) || "curlhttpsrc".equals(name)) {
            List<String> properties = source.listPropertyNames();
            if (properties.contains("timeout")) source.set("timeout", networkSettings.timeout);
            if (properties.contains("retries")) source.set("retries", 0);
            if (!networkSettings.proxy.isEmpty() && properties.contains("proxy"))
                source.set("proxy", networkSettings.proxy);
        }
        if (!source.listPropertyNames().contains("extra-headers")) return;
        String fields;
        if (bilibili) fields = "Referer=(string)\"https://www.bilibili.com/\"";
        else if (lizhiMedia(currentUri))
            fields = "Referer=(string)\"https://www.lizhinb.com/\", Origin=(string)\"https://www.lizhinb.com\"";
        else return;
        Structure headers = Structure.fromString("headers, " + fields + ";");
        try {
            source.set("extra-headers", headers);
        } finally {
            headers.dispose();
        }
    }

    private void configureNetworkElement(Element element) {
        ElementFactory factory = element.getFactory();
        if (factory == null) return;
        String name = factory.getName();
        if ("hlsdemux2".equals(name)) {
            List<String> properties = element.listPropertyNames();
            if (properties.contains("max-retries")) element.set("max-retries", networkSettings.retries);
            if (networkSettings.bufferSeconds > 0 && properties.contains("max-buffering-time"))
                element.set("max-buffering-time", TimeUnit.SECONDS.toNanos(networkSettings.bufferSeconds));
        }
        if (!adaptive && "typefind".equals(name)) {
            HaveType find = (source, probability, caps) -> {
                if (caps.size() > 0 && "application/x-hls".equals(caps.getStructure(0).getName())) detectedHls = true;
            };
            element.connect("have-type", HaveType.class, find, find);
        }
    }

    // 下载缓冲器可能在解码器就绪或产生缓冲消息前就已开始接收数据
    private void watchDownloadBuffer() {
        pipeline.connect((Bin.DEEP_ELEMENT_ADDED) (parent, child, element) -> {
            ElementFactory factory = element.getFactory();
            if (factory != null && "downloadbuffer".equals(factory.getName())) {
                GaplessTrack next = switchingTrack;
                URI uri = next == null ? currentUri : next.uri;
                submit(() -> {
                    downloadBuffer = element;
                    downloadUri = uri;
                    completeCachePath = null;
                    cacheSubmitted = false;
                });
            }
        });
        pipeline.connect((Bin.DEEP_ELEMENT_REMOVED) (parent, child, element) -> submit(() -> {
            if (element.equals(downloadBuffer)) downloadBuffer = null;
        }));
    }

    private void bindBus() {
        if (videoSink == null)
            bus.connect("stream-start", (source, message) -> submit(this::adoptNextUri));
        bus.connect((Bus.STATE_CHANGED) (source, before, after, pending) -> {
            if (closed.get() || !pipeline.equals(source)) return;
            submitOutputEvent(() -> onStateChanged(after));
        });
        bus.connect((Bus.BUFFERING) (source, percent) -> submitOutputEvent(() -> onBuffering(percent)));
        bus.connect((Bus.ASYNC_DONE) source -> submitOutputEvent(() -> {
            if (prepared && needsSeek()) applySeek();
        }));
        bus.connect((Bus.EOS) source -> submitOutputEvent(() -> {
            boolean advance = desiredPlaying;
            atEnd = true;
            playing = desiredPlaying = false;
            if (advance) notifyListener(Listener::ended);
        }));
        bus.connect("error", (origin, message) -> readBusError(message));
        bus.connect("element", (source, message) -> {
            if (closed.get()) return;
            Structure data = message.getStructure();
            if (data == null) return;
            if (data.hasName("missing-plugin")) {
                GstDiagnostics.record("PLUGIN", diagnosticContext() + "\n" + data);
                return;
            }
            if (videoSink != null) return;
            if (data.hasName("GstCacheDownloadComplete")) {
                String path = data.getString("location");
                GstObject origin = message.getSource();
                submitOutputEvent(() -> {
                    if (path != null && origin != null && origin.equals(downloadBuffer)) {
                        completeCachePath = path;
                        storeCompletedDownload();
                    }
                });
                return;
            }
            if (!data.hasName("spectrum") || closed.get()) return;
            long generation = spectrumGeneration.get();
            long received = System.nanoTime();
            if (received < seekSettlingUntil || !desiredPlaying || buffering && !live) return;
            if (spectrumRate == 0 && message.getSource() instanceof Element)
                spectrumRate = readSampleRate((Element) message.getSource());
            List<Float> values = data.getValues(Float.class, "magnitude");
            float[] levels = new float[values.size()];
            for (int i = 0; i < levels.length; i++) levels[i] = values.get(i);
            if (generation == spectrumGeneration.get() && levels.length > 0)
                magnitudes.set(new SpectrumFrame(generation, received, spectrumRate, levels));
        });
    }

    // 原生返回的错误和调试信息在总线回调内复制，按指针释放两份副本
    private void readBusError(Message message) {
        if (closed.get()) return;
        PointerByReference error = new PointerByReference(), debug = new PointerByReference();
        try {
            GSTMESSAGE_API.gst_message_parse_error(message, error, debug);
            Pointer info = error.getValue(), debugText = debug.getValue();
            if (info == null) return;
            GErrorStruct fields = new GErrorStruct(info);
            handleBusError(message.getSource(), fields.getCode(), Objects.toString(fields.getMessage(), ""),
                    debugText == null ? "" : debugText.getString(0, "UTF-8"));
        } finally {
            if (debug.getValue() != null) GLIB_API.g_free(debug.getValue());
            if (error.getValue() != null) GLIB_API.g_error_free(error.getValue());
        }
    }

    private void handleBusError(GstObject source, int code, String message, String debug) {
        ElementFactory factory = source instanceof Element ? ((Element) source).getFactory() : null;
        String type = factory == null ? "" : factory.getKlass();
        boolean deviceLost = OutputRecovery.deviceLost(message);
        Kind kind = deviceLost || type.contains("Sink/Audio") ? Kind.OUTPUT
                : network && (type.contains("Source") || type.contains("Adaptive") || needsAdaptivePipeline()) ? Kind.NETWORK : Kind.PLAYBACK;
        String element = source == null ? pipeline.getName() : source.getName();
        if (factory != null) element += " [" + factory.getName() + "]";
        String detail = element + " (" + code + "): " + message;
        boolean outputProblem = kind == Kind.OUTPUT || detail.contains("not-negotiated");
        submitOutputEvent(() -> {
            GstDiagnostics.record(kind.name(), diagnosticContext() + "\n" + detail + (debug.isEmpty() ? "" : "\n" + debug));
            if (deviceLost || outputProblem && recovery.recent(System.nanoTime())) {
                recoverAudioDevice(detail);
                return;
            }
            if (outputProblem && fallbackOutput()) return;
            fail(new GstMediaException(kind, detail, null), false);
        });
    }

    private String diagnosticContext() {
        return (videoSink == null ? "Audio" : "Video") + " · " + (adaptive ? "playbin3" : "playbin")
                + String.format(Locale.ROOT, " · %.3f s", position);
    }

    // 视频管线在媒体命令队列中构建。接收任务后，成功和失败路径均由引擎负责释放 sink。
    public static void openVideo(String source, boolean referer, Supplier<Element> createSink, AudioOutputSettings output,
                                 MediaNetworkSettings network, boolean adaptive, String cacheKey, long cacheLimit, Executor callbacks,
                                 Consumer<GstMediaSession> ready, Consumer<GstMediaException> failed) {
        MEDIA_THREAD.execute(() -> {
            GstMediaSession session;
            Element sink = null;
            PlaybackCache.Lease lease = null;
            try {
                initialize();
                sink = createSink.get();
                PlaybackCache.Entry entry = !adaptive && network.diskCache && cacheKey != null
                        ? PlaybackCache.media(cacheKey, cacheLimit) : null;
                if (entry != null) lease = entry.open();
                String uri = lease == null ? source : lease.path.toUri().toASCIIString();
                session = new GstMediaSession(uri, referer, sink, output, network, entry, lease, adaptive, callbacks);
            } catch (RuntimeException | LinkageError failure) {
                if (lease != null) lease.close();
                if (sink != null) sink.dispose();
                callbacks.execute(() -> failed.accept(new GstMediaException(Kind.RUNTIME, "Video pipeline", failure)));
                return;
            }
            callbacks.execute(() -> ready.accept(session));
        });
    }

    public void readVideoStreams(Consumer<VideoStreams> callback) {
        if (videoSink == null) return;
        submit(() -> {
            try {
                VideoStreams streams = VideoStreams.read(pipeline, videoSink);
                post(() -> callback.accept(streams));
            } catch (RuntimeException | LinkageError error) {
                LogUtil.error("读取视频流信息失败", error);
            }
        });
    }

    // 只对提供轨道接口的 playbin 操作。关闭字幕需要清除显示标志，-1 表示自动选择。
    public void selectVideoTrack(boolean audio, int index) {
        if (!(pipeline instanceof PlayBin) || videoSink == null) return;
        submit(() -> {
            PlayBin bin = (PlayBin) pipeline;
            if (audio) {
                if (index >= 0 && index < bin.getNAudio()) bin.setCurrentAudio(index);
            } else if (index < bin.getNText()) {
                Set<PlayFlags> flags = EnumSet.copyOf(bin.getFlags());
                if (index < 0) flags.remove(PlayFlags.TEXT);
                else flags.add(PlayFlags.TEXT);
                bin.setFlags(flags);
                if (index >= 0) bin.setCurrentText(index);
            }
        });
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    // 原生完整下载消息与解码成功同时满足后才将临时数据提交到缓存
    private void storeCompletedDownload() {
        PlaybackCache.Entry entry = cacheEntry;
        if (entry == null || !prepared || completeCachePath == null || detectedHls || live || cacheSubmitted
                || !currentUri.equals(downloadUri)) return;
        String location = completeCachePath;
        completeCachePath = null;
        try {
            entry.store(Paths.get(location));
            cacheSubmitted = true;
        } catch (IOException failure) {
            LogUtil.error("读取已下载的媒体缓存失败", failure);
        }
    }

    // 部分源在传完整段后直接结束，使用上游总字节数和磁盘连续区间确认完成
    private void checkCompleteDownload() throws IOException {
        if (cacheEntry == null || !prepared || cacheSubmitted || detectedHls || live || downloadBuffer == null
                || !currentUri.equals(downloadUri)) return;
        Pad input = downloadBuffer.getStaticPad("sink");
        if (input == null) return;
        long[] bytes = {-1};
        if (!BufferingApi.INSTANCE.gst_pad_peer_query_duration(input, Format.BYTES, bytes) || bytes[0] <= 0) return;
        BufferedRange available = queryBufferedRange(downloadBuffer, Format.BYTES, bytes[0], 0);
        if (available == null || available.getStart() != 0 || available.getEnd() != 1) return;
        String location = (String) downloadBuffer.get("temp-location");
        if (location == null || Files.size(Paths.get(location)) != bytes[0]) return;
        completeCachePath = location;
        storeCompletedDownload();
    }

    public boolean needsAdaptivePipeline() {
        return detectedHls && !adaptive && adaptiveAvailable();
    }

    private static boolean adaptiveAvailable() {
        return AudioFilter.isAvailable("hlsdemux2") && AudioFilter.isAvailable("playbin3");
    }

    public boolean usesAdaptivePipeline() {
        return adaptive;
    }

    public boolean isNetworkLoading() {
        return network && !failed && (!prepared || buffering);
    }

    public boolean isCachedMedia() {
        return cacheEntry != null && cacheLease != null;
    }

    public void invalidateCachedMedia() {
        if (isCachedMedia()) cacheLease.invalidate();
    }

    // 从频谱处理器的输入格式读取实际协商的采样率
    private int readSampleRate(Element spectrum) {
        Pad input = spectrum.getStaticPad("sink");
        if (input == null) return 0;
        Caps caps = input.getCurrentCaps();
        input.dispose();
        if (caps == null) return 0;
        try {
            return caps.isEmpty() ? 0 : caps.getStructure(0).getInteger("rate");
        } finally {
            caps.dispose();
        }
    }

    public void prepare() {
        submit(() -> {
            if (waitingForAudioDevice || restoringOutputPosition) return;
            StateChangeReturn result = pipeline.pause();
            live = result == StateChangeReturn.NO_PREROLL;
        });
    }

    public void play() {
        play(0);
    }

    public void play(long fadeMillis) {
        desiredPlaying = true;
        submit(() -> {
            if (!desiredPlaying || waitingForAudioDevice || restoringOutputPosition) return;
            pendingFadeIn = fadeMillis > 0 && (!prepared || buffering && !live || atEnd) ? fadeMillis : 0;
            if (pendingFadeIn > 0) fadeTo(0, 0, null);
            else fadeTo(1, fadeMillis, null);
            if (atEnd) seekOnMediaThread(0);
            if (!buffering || live) pipeline.play();
        });
    }

    // 重连先预滚并定位，再根据最新的用户播放意图决定是否恢复
    public void restorePlayback(double seconds, boolean resume) {
        desiredPlaying = resume;
        position = Math.max(0, seconds);
        submit(() -> {
            pendingSeek = position > 0 ? position : null;
            restoringOutputPosition = true;
            cancelFade();
            gain = 0;
            applyVolume();
            live = pipeline.pause() == StateChangeReturn.NO_PREROLL;
            if (live) finishOutputRestore();
        });
    }

    public void pause() {
        pause(0);
    }

    public void pause(long fadeMillis) {
        desiredPlaying = false;
        resetSpectrum();
        submit(() -> {
            pendingFadeIn = 0;
            if (waitingForAudioDevice || restoringOutputPosition) return;
            fadeTo(0, playing && (!buffering || live) ? fadeMillis : 0, () -> {
                if (!desiredPlaying) pipeline.pause();
            }, true);
        });
    }

    public void fadeOutAndClose(long fadeMillis) {
        submit(() -> {
            pendingFadeIn = 0;
            if (waitingForAudioDevice) {
                close();
                return;
            }
            fadeTo(0, fadeMillis, this::close);
        });
    }

    public boolean readyForTransition() {
        return prepared && !buffering && !failed && !closed.get();
    }

    public AudioOutputSettings getOutputSettings() {
        return outputSettings;
    }

    // about-to-finish 在流线程触发，预先准备好 URI，回调不做文件或网络 I/O
    public boolean offerGapless(String source, boolean requiresReferer, Runnable started) {
        return offerGapless(source, requiresReferer, null, started);
    }

    public boolean offerGapless(String source, boolean requiresReferer, PlaybackCache.Entry nextCache, Runnable started) {
        URI uri = URI.create(URI.create(source.replace(" ", "%20")).toASCIIString());
        if (videoSink != null || adaptive || cacheLease != null
                || network == "file".equalsIgnoreCase(uri.getScheme()) || network && bilibili != requiresReferer
                || lizhiMedia(currentUri) != lizhiMedia(uri)
                || uri.getPath() != null && uri.getPath().toLowerCase(Locale.ROOT).endsWith(".m3u8"))
            return false;
        synchronized (gaplessLock) {
            if (uri.equals(currentUri) || switchingTrack != null) return false;
            queuedTrack = new GaplessTrack(uri, nextCache, started);
            return true;
        }
    }

    public void cancelGapless() {
        synchronized (gaplessLock) {
            queuedTrack = null;
        }
    }

    private void queueNextUri() {
        synchronized (gaplessLock) {
            if (closed.get() || !desiredPlaying || queuedTrack == null || switchingTrack != null) return;
            switchingTrack = queuedTrack;
            queuedTrack = null;
            pipeline.set("uri", switchingTrack.uri.toASCIIString());
        }
    }

    private void adoptNextUri() {
        GaplessTrack next;
        synchronized (gaplessLock) {
            if (switchingTrack == null || !isCurrentUri(switchingTrack.uri)) return;
            next = switchingTrack;
            switchingTrack = null;
            currentUri = next.uri;
            cacheEntry = next.cache;
        }
        position = duration = 0;
        resetSpectrum();
        spectrumRate = 0;
        bufferedRange = BufferedRange.EMPTY;
        nextBufferQuery = 0;
        pendingSeek = null;
        seekSettlingUntil = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(150);
        if (speed != 1) seekOnMediaThread(0);
        storeCompletedDownload();
        querySeekability();
        post(next.started);
    }

    private void installSink(AudioOutputSettings settings) {
        Element sink = AudioDevices.createSink(settings);
        try {
            pipeline.set("audio-sink", sink);
            openedDefaultDevice = settings.deviceId.isEmpty() ? systemAudioDefault() : "";
        } finally {
            if (sink != null) sink.dispose();
        }
    }

    // 独占端点打不开时尝试共享模式，随后可回退到自动设备及格式
    private boolean fallbackOutput() {
        AudioOutputSettings fallback = effectiveOutput.mode == AudioOutputSettings.Mode.EXCLUSIVE
                ? AudioDevices.negotiate(effectiveOutput.shared()) : effectiveOutput.withAutomaticFormat();
        if (fallback.equals(effectiveOutput)) fallback = effectiveOutput.automatic();
        if (fallback.equals(effectiveOutput)) return false;
        stopForOutputChange();
        startWithOutput(fallback);
        return true;
    }

    // 设备通知和 WASAPI 错误共用当前会话的输出切换，避免重复从歌曲开头加载
    public void audioDevicesChanged() {
        submit(() -> {
            if (waitingForAudioDevice) return;
            String defaultDevice = systemAudioDefault();
            if (!effectiveOutput.deviceId.isEmpty()) {
                if (AudioDevices.getDevices().stream().noneMatch(device -> device.id.equals(effectiveOutput.deviceId)))
                    recoverAudioDevice("Selected audio output was removed");
            } else if (!defaultDevice.equals(openedDefaultDevice)) {
                if (openedDefaultDevice.isEmpty() && !Platform.isWindows()) {
                    openedDefaultDevice = defaultDevice;
                } else if (Platform.isWindows() && defaultDevice.isEmpty()) {
                    recoverAudioDevice("No default audio output is available");
                } else if (!defaultDevice.isEmpty()) {
                    stopForOutputChange();
                    startWithOutput(effectiveOutput);
                }
            }
        });
    }

    // 耳机重新连接时在当前管线内替换端点，沿用原来的媒体时间和播放意图
    public void restoreAudioDevice(String deviceId) {
        submit(() -> {
            disconnectedDeviceId = "";
            AudioOutputSettings target = outputSettings.withDevice(deviceId);
            if (!waitingForAudioDevice && target.equals(effectiveOutput)) return;
            if (deviceRetry != null) {
                deviceRetry.cancel(false);
                deviceRetry = null;
            }
            waitingForAudioDevice = false;
            recovery.reset();
            stopForOutputChange();
            startWithOutput(AudioDevices.negotiate(target));
        });
    }

    public String getDisconnectedDeviceId() {
        return disconnectedDeviceId;
    }

    public void forgetDisconnectedDevice() {
        disconnectedDeviceId = "";
    }

    // 释放失效端点之后重新打开系统输出，即使默认设备 ID 没有改变也要重建
    private void recoverAudioDevice(String detail) {
        if (!recovery.begin(System.nanoTime())) {
            fail(new GstMediaException(Kind.OUTPUT, detail, null));
            return;
        }
        if (disconnectedDeviceId.isEmpty())
            disconnectedDeviceId = effectiveOutput.deviceId.isEmpty() ? openedDefaultDevice : effectiveOutput.deviceId;
        waitingForAudioDevice = true;
        stopForOutputChange();
        scheduleDefaultOutput(recovery.delayMillis());
    }

    // 系统暂时没有默认端点时保留进度，等设备出现再恢复
    private void scheduleDefaultOutput(long delay) {
        deviceRetry = MEDIA_THREAD.schedule(() -> submit(() -> {
            if (!waitingForAudioDevice) return;
            if (Platform.isWindows() && systemAudioDefault().isEmpty()) {
                scheduleDefaultOutput(500);
                return;
            }
            deviceRetry = null;
            AudioOutputSettings fallback = effectiveOutput.withDevice("").withAutomaticFormat();
            String selected = effectiveOutput.deviceId;
            // 设备列表还显示原端点时重新确认它是否已插回，避免静默换掉用户选中的输出
            if (recovery.retrySelected() && !selected.isEmpty()
                    && AudioDevices.getDevices().stream().anyMatch(device -> device.id.equals(selected))
                    && AudioDevices.isConnected(selected)) fallback = effectiveOutput;
            else if (recovery.useAutomatic()) fallback = fallback.automatic();
            else if (fallback.mode == AudioOutputSettings.Mode.EXCLUSIVE) fallback = fallback.shared();
            waitingForAudioDevice = false;
            startWithOutput(fallback);
            if (disconnectedDeviceId.equals(fallback.deviceId.isEmpty() ? openedDefaultDevice : fallback.deviceId))
                disconnectedDeviceId = "";
        }), delay, TimeUnit.MILLISECONDS);
    }

    private static String systemAudioDefault() {
        return Platform.isWindows() ? WindowsAudioEndpoint.defaultId() : AudioDevices.getDefaultDevice();
    }

    private void stopForOutputChange() {
        outputAttempt++;
        cancelFade();
        pendingFadeIn = 0;
        if (pendingSeek == null) pendingSeek = position;
        prepared = playing = buffering = live = false;
        completeCachePath = null;
        bus.setFlushing(true);
        try {
            pipeline.stop();
        } finally {
            bus.setFlushing(false);
        }
    }

    private void startWithOutput(AudioOutputSettings fallback) {
        installSink(fallback);
        effectiveOutput = fallback;
        restoringOutputPosition = true;
        gain = desiredPlaying ? 1 : 0;
        applyVolume();
        live = pipeline.pause() == StateChangeReturn.NO_PREROLL;
        if (live) finishOutputRestore();
    }

    // 新端点预滚后先定位，再按当前播放意图启动，避免漏出曲首的采样
    private void finishOutputRestore() {
        if (!restoringOutputPosition) return;
        restoringOutputPosition = false;
        gain = desiredPlaying ? 1 : 0;
        applyVolume();
        if (desiredPlaying && (!buffering || live)) pipeline.play();
    }

    private static final class GaplessTrack {
        private final URI uri;
        private final PlaybackCache.Entry cache;
        private final Runnable started;

        private GaplessTrack(URI uri, PlaybackCache.Entry cache, Runnable started) {
            this.uri = uri;
            this.cache = cache;
            this.started = started;
        }
    }

    // 切歌、定位和暂停使已经排队的旧帧失效。
    private void resetSpectrum() {
        spectrumGeneration.incrementAndGet();
        magnitudes.set(null);
        lastSpectrum = null;
    }

    public boolean supportsSpectrum() {
        return audioFilter != null && audioFilter.hasSpectrum;
    }

    public SpectrumFrame lastSpectrum() {
        SpectrumFrame frame = lastSpectrum;
        return closed.get() || frame == null || frame.generation != spectrumGeneration.get() ? null : frame;
    }

    public long spectrumGeneration() {
        return spectrumGeneration.get();
    }

    public double spectrumGain() {
        PcmFade envelope = pcmFade;
        return envelope == null ? gain : envelope.currentGain();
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

    public String getEngineVersion() {
        return engineVersion;
    }

    // 从媒体线程取诊断快照，避免 Swing 阻塞或持有原生对象
    public void readDiagnostics(Consumer<GstDiagnostics.Session> callback) {
        MEDIA_THREAD.execute(() -> {
            GstDiagnostics.Session result = null;
            if (!closed.get()) {
                try {
                    State state = pipeline.getState(0);
                    Pad input = audioFilter.bin.getStaticPad("sink");
                    boolean active = !failed && prepared && !restoringOutputPosition
                            && (state == State.PLAYING || state == State.PAUSED)
                            && input != null && input.hasCurrentCaps();
                    result = new GstDiagnostics.Session(GstDiagnostics.pipelineTree(pipeline), state, active, buffering,
                            failed, desiredPlaying, audioFilter.isOutputBypassed(), position, appliedSpeed,
                            active ? audioFilter.processingState(appliedSpeed) : Collections.emptyMap());
                } catch (RuntimeException | LinkageError failure) {
                    if (!diagnosticsReadFailed) GstDiagnostics.recordFailure("Pipeline inspection", failure);
                    diagnosticsReadFailed = true;
                }
            }
            GstDiagnostics.Session snapshot = result;
            callbacks.execute(() -> callback.accept(closed.get() ? null : snapshot));
        });
    }

    // 仅在同一管线交接下一首时需要比较 URI，兼容原生端规范化过的 URI
    private boolean isCurrentUri(URI expected) {
        String actual = (String) pipeline.get("current-uri");
        if (actual == null) return false;
        try {
            return expected.normalize().equals(URI.create(actual).normalize());
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    // 在媒体线程查询当前音轨，查询失败不会中断播放
    public void readAudioDetails(Consumer<GstAudioDetails> callback) {
        MEDIA_THREAD.execute(() -> {
            GstAudioDetails details = null;
            try {
                if (!closed.get() && !failed && prepared && !restoringOutputPosition
                        && (switchingTrack == null || isCurrentUri(currentUri))) {
                    details = GstAudioDetails.read(pipeline, audioFilter.bin, network || isCachedMedia(),
                            duration, openedDefaultDevice, this::logAudioDetailsFailure);
                }
            } catch (RuntimeException | LinkageError failure) {
                logAudioDetailsFailure(failure);
            }
            GstAudioDetails snapshot = details;
            callbacks.execute(() -> callback.accept(closed.get() ? null : snapshot));
        });
    }

    private void logAudioDetailsFailure(Throwable failure) {
        if (!detailsReadFailed) LogUtil.error("读取 GStreamer 音频详情失败", failure);
        detailsReadFailed = true;
    }

    public double getBufferedSeconds() {
        return duration * getBufferedProgress();
    }

    public double getBufferedProgress() {
        return bufferedRange.getEnd();
    }

    // 一次读取缓冲区间的起止位置，确保绘制读取同一份快照
    @Override
    public BufferedRange getBufferedRange() {
        return bufferedRange;
    }

    private volatile boolean seekable;
    private volatile double seekStart, seekEnd;
    private long nextSeekQuery;

    public double getSeekStartSeconds() {
        return seekStart;
    }

    public double getSeekEndSeconds() {
        return seekEnd > seekStart ? seekEnd : duration;
    }

    @Override
    public boolean canSeek() {
        return prepared && seekable && (!live || videoSink != null && seekEnd > seekStart);
    }

    // 在媒体线程查询实际时间定位能力，避免 UI 为直播或不可定位的流提交 Seek。
    private void querySeekability() {
        org.freedesktop.gstreamer.query.SeekingQuery query = new org.freedesktop.gstreamer.query.SeekingQuery(Format.TIME);
        try {
            boolean supported = pipeline.query(query) && query.isSeekable();
            seekStart = supported ? Math.max(0, query.getStart() / NANOS_PER_SECOND) : 0;
            seekEnd = supported ? Math.max(0, query.getEnd() / NANOS_PER_SECOND) : 0;
            seekable = supported;
        } finally {
            query.dispose();
        }
    }

    public void seek(double seconds) {
        if (Double.isFinite(seconds)) submit(() -> seekOnMediaThread(seconds));
    }

    // 通过分段速率调节播放速度，由 scaletempo 保持音高
    public void setSpeed(double value) {
        if (!Double.isFinite(value) || value <= 0) return;
        submit(() -> {
            if (speed == value) return;
            speed = value;
            audioFilter.setSpeed(value);
            if (prepared && !atEnd) applySeek();
        });
    }

    public void setVolume(double value) {
        submit(() -> {
            volume = value;
            applyVolume();
        });
    }

    // 淡化增益与用户音量分开计算，调节音量不会中断过渡
    private void applyVolume() {
        pipeline.set("volume", volume * (pcmFade == null ? gain : pcmFade.volumeFactor()));
    }

    private void fadeTo(double target, long millis, Runnable finished) {
        fadeTo(target, millis, finished, false);
    }

    private void fadeTo(double target, long millis, Runnable finished, boolean quadraticFadeOut) {
        cancelFade();
        if (millis <= 0 || gain == target) {
            gain = target;
            applyVolume();
            if (finished != null) finished.run();
            return;
        }
        if (!startPcmFade(target, millis, finished, quadraticFadeOut))
            fadeWithVolume(target, millis, finished, quadraticFadeOut);
    }

    // 淡化期间保持管线音量不变，避免每个定时器周期产生一次增益跳变。
    private boolean startPcmFade(double target, long millis, Runnable finished, boolean quadratic) {
        Element output = audioOutput();
        if (output == null) return false;
        Pad pad = output.getStaticPad("sink");
        if (pad == null) return false;
        PcmFade envelope = PcmFade.forPad(pad, gain, target, millis, quadratic);
        if (envelope == null) {
            pad.dispose();
            return false;
        }
        pcmFade = envelope;
        pcmPad = pad;
        pad.addProbe(PadProbeType.BUFFER, envelope);
        applyVolume();
        long start = System.nanoTime();
        fade = MEDIA_THREAD.scheduleWithFixedDelay(() -> {
            if (failed || closed.get()) {
                cancelFade();
                return;
            }
            long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            if (envelope.complete()) {
                gain = target;
                applyVolume();
                fade.cancel(false);
                fade = null;
                if (finished == null) cancelFade();
                else finishAfterFadeOutput(finished);
            } else if (envelope.unavailable() || elapsed > millis + 250) {
                cancelFade();
                fadeWithVolume(target, Math.max(1, millis - elapsed), finished, quadratic);
            }
        }, FADE_STEP_MILLIS, FADE_STEP_MILLIS, TimeUnit.MILLISECONDS);
        return true;
    }

    // 无法写入 PCM 或输出未协商时仍能完成暂停和关闭。
    private void fadeWithVolume(double target, long millis, Runnable finished, boolean quadraticFadeOut) {
        long start = System.nanoTime(), duration = TimeUnit.MILLISECONDS.toNanos(millis);
        double from = gain;
        fade = MEDIA_THREAD.scheduleAtFixedRate(() -> {
            if (closed.get() || failed) {
                cancelFade();
                return;
            }
            double progress = PlaybackPolicy.fadeProgress(System.nanoTime() - start, duration, quadraticFadeOut);
            gain = from + (target - from) * progress;
            applyVolume();
            if (progress >= 1) {
                cancelFade();
                if (finished != null) finishAfterFadeOutput(finished);
            }
        }, FADE_STEP_MILLIS, FADE_STEP_MILLIS, TimeUnit.MILLISECONDS);
    }

    private Element audioOutput() {
        return pipeline.getElementsRecursive().stream().filter(element -> {
            ElementFactory factory = element.getFactory();
            return factory != null && !(element instanceof Bin)
                    && (factory.getKlass().contains("Sink/Audio") || element instanceof AppSink && !element.equals(videoSink));
        }).findFirst().orElse(null);
    }

    // 等音频输出时钟走到淡出末尾，再暂停或释放管线
    private void finishAfterFadeOutput(Runnable finished) {
        Element output = audioOutput();
        fadeOutputPad = output == null ? null : output.getStaticPad("sink");
        if (fadeOutputPad == null) {
            cancelFade();
            applyVolume();
            finished.run();
            return;
        }

        AtomicLong tail = new AtomicLong(-1);
        fadeOutputProbe = (pad, info) -> {
            if (tail.get() < 0) tail.compareAndSet(-1, streamTime(pad, info.getBuffer().getPresentationTimestamp()));
            return PadProbeReturn.OK;
        };
        fadeOutputPad.addProbe(PadProbeType.BUFFER, fadeOutputProbe);

        long outputBufferMillis = output.listPropertyNames().contains("buffer-time")
                ? ((Number) output.get("buffer-time")).longValue() / 1000 : 0;
        long timeoutMillis = Math.min(600, Math.max(140, 90 + 2 * outputBufferMillis));
        long timeout = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
        fade = MEDIA_THREAD.scheduleWithFixedDelay(() -> {
            if (closed.get() || failed) {
                cancelFade();
                return;
            }
            long end = tail.get();
            if (System.nanoTime() < timeout && (end < 0 || output.queryPosition(Format.TIME) < end)) return;
            cancelFade();
            applyVolume();
            finished.run();
        }, FADE_STEP_MILLIS, FADE_STEP_MILLIS, TimeUnit.MILLISECONDS);
    }

    // 将音频缓冲区的 PTS 转换为适用于跳转和变速后的媒体时间
    private static long streamTime(Pad pad, long timestamp) {
        if (timestamp < 0) return -1;
        Event event = AudioFilter.FilterApi.INSTANCE.gst_pad_get_sticky_event(pad, EventType.SEGMENT, 0);
        if (event == null) return -1;
        try {
            PointerByReference segment = new PointerByReference();
            AudioTimingApi.INSTANCE.gst_event_parse_segment(event, segment);
            Pointer timeline = segment.getValue();
            return timeline == null ? -1 : AudioTimingApi.INSTANCE.gst_segment_to_stream_time(timeline, Format.TIME, timestamp);
        } finally {
            event.dispose();
        }
    }

    private void cancelFade() {
        if (fade != null) {
            fade.cancel(false);
            fade = null;
        }
        if (pcmFade != null) {
            gain = pcmFade.stop();
            pcmPad.removeProbe(pcmFade);
            pcmPad.dispose();
            pcmPad = null;
            pcmFade = null;
        }
        if (fadeOutputPad != null) {
            fadeOutputPad.removeProbe(fadeOutputProbe);
            fadeOutputPad.dispose();
            fadeOutputPad = null;
            fadeOutputProbe = null;
        }
    }

    public void setMute(boolean mute) {
        submit(() -> pipeline.set("mute", mute));
    }

    // 合并拖动滑块时的连续更新，由媒体线程应用最新的参数
    public void setAudioEffects(AudioEffectSettings settings) {
        if (closed.get() || pendingEffects.getAndSet(settings.snapshot()) != null) return;
        submit(() -> {
            AudioEffectSettings updated = pendingEffects.getAndSet(null);
            if (audioFilter.apply(updated)) {
                appliedSpeed = Double.NaN;
                if (prepared && !atEnd) applySeek();
            }
        });
    }

    private void onStateChanged(State state) {
        if (state == State.PAUSED || state == State.PLAYING) {
            if (!prepared || !seekable) querySeekability();
            prepared = true;
            storeCompletedDownload();
            if (needsSeek()) applySeek();
            else finishOutputRestore();
        }
        playing = state == State.PLAYING && !atEnd;
        // 等待预滚和缓冲结束后从首批输出帧开始淡入
        if (playing && desiredPlaying && pendingFadeIn > 0) {
            long fadeMillis = pendingFadeIn;
            pendingFadeIn = 0;
            fadeTo(1, fadeMillis, null);
        }
        notifyListener(Listener::stateChanged);
    }

    private void onBuffering(int percent) {
        PlaybackPolicy.BufferAction action = PlaybackPolicy.onBuffering(network, live, buffering, percent,
                desiredPlaying, restoringOutputPosition);
        if (action == PlaybackPolicy.BufferAction.NONE) return;
        buffering = action == PlaybackPolicy.BufferAction.PAUSE;
        if (buffering) pipeline.pause();
        else if (action == PlaybackPolicy.BufferAction.RESUME) pipeline.play();
        notifyListener(Listener::stateChanged);
    }

    private void seekOnMediaThread(double seconds) {
        resetSpectrum();
        pendingSeek = Math.max(0, duration > 0 ? Math.min(seconds, duration) : seconds);
        if (prepared) applySeek();
    }

    private boolean needsSeek() {
        return pendingSeek != null || !atEnd && speed != appliedSpeed;
    }

    private void applySeek() {
        double target = pendingSeek == null ? position : pendingSeek;
        if (pendingSeek == null && System.nanoTime() >= seekSettlingUntil) {
            long now = pipeline.queryPosition(Format.TIME);
            if (now >= 0) target = now / NANOS_PER_SECOND;
        }
        long nanos = Math.round(target * NANOS_PER_SECOND);
        if (!pipeline.seek(speed, Format.TIME, SEEK_FLAGS, SeekType.SET, nanos, SeekType.NONE, -1)) {
            finishOutputRestore();
            return;
        }
        position = target;
        if (network && pendingSeek != null) {
            double progress = getPositionProgress();
            if (!bufferedRange.contains(progress)) setBufferedRange(progress, progress);
            nextBufferQuery = 0;
        }
        pendingSeek = null;
        appliedSpeed = speed;
        atEnd = false;
        seekSettlingUntil = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(100);
        resetSpectrum();
        publishClock();
        finishOutputRestore();
    }

    private void tick() {
        if (closed.get() || failed) return;
        try {
            double previousPosition = position, previousDuration = duration;
            BufferedRange previousBuffer = bufferedRange;
            if (prepared) {
                if (videoSink != null && (live || !seekable || duration <= 0) && System.nanoTime() >= nextSeekQuery) {
                    querySeekability();
                    nextSeekQuery = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
                }
                long length = pipeline.queryDuration(Format.TIME);
                long time = pipeline.queryPosition(Format.TIME);
                if (length > 0) duration = length / NANOS_PER_SECOND;
                if (time >= 0 && System.nanoTime() >= seekSettlingUntil) position = time / NANOS_PER_SECOND;
            }
            updateBufferedProgress();
            if (position != previousPosition || duration != previousDuration || bufferedRange != previousBuffer || magnitudes.get() != null)
                publishClock();
        } catch (RuntimeException failure) {
            fail(new GstMediaException(Kind.PLAYBACK, "GStreamer playback clock failed", failure));
        }
    }

    private void updateBufferedProgress() {
        if (!network) {
            setBufferedRange(0, duration > 0 ? 1 : 0);
            return;
        }
        long now = System.nanoTime();
        if (!bufferQueryAvailable || now < nextBufferQuery || (!prepared && downloadBuffer == null)) return;
        nextBufferQuery = now + BUFFER_QUERY_INTERVAL_NANOS;
        double current = getPositionProgress();
        if (!bufferedRange.contains(current)) setBufferedRange(current, current);
        try {
            BufferedRange range = queryBufferedRange(current);
            if (range == null) return;
            if (downloadBuffer != null && downloadBuffer == lastDownloadBuffer) {
                // 同一磁盘缓冲器中的已下载区间可继续使用，避免短暂的查询变化使进度倒退
                setBufferedRange(Math.min(range.getStart(), bufferedRange.getStart()), Math.max(range.getEnd(), bufferedRange.getEnd()));
            } else {
                setBufferedRange(range.getStart(), range.getEnd());
                lastDownloadBuffer = downloadBuffer;
            }
            if (downloadBuffer != null && range.getEnd() == 1) checkCompleteDownload();
        } catch (IOException failure) {
            cacheSubmitted = true;
            LogUtil.error("校验媒体缓存完整性失败", failure);
        } catch (RuntimeException | LinkageError failure) {
            bufferQueryAvailable = false;
            LogUtil.error("查询 GStreamer 缓冲进度失败", failure);
        }
    }

    // 下载缓冲器提供稳定的下载区间，其他流优先采用已经可用的时间格式
    private BufferedRange queryBufferedRange(double current) {
        if (downloadBuffer != null) return queryBufferedRange(downloadBuffer, Format.PERCENT, GST_PERCENT_MAX, current);
        BufferedRange range = prepared && duration > 0
                ? queryBufferedRange(pipeline, Format.TIME, duration * NANOS_PER_SECOND, current) : null;
        if (range != null) timeBufferingKnown = true;
        return timeBufferingKnown ? range : queryBufferedRange(pipeline, Format.PERCENT, GST_PERCENT_MAX, current);
    }

    private void setBufferedRange(double start, double end) {
        if (start != bufferedRange.getStart() || end != bufferedRange.getEnd())
            bufferedRange = new BufferedRange(start, end);
    }

    private double getPositionProgress() {
        return duration > 0 ? MathUtil.clamp(position / duration, 0, 1) : 0;
    }

    // 只返回包含当前位置的连续区间，合并相邻区间并保留缓存之间真实存在的空白
    private BufferedRange queryBufferedRange(Element source, Format format, double total, double current) {
        BufferingApi api = BufferingApi.INSTANCE;
        Query query = api.gst_query_new_buffering(format);
        try {
            if (!source.query(query)) return null;
            long position = Math.round(current * total);
            long[] start = {-1}, stop = {-1};
            int[] reportedFormat = {-1};
            api.gst_query_parse_buffering_range(query, reportedFormat, start, stop, null);
            if (reportedFormat[0] != format.intValue()) return null;

            int ranges = api.gst_query_get_n_buffering_ranges(query);
            long rangeStart = start[0], rangeEnd = stop[0];
            if (ranges > 0) {
                rangeStart = rangeEnd = -1;
                for (int i = 0; i < ranges; i++) {
                    if (api.gst_query_parse_nth_buffering_range(query, i, start, stop) == 0
                            || start[0] < 0 || stop[0] <= start[0]) continue;
                    if (start[0] > position && start[0] > rangeEnd) break;
                    if (start[0] > rangeEnd) rangeStart = start[0];
                    rangeEnd = Math.max(rangeEnd, stop[0]);
                }
            }
            if (rangeStart < 0 || rangeStart > position || rangeEnd < position || rangeEnd <= rangeStart) return null;
            return new BufferedRange(Math.min(rangeStart / total, current), MathUtil.clamp(rangeEnd / total, current, 1));
        } finally {
            query.dispose();
        }
    }

    private void publishClock() {
        if (!updateQueued.compareAndSet(false, true)) return;
        Listener target = listener;
        post(() -> {
            updateQueued.set(false);
            if (listener != target) return;
            target.timeChanged(position, duration, getBufferedSeconds());
            SpectrumFrame levels = magnitudes.getAndSet(null);
            if (levels != null && levels.generation == spectrumGeneration.get() && isPlaying() && (!buffering || live)) {
                lastSpectrum = levels;
                target.spectrum(levels);
            }
        });
    }

    private void fail(GstMediaException failure) {
        fail(failure, true);
    }

    private void fail(GstMediaException failure, boolean record) {
        if (failed || closed.get()) return;
        if (record) GstDiagnostics.recordFailure(diagnosticContext(), failure);
        failed = true;
        playing = desiredPlaying = false;
        notifyListener(target -> target.failed(failure));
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

    private void submitOutputEvent(Runnable action) {
        int attempt = outputAttempt;
        submit(() -> {
            if (attempt == outputAttempt && !waitingForAudioDevice) action.run();
        });
    }

    // 同一个 PlayBin 无缝切歌后，旧曲目的错误、状态和结束事件不得发给新监听器。
    private void notifyListener(Consumer<Listener> event) {
        Listener target = listener;
        post(() -> {
            if (listener == target) event.accept(target);
        });
    }

    private void post(Runnable action) {
        callbacks.execute(() -> {
            if (!closed.get()) action.run();
        });
    }

    // 退出进程前给已排队的管线释放留出时间。
    public static boolean awaitPendingClose() {
        try {
            MEDIA_THREAD.submit(() -> {
            }).get(2, TimeUnit.SECONDS);
            return true;
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException failure) {
            LogUtil.error("等待 GStreamer 播放管线释放失败", failure);
        }
        return false;
    }

    // 应用退出时先释放管线、注销设备提供者，再配对释放本应用初始化的原生运行库。
    public static void shutdownRuntime() {
        synchronized (GstMediaSession.class) {
            if (shuttingDown) return;
            shuttingDown = true;
        }
        boolean drained = awaitPendingClose();
        AudioDevices.shutdown();
        if (drained && ownsRuntime) {
            Gst.deinit();
            GstNativeRuntime.releaseDllDirectory();
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) return;
        playing = desiredPlaying = false;
        clock.cancel(false);
        MEDIA_THREAD.execute(() -> {
            try {
                cancelFade();
                if (deviceRetry != null) deviceRetry.cancel(false);
                downloadBuffer = null;
                bus.setFlushing(true);
                pipeline.stop();
                bus.dispose();
                pipeline.dispose();
                audioFilter.close();
                if (videoSink != null) videoSink.dispose();
            } catch (RuntimeException failure) {
                LogUtil.error("释放 GStreamer 播放管线失败", failure);
            } finally {
                if (cacheLease != null) cacheLease.close();
            }
        });
    }
}
