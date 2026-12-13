package net.doge.infra.image;

import com.sun.net.httpserver.HttpServer;
import net.doge.sdk.util.SdkUtil;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicInteger;

// 用纯色小图复现 CDN 以 .jpg 地址返回动画 WebP 的情况，无需联网。
public final class ImageFilesChecks {
    // 两帧 2x2 无损 WebP，先红后蓝。
    private static final byte[] ANIMATION = Base64.getDecoder().decode(
            "UklGRoQAAABXRUJQVlA4WAoAAAACAAAAAQAAAQAAQU5JTQYAAAAAAAAAAABBTk1GKAAAAAAAAAAAAAEAAAEAAGQA"
                    + "AAJWUDhMDwAAAC8BQAAABxD9j/4HIqL/AQBBTk1GKAAAAAAAAAAAAAEAAAEAAGQAAAJWUDhMDwAAAC8BQAAABxDR"
                    + "//4HIqL/AQA=");
    // 4x4 透明画布，首帧是右下角 2x2 半透明绿色（ALPH + VP8）。
    private static final byte[] OFFSET = Base64.getDecoder().decode(
            "UklGRrIAAABXRUJQVlA4WAoAAAASAAAAAwAAAwAAQU5JTQYAAAAAAAAAAABBTk1GVgAAAAEAAAEAAAEAAAEAAGQA"
                    + "AAJBTFBIBQAAAACAgICAAFZQOCAwAAAAEAIAnQEqAgACAAIANCWgAnS6AfgB+AADyAD+5mnf+1oDg1X+Z//774UR"
                    + "26/zFAAAQU5NRigAAAAAAAAAAAABAAABAABkAAACVlA4TA8AAAAvAUAAAAcQ0f/+ByKi/wEA");

    public static void main(String[] args) throws Exception {
        checkRemoteCover();
        checkLocalImages();
        BufferedImage frame = ImageFiles.read(new ByteArrayInputStream(OFFSET));
        if (frame == null || frame.getWidth() != 4 || frame.getHeight() != 4
                || frame.getRGB(0, 0) != 0 || frame.getRGB(2, 2) != 0x8000ff00)
            throw new AssertionError("Frame position or alpha");

        // 模拟分段到达的响应，首帧解码完就应停止读取。
        ByteArrayInputStream input = new ByteArrayInputStream(ANIMATION) {
            @Override
            public synchronized int read(byte[] bytes, int offset, int length) {
                return super.read(bytes, offset, Math.min(length, 4));
            }
        };
        checkRed(ImageFiles.read(input));
        if (input.available() == 0) throw new AssertionError("Read the entire animation");

        // 分别截断帧、放大画布和伪造 ANMF 长度。
        expectInvalid(Arrays.copyOf(ANIMATION, 85));
        byte[] oversized = ANIMATION.clone();
        oversized[26] = 1;
        oversized[29] = 1;
        expectInvalid(oversized);
        byte[] invalidLength = ANIMATION.clone();
        invalidLength[51] = (byte) 0xff;
        expectInvalid(invalidLength);
    }

    private static void checkRemoteCover() throws IOException {
        AtomicInteger hits = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            hits.incrementAndGet();
            try {
                exchange.getResponseHeaders().add("Content-Type", "image/jpeg");
                exchange.sendResponseHeaders(200, ANIMATION.length);
                exchange.getResponseBody().write(ANIMATION);
            } finally {
                exchange.close();
            }
        });
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            checkRed(SdkUtil.extractCover(base + "/cover.jpg"));
            checkRed(ImageFiles.readFromUrl(base + "/cover.webp?size=200"));
            checkRed(ImageFiles.readWebp(base + "/cover.webp"));
            if (hits.get() != 3) throw new AssertionError("Unexpected download count");
        } finally {
            server.stop(0);
        }
    }

    private static void checkLocalImages() throws IOException {
        byte[] still = Base64.getDecoder().decode("UklGRhwAAABXRUJQVlA4TA8AAAAvAUAAAAcQ/Y/+ByKi/wEA");
        checkRed(ImageFiles.read(new ByteArrayInputStream(still)));
        Path cached = Files.createTempFile("cover-", ".jpg");
        try {
            Files.write(cached, ANIMATION);
            BufferedImage frame = ImageFiles.read(cached.toFile());
            checkRed(frame);
            checkRed(ImageFiles.read(cached.toString()));
            Files.delete(cached);
            ImageFiles.toFile(frame, cached.toFile());
            BufferedImage jpeg = ImageFiles.read(cached.toFile());
            if (jpeg == null || jpeg.getWidth() != 2 || (jpeg.getRGB(0, 0) >> 16 & 255) < 250)
                throw new AssertionError("JPEG cache");
        } finally {
            Files.deleteIfExists(cached);
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(7, 5, BufferedImage.TYPE_INT_RGB), "png", bytes);
        BufferedImage png = ImageFiles.read(new ByteArrayInputStream(bytes.toByteArray()));
        if (png == null || png.getWidth() != 7 || png.getHeight() != 5) throw new AssertionError("PNG");
    }

    private static void checkRed(BufferedImage image) {
        if (image == null || image.getWidth() != 2 || image.getHeight() != 2 || image.getRGB(0, 0) != 0xffff0000)
            throw new AssertionError("Expected red first frame");
    }

    private static void expectInvalid(byte[] data) throws IOException {
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(data))) {
            AnimatedWebp.firstFrame(input);
            throw new AssertionError("Accepted invalid frame");
        } catch (IOException expected) {
            // 只允许解码失败，不能按伪造的尺寸分配画布。
        }
    }
}
