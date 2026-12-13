package org.cef.browser;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;

// 检查丢弃中间帧、连续局部更新及调整尺寸后，读写面是否仍与原始图像一致。
public final class OsrFrameBufferChecks {
    public static void main(String[] args) {
        OsrFrameBuffer frames = new OsrFrameBuffer();
        Random random = new Random(27);
        BufferedImage display = null;
        int[] shown = null;
        for (int width : new int[]{84, 42, 84, 98, 13}) {
            int height = 45;
            ByteBuffer pixels = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < 120; i++) {
                Rectangle area = new Rectangle(random.nextInt(width - 3), random.nextInt(height - 2), 3, 2);
                for (int y = area.y; y < area.y + area.height; y++)
                    for (int x = area.x; x < area.x + area.width; x++)
                        pixels.putInt(4 * (y * width + x), 0xff000000 | random.nextInt(0x1000000));
                frames.submit(pixels, width, height, new Rectangle[]{area});
                if (pixels.position() != 0) throw new AssertionError("Source mutated");
                if (display != null) {
                    for (int j = 0; j < shown.length; j++)
                        if (display.getRGB(j % display.getWidth(), j / display.getWidth()) != shown[j])
                            throw new AssertionError("Displayed frame changed during write");
                }
                if (i % 4 == 2 || i % 4 == 3) continue;
                display = frames.present();
                shown = display.getRGB(0, 0, width, height, null, 0, width);
                for (int j = 0; j < shown.length; j++)
                    if (shown[j] != pixels.getInt(4 * j)) throw new AssertionError("Stale pixel " + j);
            }
        }
        if (frames.submit(ByteBuffer.allocate(4), 8, 8, null) != null) throw new AssertionError("Short buffer");
    }
}
