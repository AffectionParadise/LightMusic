package net.doge.playback.engine.gstreamer;

import com.sun.jna.Library;
import net.doge.playback.audio.AudioEffectSettings;
import net.doge.playback.audio.EqualizerResponse;
import net.doge.playback.audio.SpectrumConstants;
import net.doge.playback.engine.AudioOutputSettings;
import org.freedesktop.gstreamer.*;
import org.freedesktop.gstreamer.event.EOSEvent;
import org.freedesktop.gstreamer.event.Event;
import org.freedesktop.gstreamer.event.EventType;
import org.freedesktop.gstreamer.lowlevel.GObjectAPI;
import org.freedesktop.gstreamer.lowlevel.GType;
import org.freedesktop.gstreamer.lowlevel.GValueAPI;
import org.freedesktop.gstreamer.lowlevel.GValueAPI.GValue;
import org.freedesktop.gstreamer.lowlevel.GValueAPI.GValueArray;
import org.freedesktop.gstreamer.lowlevel.GstNative;
import org.freedesktop.gstreamer.lowlevel.annotations.CallerOwnsReturn;

import java.util.*;

import static net.doge.playback.audio.AudioEffectSettings.Parameter.*;
import static net.doge.playback.engine.gstreamer.GstDiagnostics.EffectState.*;

/**
 * 单一音频处理 Bin，处理单元始终保留，切换时更新参数或选择直通路径。
 */
final class AudioFilter implements AutoCloseable {
    private static final String PCM = "audio/x-raw,format=F32LE,channels=2";
    private static final long SECOND = 1_000_000_000L;

    private enum Feature {
        PITCH("pitch"), PARAMETRIC("equalizer-nbands"), STEREO("stereo"), KARAOKE("audiokaraoke"),
        SPACE("audioecho"), REPLAY_GAIN("rgvolume"), COMPRESSOR("audiodynamic"), LIMITER("rglimiter"),
        FILTER("audiocheblimit"), FIR("audiofirfilter");

        final String factory;

        Feature(String factory) {
            this.factory = factory;
        }
    }

    public interface FilterApi extends Library {
        FilterApi INSTANCE = GstNative.load(FilterApi.class);

        @CallerOwnsReturn
        GstObject gst_child_proxy_get_child_by_index(Element parent, int index);

        @CallerOwnsReturn
        Event gst_pad_get_sticky_event(Pad pad, EventType type, int index);

        FlowReturn gst_pad_store_sticky_event(Pad pad, Event event);

        int gst_event_get_seqnum(Event event);

        void gst_event_set_seqnum(Event event, int seqnum);
    }

    public interface TransformApi extends Library {
        TransformApi INSTANCE = GstNative.load("gstbase", TransformApi.class);

        void gst_base_transform_set_passthrough(Element filter, boolean passthrough);

        boolean gst_base_transform_is_passthrough(Element filter);
    }

    final Bin bin;
    private final Map<String, Element> elements = new HashMap<>();
    private final Map<String, Map<String, Object>> properties = new HashMap<>();
    private final Route tempo;
    private final Route effects;
    private final Route pitch;
    private final Route replayGain;
    private final Route stereo;
    private final Route mono;
    private final GstObject[] bands;
    private AudioEffectSettings previous;
    private final boolean bypassEffects;
    private boolean tape;
    private double speed = 1;

    final boolean hasSpectrum;

    AudioFilter(boolean spectrum, AudioOutputSettings output) {
        hasSpectrum = spectrum && isAvailable("spectrum");
        bypassEffects = output.bypass;
        EnumSet<Feature> supported = EnumSet.noneOf(Feature.class);
        if (!bypassEffects) for (Feature feature : Feature.values()) {
            if (isAvailable(feature.factory)) supported.add(feature);
        }
        StringBuilder graph = new StringBuilder("audioconvert");
        // 原速和无音效时让解码格式继续与输出端协商
        route(graph, "tempo", "audioconvert ! audio/x-raw,format=F64LE ! scaletempo", "active");
        if (!bypassEffects) {
            StringBuilder processing = new StringBuilder("audioconvert ! ").append(PCM);
            effectsGraph(processing, supported);
            route(graph, "effects", processing.toString(), "active");
        }
        if (hasSpectrum) graph.append(" ! spectrum bands=").append(SpectrumConstants.NUM_BANDS)
                .append(" threshold=").append(SpectrumConstants.THRESHOLD)
                .append(" interval=").append(Math.round(SpectrumConstants.UPDATE_INTERVAL * SECOND));
        bin = Gst.parseBinFromDescription(graph.toString(), true);
        tempo = new Route("tempo", true);
        effects = new Route("effects", !bypassEffects);
        pitch = new Route("tone", supported.contains(Feature.PITCH));
        stereo = new Route("width", supported.contains(Feature.STEREO));
        mono = new Route("mono", !bypassEffects);
        replayGain = new Route("replay", supported.contains(Feature.REPLAY_GAIN));
        bands = new GstObject[supported.contains(Feature.PARAMETRIC) ? AudioEffectSettings.PARAMETRIC_BANDS : 0];
        for (int i = 0; i < bands.length; i++) {
            bands[i] = FilterApi.INSTANCE.gst_child_proxy_get_child_by_index(element("parametric"), i);
            bands[i].set("type", 0);
        }
        if (bypassEffects) tempo.select(false);
        else apply(new AudioEffectSettings());
    }

    private static void effectsGraph(StringBuilder graph, EnumSet<Feature> supported) {
        if (supported.contains(Feature.PITCH)) route(graph, "tone", "pitch name=pitch");
        if (supported.contains(Feature.REPLAY_GAIN)) route(graph, "replay", "rgvolume name=replayGain");
        graph.append(" ! volume name=headroom");
        if (supported.contains(Feature.STEREO)) route(graph, "width", "audioconvert ! audio/x-raw,format=S16LE"
                + " ! stereo name=stereo ! audioconvert ! " + PCM);
        graph.append(" ! equalizer-10bands name=graphic");
        if (supported.contains(Feature.PARAMETRIC))
            graph.append(" ! equalizer-nbands name=parametric num-bands=").append(AudioEffectSettings.PARAMETRIC_BANDS);
        stage(graph, supported, Feature.KARAOKE, "name=karaoke");
        graph.append(" ! audiopanorama name=panorama method=simple");
        route(graph, "mono", "audioconvert ! audio/x-raw,channels=1 ! audioconvert ! " + PCM);
        stage(graph, supported, Feature.SPACE, "name=echo delay=300000000 max-delay=1000000000");
        stage(graph, supported, Feature.SPACE, "name=earlyReflection delay=17000000 max-delay=40000000");
        stage(graph, supported, Feature.SPACE, "name=reverb delay=45000000 max-delay=100000000");
        stage(graph, supported, Feature.FILTER, "name=highPass mode=high-pass cutoff=80");
        stage(graph, supported, Feature.FILTER, "name=lowPass mode=low-pass cutoff=12000");
        stage(graph, supported, Feature.FIR, "name=fir low-latency=true");
        stage(graph, supported, Feature.COMPRESSOR, "name=compressor mode=compressor characteristics=soft-knee");
        stage(graph, supported, Feature.LIMITER, "name=limiter enabled=false");
    }

    void setSpeed(double speed) {
        this.speed = speed;
        tempo.select(speed != 1 && !tape);
    }

    boolean isOutputBypassed() {
        return bypassEffects;
    }

    // 读取媒体线程已切换的分支和 GStreamer 元素状态
    Map<String, GstDiagnostics.EffectState> processingState(double appliedSpeed) {
        Map<String, GstDiagnostics.EffectState> result = new LinkedHashMap<>();
        boolean speedChanged = Double.isFinite(appliedSpeed) && appliedSpeed != 1;
        result.put("diagnostics.tempo", state(true, tempo.selected == 1 && speedChanged));
        result.put("effects.tape", state(true, tape && speedChanged));
        boolean processing = effects.selected == 1;
        result.put("diagnostics.effectsRoute", state(true, processing));
        result.put("effects.pitch", routeState(pitch, processing));
        result.put("effects.replayGain", routeState(replayGain, processing));
        result.put("effects.stereo", routeState(stereo, processing));
        result.put("effects.mono", routeState(mono, processing));
        result.put("diagnostics.equalizer10", transformState("graphic", processing));
        result.put("diagnostics.equalizerParametric", transformState("parametric", processing));
        result.put("effects.balance", transformState("panorama", processing));
        result.put("effects.karaoke", transformState("karaoke", processing));
        result.put("effects.echoGroup", transformState("echo", processing));
        GstDiagnostics.EffectState room = transformState("reverb", processing);
        result.put("effects.reverbGroup", room == ACTIVE ? room : transformState("earlyReflection", processing));
        result.put("effects.highPass", transformState("highPass", processing));
        result.put("effects.lowPass", transformState("lowPass", processing));
        result.put("effects.fir", transformState("fir", processing));
        result.put("effects.compressor", transformState("compressor", processing));
        Element limiter = element("limiter");
        result.put("effects.limiter", state(limiter != null, processing && limiter != null && Boolean.TRUE.equals(limiter.get("enabled"))));
        return result;
    }

    private GstDiagnostics.EffectState routeState(Route route, boolean processing) {
        return state(route.out != null, processing && route.selected == 1);
    }

    private GstDiagnostics.EffectState transformState(String name, boolean processing) {
        Element filter = element(name);
        return state(filter != null, processing && filter != null && !TransformApi.INSTANCE.gst_base_transform_is_passthrough(filter));
    }

    private GstDiagnostics.EffectState state(boolean present, boolean active) {
        if (active) return ACTIVE;
        return present || bypassEffects ? BYPASSED : UNAVAILABLE;
    }

    static boolean isAvailable(String name) {
        try {
            ElementFactory.find(name).dispose();
            return true;
        } catch (IllegalArgumentException missingFactory) {
            return false;
        }
    }

    private static void stage(StringBuilder graph, EnumSet<Feature> features, Feature feature, String properties) {
        if (features.contains(feature)) graph.append(" ! ").append(feature.factory).append(' ').append(properties);
    }

    // 干声与处理路径在上游切换，汇合点统一传递 Seek 的刷新事件
    private static void route(StringBuilder graph, String name, String processing) {
        route(graph, name, processing, "all");
    }

    private static void route(StringBuilder graph, String name, String processing, String negotiationMode) {
        String out = name + "Out", in = name + "In";
        graph.append(" ! output-selector name=").append(out).append(" pad-negotiation-mode=").append(negotiationMode).append(' ')
                .append(out).append(".src_0 ! ").append(in).append(".sink_0 ")
                .append(out).append(".src_1 ! ").append(processing)
                .append(" ! funnel name=").append(in);
    }

    // 返回是否切换了处理路径，调用方在当前位置刷新媒体分段
    boolean apply(AudioEffectSettings settings) {
        if (bypassEffects) return false;
        boolean on = settings.enabled(ENABLED);
        tape = on && settings.enabled(TAPE);
        boolean tempoChanged = tempo.select(speed != 1 && !tape);
        int semitones = on && !tape ? settings.get(PITCH) : 0;
        set("pitch", "pitch", (float) Math.pow(2, semitones / 12.0));
        pitch.select(semitones != 0);
        set("replayGain", "album-mode", settings.enabled(ALBUM_GAIN));
        set("replayGain", "pre-amp", -3d);
        boolean replay = on && element("replayGain") != null && settings.enabled(REPLAY_GAIN);
        replayGain.select(replay);

        AudioEffectSettings.Equalizer eq = settings.getEqualizer();
        boolean useEq = on && settings.enabled(EQUALIZER);
        configureEqualizer(eq, useEq);
        set("panorama", "panorama", on ? settings.get(BALANCE) / 100f : 0f);
        boolean monoEnabled = on && settings.enabled(MONO);
        mono.select(monoEnabled);
        int width = on && element("stereo") != null ? settings.get(STEREO) : 0;
        float sideGain = 1f + width / 100f;
        set("stereo", "stereo", sideGain / 10);
        stereo.select(width > 0);
        boolean balance = on && settings.get(BALANCE) != 0;
        bypass("panorama", !balance);

        int karaoke = on ? settings.get(KARAOKE) : 0;
        set("karaoke", "level", karaoke / 100f);
        set("karaoke", "mono-level", karaoke / 100f);
        bypass("karaoke", karaoke == 0);
        double echo = space("echo", on, settings.get(ECHO), settings.get(ECHO_DELAY), settings.get(ECHO_FEEDBACK));
        int room = settings.get(REVERB_ROOM), decay = settings.get(REVERB_FEEDBACK);
        double early = space("earlyReflection", on, settings.get(REVERB) / 2, 7 + room / 4, decay / 2);
        double reverb = space("reverb", on, settings.get(REVERB), room, decay);

        set("highPass", "cutoff", (float) settings.get(HIGH_PASS_HZ));
        set("lowPass", "cutoff", (float) settings.get(LOW_PASS_HZ));
        boolean highPass = on && element("highPass") != null && settings.enabled(HIGH_PASS);
        boolean lowPass = on && element("lowPass") != null && settings.enabled(LOW_PASS);
        bypass("highPass", !highPass);
        bypass("lowPass", !lowPass);
        boolean useFir = on && element("fir") != null && settings.enabled(FIR);
        double[] fir = settings.getFir();
        updateFir(fir, settings.getFirLatency());
        bypass("fir", !useFir);
        set("compressor", "threshold", (float) Math.pow(10, settings.get(THRESHOLD) / 20.0));
        set("compressor", "ratio", 100f / settings.get(RATIO));
        boolean compressor = on && element("compressor") != null && settings.enabled(COMPRESSOR);
        boolean limiter = on && element("limiter") != null && settings.enabled(LIMITER);
        bypass("compressor", !compressor);
        set("limiter", "enabled", limiter);

        // 叠加正增益、回声、混响及 FIR 时，预先预留峰值余量
        double boost = useEq ? new EqualizerResponse(eq, eq.parametric && bands.length > 0).peakBoost() : 0;
        if (boost > 0.01) boost += 1.5;
        double firGain = useFir ? Math.max(1, Arrays.stream(fir).map(Math::abs).sum()) : 1;
        set("headroom", "volume", Math.pow(10, -boost / 20.0)
                / (sideGain * (1 + echo) * (1 + early) * (1 + reverb) * firGain));
        previous = settings;
        boolean effectsChanged = effects.select(semitones != 0 && element("pitch") != null
                || replay || useEq || balance || monoEnabled || width > 0 || karaoke != 0 && element("karaoke") != null
                || echo > 0 || early > 0 || reverb > 0 || highPass || lowPass || useFir || compressor || limiter);
        return tempoChanged || effectsChanged;
    }

    private void configureEqualizer(AudioEffectSettings.Equalizer eq, boolean enabled) {
        boolean parametric = enabled && eq.parametric && bands.length > 0;
        for (int i = 0; i < eq.gains.length; i++)
            set("graphic", "band" + i, enabled && !parametric ? eq.gains[i] : 0.0);
        AudioEffectSettings.Equalizer last = previous == null ? null : previous.getEqualizer();
        boolean wasParametric = last != null && last.parametric && previous.enabled(ENABLED) && previous.enabled(EQUALIZER);
        for (int i = 0; i < bands.length; i++) {
            if (last == null || last.frequencies[i] != eq.frequencies[i]) bands[i].set("freq", eq.frequencies[i]);
            if (last == null || last.bandwidths[i] != eq.bandwidths[i]) bands[i].set("bandwidth", eq.bandwidths[i]);
            if (last == null || wasParametric != parametric || parametric && last.parametricGains[i] != eq.parametricGains[i])
                bands[i].set("gain", parametric ? eq.parametricGains[i] : 0.0);
        }
        bypass("graphic", !enabled || parametric);
        bypass("parametric", !parametric);
    }

    private double space(String name, boolean on, int amount, int delay, int feedback) {
        if (element(name) == null) return 0;
        float strength = on ? amount / 100f : 0;
        set(name, "delay", delay * 1_000_000L);
        set(name, "intensity", strength);
        set(name, "feedback", feedback / 100f);
        bypass(name, strength == 0);
        return strength / (1 - feedback / 100.0);
    }

    private void updateFir(double[] kernel, int latency) {
        Element filter = element("fir");
        if (filter == null || previous != null && latency == previous.getFirLatency() && Arrays.equals(kernel, previous.getFir()))
            return;
        GValueAPI api = GValueAPI.GVALUE_API;
        GValueArray coefficients = new GValueArray(api.g_value_array_new(kernel.length));
        GValue value = new GValue(GType.DOUBLE);
        try {
            for (double tap : kernel) {
                api.g_value_set_double(value, tap);
                api.g_value_array_append(coefficients, value);
            }
            filter.set("latency", (long) latency);
            GObjectAPI.GOBJECT_API.g_object_set(filter, "kernel", coefficients.getPointer(), null);
        } finally {
            api.g_value_unset(value);
            api.g_value_array_free(coefficients);
        }
    }

    private void bypass(String name, boolean bypass) {
        Element element = element(name);
        if (element != null) TransformApi.INSTANCE.gst_base_transform_set_passthrough(element, bypass);
    }

    private void set(String name, String property, Object value) {
        Element element = element(name);
        if (element == null) return;
        Map<String, Object> last = properties.computeIfAbsent(name, key -> new HashMap<>());
        if (value.equals(last.get(property))) return;
        element.set(property, value);
        last.put(property, value);
    }

    private Element element(String name) {
        if (!elements.containsKey(name)) elements.put(name, bin.getElementByName(name));
        return elements.get(name);
    }

    @Override
    public void close() {
        for (Route route : new Route[]{tempo, effects, pitch, replayGain, stereo, mono}) route.close();
        for (GstObject band : bands) band.dispose();
        elements.values().stream().filter(Objects::nonNull).forEach(Element::dispose);
        bin.dispose();
    }

    private final class Route {
        private final Element out;
        private final Pad sink;
        private final Pad[] outputs;
        private final Pad mergeOutput;
        private final Iterable<Pad> mergeInputs;
        private final Pad.PROBE endOfStream;
        private int selected = -1;

        Route(String name, boolean present) {
            out = present ? element(name + "Out") : null;
            sink = out == null ? null : out.getStaticPad("sink");
            outputs = out == null ? new Pad[0] : new Pad[]{out.getStaticPad("src_0"), out.getStaticPad("src_1")};
            Element merge = out != null && ("tempo".equals(name) || "effects".equals(name)) ? element(name + "In") : null;
            mergeInputs = merge == null ? Collections.emptyList() : merge.getSinkPads();
            mergeOutput = merge == null ? null : merge.getStaticPad("src");
            endOfStream = merge == null ? null : (pad, info) -> {
                // ACTIVE 模式只有当前分支会结束，从汇合点直接下发 EOS
                Event event = info.getEvent();
                if (!(event instanceof EOSEvent)) return PadProbeReturn.OK;
                Event end = new EOSEvent();
                FilterApi.INSTANCE.gst_event_set_seqnum(end, FilterApi.INSTANCE.gst_event_get_seqnum(event));
                mergeOutput.pushEvent(end);
                return PadProbeReturn.DROP;
            };
            for (Pad input : mergeInputs) input.addProbe(PadProbeType.EVENT_DOWNSTREAM, endOfStream);
        }

        boolean select(boolean useEffect) {
            int index = useEffect ? 1 : 0;
            if (out == null || selected == index) return false;
            // 补齐闲置路径的流信息和 ReplayGain 元数据，再切换或下发分段
            copySticky(EventType.STREAM_START, outputs[index]);
            copySticky(EventType.CAPS, outputs[index]);
            copySticky(EventType.TAG, outputs[index]);
            out.set("active-pad", outputs[index]);
            selected = index;
            return true;
        }

        private void copySticky(EventType type, Pad output) {
            for (int index = 0; ; index++) {
                Event event = FilterApi.INSTANCE.gst_pad_get_sticky_event(sink, type, index);
                if (event == null) return;
                try {
                    FilterApi.INSTANCE.gst_pad_store_sticky_event(output, event);
                } finally {
                    event.dispose();
                }
            }
        }

        void close() {
            for (Pad pad : outputs) pad.dispose();
            for (Pad input : mergeInputs) {
                input.removeProbe(endOfStream);
                input.dispose();
            }
            if (mergeOutput != null) mergeOutput.dispose();
            if (sink != null) sink.dispose();
        }
    }
}
