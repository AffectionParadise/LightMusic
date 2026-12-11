package net.doge.entity.core.player.gstreamer;

import com.sun.jna.IntegerType;
import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import org.freedesktop.gstreamer.*;
import org.freedesktop.gstreamer.elements.PlayBin;
import org.freedesktop.gstreamer.event.EventType;
import org.freedesktop.gstreamer.event.TagEvent;
import org.freedesktop.gstreamer.lowlevel.GType;
import org.freedesktop.gstreamer.lowlevel.GValueAPI.GValue;
import org.freedesktop.gstreamer.lowlevel.GstNative;
import org.freedesktop.gstreamer.lowlevel.annotations.CallerOwnsReturn;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.freedesktop.gstreamer.lowlevel.GValueAPI.GVALUE_API;
import static org.freedesktop.gstreamer.lowlevel.GstBufferAPI.GSTBUFFER_API;
import static org.freedesktop.gstreamer.lowlevel.GstStructureAPI.GSTSTRUCTURE_API;

/**
 * 当前音轨和端点的已协商参数。空字符串或非正数表示未读到数据。
 */
public final class GstAudioDetails {
    private static final Pattern PCM_DEPTH = Pattern.compile("[SUF](\\d+)(?:_\\d+)?(?:LE|BE)?");

    public static final class Format {
        private static final Format UNKNOWN = new Format("", "", 0, 0, 0);
        public final String mediaType, pcm;
        public final int rate, depth, channels;

        private Format(String mediaType, String pcm, int rate, int depth, int channels) {
            this.mediaType = mediaType;
            this.pcm = pcm;
            this.rate = rate;
            this.depth = depth;
            this.channels = channels;
        }

        private boolean isPcm() {
            return "audio/x-raw".equals(mediaType);
        }
    }

    public enum OutputMode {UNKNOWN, WASAPI_SHARED, WASAPI_EXCLUSIVE}

    public final String container, codec, engine, sink, device;
    public final Format source, decoded, submitted, endpoint;
    public final long bitrate;
    public final boolean network;
    public final double duration;
    public final OutputMode mode;

    private GstAudioDetails(String container, String codec, Format source, Format decoded, long bitrate,
                            boolean network, double duration, String sink, String device,
                            Format submitted, Format endpoint, OutputMode mode) {
        this.container = container;
        this.codec = codec;
        this.source = source;
        this.decoded = decoded;
        this.bitrate = bitrate;
        this.network = network;
        this.duration = duration;
        this.sink = sink;
        this.device = device;
        this.submitted = submitted;
        this.endpoint = endpoint;
        this.mode = mode;
        engine = Gst.getVersionString();
    }

    public interface StreamApi extends Library {
        StreamApi INSTANCE = GstNative.load(StreamApi.class);

        Pointer gst_pad_get_stream_id(Pad pad);

        @CallerOwnsReturn
        TagEvent gst_pad_get_sticky_event(Pad pad, EventType type, int index);

        GType gst_value_array_get_type();

        int gst_value_array_get_size(GValue array);

        GValue gst_value_array_get_value(GValue array, int index);

        Size gst_buffer_extract(Pointer buffer, Size offset, byte[] data, Size size);
    }

    public static final class Size extends IntegerType {
        public Size() {
            this(0);
        }

        private Size(int value) {
            super(Native.SIZE_T_SIZE, value, true);
        }
    }

    // 各阶段独立读取，个别插件不支持查询时仍返回其他已确认的参数
    static GstAudioDetails read(Pipeline pipeline, Bin audioFilter, boolean network, double duration, String defaultDevice,
                                Consumer<Throwable> report) {
        Pad filterInput = audioFilter.getStaticPad("sink");
        Pad track = filterInput;
        PlayBin player = pipeline instanceof PlayBin ? (PlayBin) pipeline : null;
        int index = -1;
        try {
            if (player != null) index = player.getCurrentAudio();
            Pad selected = index < 0 ? null : player.getAudioPad(index);
            if (selected != null) track = selected;
        } catch (RuntimeException | LinkageError failure) {
            report.accept(failure);
        }
        Format decoded = Format.UNKNOWN;
        try {
            decoded = currentFormat(track);
            if (!decoded.isPcm() && track != filterInput) decoded = currentFormat(filterInput);
        } catch (RuntimeException | LinkageError failure) {
            report.accept(failure);
        }
        String container = "", codec = "";
        long bitrate = 0;
        try {
            TagList tags = index < 0 ? null : player.getAudioTags(index);
            TagEvent trackTags = tags == null && track != null
                    ? StreamApi.INSTANCE.gst_pad_get_sticky_event(track, EventType.TAG, 0) : null;
            try {
                TagList metadata = trackTags == null ? tags : trackTags.getTagList();
                if (metadata != null) {
                    container = tag(metadata, "container-format");
                    codec = tag(metadata, "audio-codec");
                    Number rate = metadata.getValueCount("bitrate") > 0 ? metadata.getNumber("bitrate", 0) : null;
                    if (rate != null) bitrate = rate.longValue();
                }
            } finally {
                if (tags != null) tags.dispose();
                if (trackTags != null) trackTags.dispose();
            }
        } catch (RuntimeException | LinkageError failure) {
            report.accept(failure);
        }

        List<Element> elements = Collections.emptyList();
        Format source = Format.UNKNOWN;
        try {
            elements = pipeline.getElementsRecursive();
            source = sourceFormat(elements, track == null ? "" : streamId(track));
        } catch (RuntimeException | LinkageError failure) {
            report.accept(failure);
        }
        if ("ID3 tag".equalsIgnoreCase(container)) container = "";
        try {
            if (container.isEmpty()) container = detectedContainer(elements);
        } catch (RuntimeException | LinkageError failure) {
            report.accept(failure);
        }
        if (codec.isEmpty()) codec = source.isPcm() ? "PCM" : source.mediaType;

        String backend = "", device = "";
        Format submitted = Format.UNKNOWN;
        OutputMode mode = OutputMode.UNKNOWN;
        for (Element element : elements) {
            ElementFactory factory;
            Format format;
            try {
                factory = element.getFactory();
                if (factory == null || element instanceof Bin || !factory.getKlass().contains("Sink/Audio")) continue;
                format = currentFormat(element.getStaticPad("sink"));
            } catch (RuntimeException | LinkageError failure) {
                report.accept(failure);
                continue;
            }
            if (!format.isPcm()) continue;
            if (!backend.isEmpty()) {
                // 同时存在多个已协商的输出时，不能确定哪个连接到当前设备
                backend = device = "";
                submitted = Format.UNKNOWN;
                mode = OutputMode.UNKNOWN;
                break;
            }
            backend = factory.getName();
            submitted = format;
            try {
                if (!"wasapisink".equals(backend) && !"wasapi2sink".equals(backend)) continue;
                Object exclusive = element.listPropertyNames().contains("exclusive") ? element.get("exclusive") : null;
                if (exclusive instanceof Boolean)
                    mode = (Boolean) exclusive ? OutputMode.WASAPI_EXCLUSIVE : OutputMode.WASAPI_SHARED;
                String idFromSink = (String) element.get("device");
                if (idFromSink == null || idFromSink.isEmpty()) idFromSink = defaultDevice;
                for (AudioDevices.Device candidate : AudioDevices.getDevices()) {
                    if (candidate.id.equals(idFromSink)) {
                        device = candidate.name;
                        break;
                    }
                }
            } catch (RuntimeException | LinkageError failure) {
                report.accept(failure);
            }
        }
        // 独占 WASAPI 流直接以协商的 PCM 格式向端点交付，共享链路中系统仍可转换格式
        Format endpoint = mode == OutputMode.WASAPI_EXCLUSIVE && "wasapisink".equals(backend) ? submitted : Format.UNKNOWN;
        return new GstAudioDetails(container, codec, source, decoded.isPcm() ? decoded : Format.UNKNOWN, bitrate, network, duration,
                backend, device, submitted, endpoint, mode);
    }

    // 以选中音轨的 stream-id 匹配解码器输入或输出原始 PCM 的解封装器
    private static Format sourceFormat(List<Element> elements, String id) {
        if (id.isEmpty()) return Format.UNKNOWN;
        Format demuxed = Format.UNKNOWN;
        for (Element element : elements) {
            ElementFactory factory = element.getFactory();
            if (factory == null) continue;
            String type = factory.getKlass();
            if (type.contains("Decoder") && type.contains("Audio")) {
                for (Pad pad : element.getSrcPads()) {
                    if (!id.equals(streamId(pad))) continue;
                    List<Pad> inputs = element.getSinkPads();
                    if (inputs.size() == 1) return currentFormat(inputs.get(0));
                }
            } else if (type.contains("Demuxer") || type.contains("Parser") && type.contains("Audio")) {
                for (Pad pad : element.getSrcPads()) {
                    if (!id.equals(streamId(pad))) continue;
                    Format format = currentFormat(pad);
                    if (format.isPcm() || (demuxed == Format.UNKNOWN && format.mediaType.startsWith("audio/")))
                        demuxed = format;
                }
            }
        }
        return demuxed;
    }

    private static String detectedContainer(List<Element> elements) {
        String container = "";
        for (Element element : elements) {
            ElementFactory factory = element.getFactory();
            if (factory == null || !"typefind".equals(factory.getName())) continue;
            Caps caps = (Caps) element.get("caps");
            if (caps == null) continue;
            String mime;
            try {
                if (!caps.isFixed() || caps.size() != 1) continue;
                mime = caps.getStructure(0).getName();
            } finally {
                caps.dispose();
            }
            switch (mime) {
                case "audio/x-wav":
                    mime = "WAV";
                    break;
                case "audio/x-aiff":
                    mime = "AIFF";
                    break;
                case "audio/x-flac":
                    mime = "FLAC";
                    break;
                case "application/ogg":
                case "audio/ogg":
                case "video/ogg":
                    mime = "Ogg";
                    break;
                case "audio/x-matroska":
                case "video/x-matroska":
                    mime = "Matroska";
                    break;
                case "audio/webm":
                case "video/webm":
                    mime = "WebM";
                    break;
                case "video/quicktime":
                    mime = "QuickTime / ISO BMFF";
                    break;
                case "video/mpegts":
                    mime = "MPEG-TS";
                    break;
                default:
                    continue;
            }
            if (!container.isEmpty() && !container.equals(mime)) return "";
            container = mime;
        }
        return container;
    }

    private static Format currentFormat(Pad pad) {
        if (pad == null) return Format.UNKNOWN;
        Caps caps = pad.getCurrentCaps();
        if (caps == null) return Format.UNKNOWN;
        try {
            if (!caps.isFixed() || caps.size() != 1) return Format.UNKNOWN;
            Structure structure = caps.getStructure(0);
            String type = structure.getName();
            String pcm = "audio/x-raw".equals(type) && structure.hasField("format") ? structure.getString("format") : null;
            if (pcm == null) pcm = "";
            int depth = field(structure, "depth");
            Matcher bits = PCM_DEPTH.matcher(pcm);
            if (depth <= 0 && bits.matches()) depth = Integer.parseInt(bits.group(1));
            if (depth <= 0 && "audio/x-flac".equals(type)) depth = flacDepth(structure);
            return new Format(type, pcm, field(structure, "rate"), depth, field(structure, "channels"));
        } finally {
            caps.dispose();
        }
    }

    // 从 FLAC STREAMINFO 读取原始位深，兼容 GStreamer 使用的 FLAC-in-Ogg 头
    private static int flacDepth(Structure caps) {
        GValue headers = GSTSTRUCTURE_API.gst_structure_get_value(caps, "streamheader");
        StreamApi api = StreamApi.INSTANCE;
        if (headers == null || !headers.checkHolds(api.gst_value_array_get_type()) || api.gst_value_array_get_size(headers) == 0)
            return 0;
        GValue first = api.gst_value_array_get_value(headers, 0);
        if (first == null || !first.checkHolds(GSTBUFFER_API.gst_buffer_get_type())) return 0;
        Pointer buffer = GVALUE_API.g_value_get_boxed(first);
        if (buffer == null) return 0;
        byte[] bytes = new byte[51];
        int count = api.gst_buffer_extract(buffer, new Size(), bytes, new Size(bytes.length)).intValue();
        int start = bytes[0] == 0x7F && bytes[1] == 'F' && bytes[2] == 'L' && bytes[3] == 'A' && bytes[4] == 'C'
                && bytes[5] == 1 ? 9 : 0;
        if (count < start + 42 || bytes[start] != 'f' || bytes[start + 1] != 'L' || bytes[start + 2] != 'a'
                || bytes[start + 3] != 'C' || (bytes[start + 4] & 0x7F) != 0 || bytes[start + 5] != 0
                || bytes[start + 6] != 0 || bytes[start + 7] != 34) return 0;
        return (((bytes[start + 20] & 1) << 4) | ((bytes[start + 21] & 0xFF) >>> 4)) + 1;
    }

    private static int field(Structure caps, String name) {
        Object value = caps.hasField(name) ? caps.getValue(name) : null;
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private static String tag(TagList tags, String name) {
        String value = tags.getValueCount(name) > 0 ? tags.getString(name, 0) : null;
        return value == null ? "" : value;
    }

    private static String streamId(Pad pad) {
        Pointer id = StreamApi.INSTANCE.gst_pad_get_stream_id(pad);
        if (id == null) return "";
        try {
            return id.getString(0, "UTF-8");
        } finally {
            AudioDevices.Glib.INSTANCE.g_free(id);
        }
    }
}
