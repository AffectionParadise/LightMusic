package net.doge.playback.engine.gstreamer;

import com.sun.jna.Library;
import com.sun.jna.Pointer;
import org.freedesktop.gstreamer.Structure;
import org.freedesktop.gstreamer.lowlevel.GNative;
import org.freedesktop.gstreamer.lowlevel.GstNative;

import java.util.Map;

import static org.freedesktop.gstreamer.lowlevel.GstStructureAPI.GSTSTRUCTURE_API;
import static org.freedesktop.gstreamer.lowlevel.GstValueAPI.GSTVALUE_API;

// 每帧只解析一次频谱列表，避免为每个频带创建 GValue、Union 和装箱对象。
final class SpectrumReader {
    interface Values extends Library {
        Values INSTANCE = GstNative.load(Values.class);

        Pointer gst_value_list_get_value(Pointer list, int index);
    }

    interface Floats extends Library {
        Floats INSTANCE = GNative.loadLibrary("gobject-2.0", Floats.class, Map.of());

        float g_value_get_float(Pointer value);
    }

    // spectrum 的单通道 magnitude 是浮点列表。所有借用指针只在总线回调内使用。
    static float[] read(Structure data) {
        var value = GSTSTRUCTURE_API.gst_structure_get_value(data, "magnitude");
        if (value == null) return new float[0];
        if (!value.getType().equals(GSTVALUE_API.gst_value_list_get_type())) {
            var alternate = data.getValues(Float.class, "magnitude");
            float[] levels = new float[alternate.size()];
            for (int i = 0; i < levels.length; i++) levels[i] = alternate.get(i);
            return levels;
        }
        int count = GSTVALUE_API.gst_value_list_get_size(value);
        float[] levels = new float[count];
        Pointer list = value.getPointer();
        for (int i = 0; i < count; i++) {
            Pointer band = Values.INSTANCE.gst_value_list_get_value(list, i);
            levels[i] = Floats.INSTANCE.g_value_get_float(band);
        }
        return levels;
    }
}
