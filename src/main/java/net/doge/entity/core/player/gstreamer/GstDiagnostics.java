package net.doge.entity.core.player.gstreamer;

import com.sun.jna.Platform;
import net.doge.exception.media.GstMediaException;
import org.freedesktop.gstreamer.*;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 播放诊断仅保存文本快照，不持有原生管线或曲目链接。
 */
public final class GstDiagnostics {
    private static final int MAX_LOG_ENTRIES = 48;
    private static final int MAX_LOG_DETAIL_LENGTH = 2400;
    private static final String[] FACTORIES = {
            "playbin", "playbin3", "autoaudiosink", "audioconvert", "audioresample", "capsfilter", "volume",
            "output-selector", "funnel", "queue2", "downloadbuffer", "appsink", "scaletempo", "spectrum",
            "filesrc", "souphttpsrc", "curlhttpsrc", "hlsdemux", "hlsdemux2", "qtdemux", "tsdemux",
            "wavparse", "flacdec", "mpg123audiodec", "opusdec", "vorbisdec",
            "pitch", "equalizer-10bands", "equalizer-nbands", "audiopanorama", "stereo", "audiokaraoke",
            "audioecho", "rgvolume", "audiodynamic", "rglimiter", "audiocheblimit", "audiofirfilter"
    };
    private static final Deque<String> entries = new ArrayDeque<>();
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Pattern URL = Pattern.compile("(?i)(?:https?|rtsp)://[^\\s\"'<>]+");
    private static Set<String> missing = Collections.emptySet();

    public enum EffectState {ACTIVE, BYPASSED, UNAVAILABLE}

    public static final class Engine {
        public final String version;
        public final Map<String, String> available;
        public final Set<String> missing, unloadable;

        private Engine(String version, Map<String, String> available, Set<String> missing, Set<String> unloadable) {
            this.version = version;
            this.available = Collections.unmodifiableMap(available);
            this.missing = Collections.unmodifiableSet(missing);
            this.unloadable = Collections.unmodifiableSet(unloadable);
        }
    }

    public static final class Session {
        public final String pipeline;
        public final State state;
        public final boolean prepared, buffering, failed, requested, outputBypass;
        public final double position, speed;
        public final Map<String, EffectState> effects;

        Session(String pipeline, State state, boolean prepared, boolean buffering, boolean failed, boolean requested,
                boolean outputBypass, double position, double speed, Map<String, EffectState> effects) {
            this.pipeline = pipeline;
            this.state = state;
            this.prepared = prepared;
            this.buffering = buffering;
            this.failed = failed;
            this.requested = requested;
            this.outputBypass = outputBypass;
            this.position = position;
            this.speed = speed;
            this.effects = Collections.unmodifiableMap(effects);
        }
    }

    // 从原生注册表查找项目使用的元素，并验证提供这些元素的插件能否加载
    public static Engine inspectEngine() {
        GstMediaSession.initialize();
        List<String> names = new ArrayList<>(Arrays.asList(FACTORIES));
        if (Platform.isWindows()) names.addAll(Arrays.asList("wasapisink", "wasapi2sink", "mfaacdec", "mfh264dec"));
        else if (Platform.isMac()) names.add("osxaudiosink");
        else if (Platform.isLinux()) names.addAll(Arrays.asList("pulsesink", "pipewiresink", "alsasink"));
        Map<String, String> loaded = new HashMap<>(), available = new LinkedHashMap<>();
        Set<String> absent = new LinkedHashSet<>(), unloadable = new LinkedHashSet<>();
        for (String name : names) {
            ElementFactory factory;
            try {
                factory = ElementFactory.find(name);
            } catch (IllegalArgumentException notRegistered) {
                absent.add(name);
                continue;
            }
            String plugin = factory.getPluginName();
            if (plugin == null || plugin.isEmpty()) {
                available.put(name, "");
                continue;
            }
            String description = loaded.computeIfAbsent(plugin, GstDiagnostics::loadPlugin);
            if (description.isEmpty()) unloadable.add(name + " (" + plugin + ")");
            else available.put(name, description);
        }
        recordMissing(absent, unloadable);
        return new Engine(Gst.getVersionString(), available, absent, unloadable);
    }

    private static String loadPlugin(String name) {
        try {
            Plugin plugin = Plugin.loadByName(name);
            if (plugin == null || !plugin.isLoaded()) return "";
            String version = plugin.getVersion();
            return version == null || version.isEmpty() ? name : name + " " + version;
        } catch (RuntimeException | LinkageError failure) {
            return "";
        }
    }

    // 只在缺失清单改变时记一条，重复刷新不会挤掉播放错误
    private static synchronized void recordMissing(Set<String> absent, Set<String> unloadable) {
        Set<String> current = new LinkedHashSet<>(absent);
        current.addAll(unloadable);
        if (!current.isEmpty() && !current.equals(missing)) record("PLUGIN", String.join(", ", current));
        missing = current;
    }

    static String pipelineTree(Bin pipeline) {
        StringBuilder result = new StringBuilder();
        appendElement(result, pipeline, 0);
        return result.toString().trim();
    }

    private static void appendElement(StringBuilder result, Element element, int depth) {
        for (int i = 0; i < depth; i++) result.append("  ");
        ElementFactory factory = element.getFactory();
        result.append(element.getName());
        if (factory != null) result.append(" [").append(factory.getName()).append(']');
        result.append('\n');
        if (element instanceof Bin)
            for (Element child : ((Bin) element).getElements()) appendElement(result, child, depth + 1);
    }

    public static void recordFailure(String stage, Throwable failure) {
        String kind = failure instanceof GstMediaException ? ((GstMediaException) failure).getKind().name() : "PLAYBACK";
        StringBuilder details = new StringBuilder(stage);
        for (int depth = 0; failure != null && depth < 4; depth++, failure = failure.getCause()) {
            details.append('\n').append(failure.getClass().getSimpleName());
            if (failure.getMessage() != null) details.append(": ").append(failure.getMessage());
            StackTraceElement[] stack = failure.getStackTrace();
            if (stack.length > 0) details.append("\n  ").append(stack[0]);
        }
        record(kind, details.toString());
    }

    static synchronized void record(String kind, String details) {
        String safe = redactUrls(details);
        if (safe.length() > MAX_LOG_DETAIL_LENGTH) safe = safe.substring(0, MAX_LOG_DETAIL_LENGTH) + "…";
        if (entries.size() >= MAX_LOG_ENTRIES) entries.removeLast();
        entries.addFirst(STAMP.format(LocalDateTime.now()) + " [" + kind + "] " + safe);
    }

    public static synchronized String recentLog() {
        return String.join("\n\n", entries);
    }

    private static String redactUrls(String text) {
        Matcher matcher = URL.matcher(text);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String server = "[media URL]";
            try {
                URI uri = URI.create(matcher.group());
                if (uri.getHost() != null) server = uri.getScheme() + "://" + uri.getHost() + "/…";
            } catch (IllegalArgumentException ignored) {
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement(server));
        }
        return matcher.appendTail(result).toString();
    }
}
