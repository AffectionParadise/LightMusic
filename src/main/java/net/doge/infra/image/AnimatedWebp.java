package net.doge.infra.image;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

// 现有 WebP 解码器只支持静态图。封面只取第一个 ANMF，后续帧无需下载或解码。
final class AnimatedWebp {
    private static final int RIFF = 0x52494646;
    private static final int WEBP = 0x57454250;
    private static final int VP8X = 0x56503858;
    private static final int ANMF = 0x414E4D46;
    private static final int ANIMATION_FLAG = 0x02;
    private static final int ALPHA_FLAG = 0x10;
    private static final int HEADER_SIZE = 30; // RIFF + WEBP + VP8X
    private static final int FRAME_HEADER_SIZE = 16;
    private static final int MAX_FRAME_BYTES = 32 * 1024 * 1024;
    private static final int MAX_PIXELS = 4096 * 4096;

    private AnimatedWebp() {
    }

    static boolean matches(DataInputStream in) throws IOException {
        in.mark(21);
        try {
            return in.readInt() == RIFF && in.skipBytes(4) == 4 && in.readInt() == WEBP
                    && in.readInt() == VP8X && in.skipBytes(4) == 4 && (in.readUnsignedByte() & ANIMATION_FLAG) != 0;
        } catch (EOFException e) {
            return false;
        } finally {
            in.reset();
        }
    }

    static BufferedImage firstFrame(DataInputStream in) throws IOException {
        byte[] header = new byte[HEADER_SIZE];
        in.readFully(header);
        ByteBuffer buffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
        if (buffer.getInt(16) != 10) throw new IOException("Invalid WebP VP8X header");
        long remaining = Integer.toUnsignedLong(buffer.getInt(4)) + 8 - HEADER_SIZE;
        while (remaining >= 8) {
            int type = in.readInt();
            int size = Integer.reverseBytes(in.readInt());
            if (size < 0 || size > MAX_FRAME_BYTES) throw new IOException("Invalid WebP chunk size");
            int padded = size + (size & 1);
            remaining -= 8 + padded;
            if (remaining < 0) throw new EOFException("WebP chunk exceeds RIFF size");
            if (type == ANMF) return decode(in, header, size);
            if (in.skipBytes(padded) != padded) throw new EOFException("Truncated WebP chunk");
        }
        throw new IOException("Missing WebP animation frame");
    }

    private static BufferedImage decode(DataInputStream in, byte[] header, int size) throws IOException {
        if (size < FRAME_HEADER_SIZE + 8) throw new IOException("Invalid WebP frame size");
        int width = uint24(header, 24) + 1;
        int height = uint24(header, 27) + 1;
        byte[] frame = new byte[FRAME_HEADER_SIZE];
        in.readFully(frame);
        int x = uint24(frame, 0) * 2, y = uint24(frame, 3) * 2;
        int w = uint24(frame, 6) + 1, h = uint24(frame, 9) + 1;
        if ((long) width * height > MAX_PIXELS || x + w > width || y + h > height)
            throw new IOException("Invalid WebP frame bounds");

        // 保留帧内的 ALPH、VP8 或 VP8L 数据，改用首帧尺寸和静态 VP8X 头。
        byte[] still = new byte[HEADER_SIZE + size - FRAME_HEADER_SIZE];
        System.arraycopy(header, 0, still, 0, HEADER_SIZE);
        ByteBuffer.wrap(still).order(ByteOrder.LITTLE_ENDIAN).putInt(4, still.length - 8);
        still[20] &= ALPHA_FLAG;
        System.arraycopy(frame, 6, still, 24, 6);
        in.readFully(still, HEADER_SIZE, size - FRAME_HEADER_SIZE);
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(still));
        if (image == null || image.getWidth() != w || image.getHeight() != h)
            throw new IOException("Invalid WebP frame data");
        if (width == w && height == h) return image;

        // 局部首帧需要在原始画布上定位，避免裁剪封面时错位。
        BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        try {
            g.setComposite(AlphaComposite.Src);
            g.drawImage(image, x, y, null);
        } finally {
            g.dispose();
        }
        return canvas;
    }

    private static int uint24(byte[] bytes, int offset) {
        return (bytes[offset] & 255) | (bytes[offset + 1] & 255) << 8 | (bytes[offset + 2] & 255) << 16;
    }
}
