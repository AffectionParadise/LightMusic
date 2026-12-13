package org.cef.browser;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;

// CEF 写入待显示帧，Swing 在事件线程取最新帧，绘制期间不持有写入锁。
final class OsrFrameBuffer {
    private BufferedImage front, back;
    private Rectangle pending, stale;

    // CEF 的缓冲区仅在回调内有效，脏区以物理像素为单位。
    synchronized Rectangle submit(ByteBuffer source, int width, int height, Rectangle[] dirty) {
        if (width <= 0 || height <= 0 || (long) width * height > source.remaining() / 4) return null;
        Rectangle bounds = new Rectangle(width, height);
        Rectangle changed = null;
        if (dirty != null) for (Rectangle rect : dirty) {
            if (rect == null || rect.isEmpty()) continue;
            if (changed == null) changed = new Rectangle(rect);
            else changed.add(rect);
        }
        changed = changed == null ? bounds : changed.intersection(bounds);
        if (changed.isEmpty()) return null;
        if (pending == null && front != null && (front.getWidth() != width || front.getHeight() != height))
            changed = bounds;
        Rectangle copy = changed;
        if (back == null || back.getWidth() != width || back.getHeight() != height) {
            back = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
            pending = null;
            copy = changed = bounds;
        } else if (stale != null) {
            // 交换后的写入面还缺少上次提交的变化，直接从本帧补齐。
            copy = stale.union(changed).intersection(bounds);
        }
        stale = null;
        int[] pixels = ((DataBufferInt) back.getRaster().getDataBuffer()).getData();
        IntBuffer data = source.slice().order(ByteOrder.LITTLE_ENDIAN).asIntBuffer();
        if (copy.width == width) {
            int offset = copy.y * width;
            data.position(offset);
            data.get(pixels, offset, copy.height * width);
        } else {
            for (int y = copy.y; y < copy.y + copy.height; y++) {
                int offset = y * width + copy.x;
                data.position(offset);
                data.get(pixels, offset, copy.width);
            }
        }
        pending = pending == null ? changed : pending.union(changed);
        return changed;
    }

    // 只在 Swing 事件线程交换读写面，不排队回放过期帧。
    synchronized BufferedImage present() {
        if (pending != null) {
            BufferedImage previous = front;
            front = back;
            back = previous;
            stale = pending;
            pending = null;
        }
        return front;
    }
}
