package net.doge.ui.playback.video;

import net.doge.infra.log.LogUtil;
import org.freedesktop.gstreamer.*;
import org.freedesktop.gstreamer.elements.AppSink;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.concurrent.atomic.AtomicReference;

// GStreamer 按媒体时钟送帧，解码线程和 EDT 分别持有写入帧和显示帧，中间只保留最新帧。
public final class VideoFrames {
    private final AtomicReference<BufferedImage> ready = new AtomicReference<>();
    private final AtomicReference<BufferedImage> spare = new AtomicReference<>();
    private BufferedImage writing;
    private volatile Runnable repaint;

    // 会话持有并释放 sink，显示层只保存普通像素，切换会话时无需等待原生对象。
    AppSink createSink() {
        AppSink sink = new AppSink("lightmusic-video");
        try {
            String format = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN ? "BGRx" : "xRGB";
            Caps caps = new Caps("video/x-raw,pixel-aspect-ratio=1/1,format=" + format);
            try {
                sink.setCaps(caps);
            } finally {
                caps.dispose();
            }
            sink.set("sync", true);
            sink.set("max-buffers", 2);
            sink.set("drop", true);
            sink.set("enable-last-sample", false);
            sink.set("emit-signals", true);
            sink.connect((AppSink.NEW_SAMPLE) source -> receive(source.pullSample()));
            sink.connect((AppSink.NEW_PREROLL) source -> receive(source.pullPreroll()));
            return sink;
        } catch (RuntimeException | LinkageError failure) {
            sink.dispose();
            throw failure;
        }
    }

    void onFrame(Runnable callback) {
        repaint = callback;
        if (callback != null && ready.get() != null) callback.run();
    }

    // 只有完整视频帧才能换入显示槽，原生映射不跨线程、不跨回调保留。
    private FlowReturn receive(Sample sample) {
        if (sample == null) return FlowReturn.FLUSHING;
        try {
            Structure info = sample.getCaps().getStructure(0);
            int width = info.getInteger("width"), height = info.getInteger("height");
            Buffer buffer = sample.getBuffer();
            ByteBuffer data = buffer.map(false);
            if (data == null) return FlowReturn.ERROR;
            try {
                copy(data.order(ByteOrder.nativeOrder()).asIntBuffer(), width, height);
            } finally {
                buffer.unmap();
            }
            return FlowReturn.OK;
        } catch (RuntimeException error) {
            LogUtil.error("读取视频帧", error);
            return FlowReturn.ERROR;
        } finally {
            sample.dispose();
        }
    }

    // 已有待绘制帧时仅替换内容，避免在 EDT 排队形成越来越大的音画延迟。
    void copy(IntBuffer pixels, int width, int height) {
        if (width <= 0 || height <= 0 || (long) width * height > pixels.remaining())
            throw new IllegalArgumentException("Invalid video frame size");
        if (writing == null) writing = spare.getAndSet(null);
        if (writing == null || writing.getWidth() != width || writing.getHeight() != height)
            writing = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        int[] rgb = ((DataBufferInt) writing.getRaster().getDataBuffer()).getData();
        int stride = pixels.remaining() / height;
        if (stride == width) pixels.get(rgb);
        else {
            int start = pixels.position();
            for (int y = 0; y < height; y++) {
                pixels.position(start + y * stride);
                pixels.get(rgb, y * width, width);
            }
        }
        writing = ready.getAndSet(writing);
        Runnable notify = repaint;
        if (writing == null && notify != null) notify.run();
    }

    // EDT 结束上一帧绘制后才归还缓冲区，缩放与复制可同时进行。
    BufferedImage take(BufferedImage previous) {
        BufferedImage next = ready.getAndSet(null);
        if (next != null && previous != null) spare.set(previous);
        return next;
    }
}
