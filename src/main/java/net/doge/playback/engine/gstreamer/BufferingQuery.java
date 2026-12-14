package net.doge.playback.engine.gstreamer;

import com.sun.jna.Library;
import net.doge.playback.engine.BufferedRange;
import net.doge.util.core.math.MathUtil;
import org.freedesktop.gstreamer.Element;
import org.freedesktop.gstreamer.Format;
import org.freedesktop.gstreamer.Pad;
import org.freedesktop.gstreamer.lowlevel.GstNative;
import org.freedesktop.gstreamer.lowlevel.annotations.CallerOwnsReturn;
import org.freedesktop.gstreamer.query.Query;

// 在媒体线程查询当前缓冲区间，统一管理 GStreamer Query 的生命周期。
final class BufferingQuery {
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

    // 获取下载流的字节总量，未知时返回负数。
    static long byteLength(Pad input) {
        long[] bytes = {-1};
        return BufferingApi.INSTANCE.gst_pad_peer_query_duration(input, Format.BYTES, bytes) ? bytes[0] : -1;
    }

    // 只返回包含当前位置的连续区间，合并相邻区间并保留缓存之间真实存在的空白
    static BufferedRange range(Element source, Format format, double total, double current) {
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
}
