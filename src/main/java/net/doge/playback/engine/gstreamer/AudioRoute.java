package net.doge.playback.engine.gstreamer;

import com.sun.jna.NativeLong;
import com.sun.jna.Pointer;
import net.doge.playback.engine.gstreamer.AudioFilter.FilterApi;
import org.freedesktop.gstreamer.*;
import org.freedesktop.gstreamer.event.Event;
import org.freedesktop.gstreamer.event.EventType;
import org.freedesktop.gstreamer.lowlevel.GstEventAPI;
import org.freedesktop.gstreamer.lowlevel.GstPadAPI;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;

// 管理一条可旁路音效支路的切换、粘性事件和探针生命周期。
final class AudioRoute {
    final Element out;
    private final Pad sink;
    private final Pad[] outputs;
    private final Pad mergeOutput;
    private final Iterable<Pad> mergeInputs;
    private final GstPadAPI.PadProbeCallback endOfStream;
    private final Map<Pad, NativeLong> probes = new IdentityHashMap<>();
    int selected = -1;

    AudioRoute(Function<String, Element> element, String name, boolean present) {
        out = present ? element.apply(name + "Out") : null;
        sink = out == null ? null : out.getStaticPad("sink");
        outputs = out == null ? new Pad[0] : new Pad[]{out.getStaticPad("src_0"), out.getStaticPad("src_1")};
        Element merge = out != null && ("tempo".equals(name) || "effects".equals(name)) ? element.apply(name + "In") : null;
        mergeInputs = merge == null ? Collections.emptyList() : merge.getSinkPads();
        mergeOutput = merge == null ? null : merge.getStaticPad("src");
        // 用回调当前借用的 GstEvent 判断类型，原生地址会被复用，不能依赖旧的 Java 包装对象类型。
        endOfStream = merge == null ? null : (pad, info, userData) -> {
            Pointer event = FilterApi.INSTANCE.gst_pad_probe_info_get_event(info);
            if (event == null || new GstEventAPI.EventStruct(event).readField("type") != EventType.EOS)
                return PadProbeReturn.OK;
            // ACTIVE 模式只结束选中的分支。push_event 接管新增引用，DROP 释放原引用。
            FilterApi.INSTANCE.gst_pad_push_event(mergeOutput, FilterApi.INSTANCE.gst_mini_object_ref(event));
            return PadProbeReturn.DROP;
        };
        for (Pad input : mergeInputs)
            probes.put(input, FilterApi.INSTANCE.gst_pad_add_probe(input, GstPadAPI.GST_PAD_PROBE_TYPE_EVENT_DOWNSTREAM,
                    endOfStream, null, null));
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
            FilterApi.INSTANCE.gst_pad_remove_probe(input, probes.get(input));
            input.dispose();
        }
        if (mergeOutput != null) mergeOutput.dispose();
        if (sink != null) sink.dispose();
    }
}
