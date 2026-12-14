package net.doge.ui.playback.video;

import com.sun.management.OperatingSystemMXBean;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.playback.engine.gstreamer.GstMediaSession;
import net.doge.ui.catalog.renderer.MusicListRenderer;
import net.doge.ui.widget.list.CustomList;

import javax.sound.sampled.*;
import javax.swing.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

// 独立进程性能复测，使用发行包的真实类和依赖，不安装到播放器内。
public final class Performance {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && args[0].equals("list")) {
            SwingUtilities.invokeAndWait(Performance::list);
        } else if (args.length == 2 && (args[0].equals("media") || args[0].equals("video") || args[0].equals("video-warm"))
                && Files.isRegularFile(Path.of(args[1]))) {
            long start = System.nanoTime();
            GstMediaSession.initialize();
            try {
                System.out.println("GStreamer init ms=" + (System.nanoTime() - start) / 1_000_000);
                boolean media = args[0].equals("media");
                if (!media) {
                    // 与旧发行包共用基准脚本，只有预热组才需要新版播放器接口。
                    if (args[0].equals("video-warm")) {
                        java.util.function.Supplier<?> sink = () -> new VideoFrames().createSink();
                        GstMediaSession.class.getMethod("warmVideo", java.util.function.Supplier.class).invoke(null, sink);
                    }
                    Thread.sleep(650);
                }
                for (int i = 0; i < 4; i++) video(Path.of(args[1]), i);
                if (media) audio();
            } finally {
                GstMediaSession.shutdownRuntime();
            }
        } else throw new IllegalArgumentException("Expected list or (media|video|video-warm) <local video>");
    }

    // 每个新进程的第 0 次对应首次构建，后续三次用于区分缓存和类初始化的影响。
    private static void video(Path file, int index) throws Exception {
        if (!GstMediaSession.awaitPendingClose()) throw new IllegalStateException("Video session still closing");
        VideoFrames frames = new VideoFrames();
        AtomicLong first = new AtomicLong();
        CountDownLatch ready = new CountDownLatch(1);
        frames.onFrame(() -> {
            first.compareAndSet(0, System.nanoTime());
            ready.countDown();
        });
        long start = System.nanoTime();
        var sink = frames.createSink();
        long created = System.nanoTime();
        try (var session = new GstMediaSession(file.toUri().toASCIIString(), false, sink)) {
            long built = System.nanoTime();
            prepare(session);
            session.play();
            if (!ready.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Missing video frame");
            System.out.printf("video %d build ms=%d first ms=%d sink ms=%d%n", index,
                    (built - start) / 1_000_000, (first.get() - start) / 1_000_000, (created - start) / 1_000_000);
            Thread.sleep(300);
        }
    }

    // 避免把播放失败或未准备好的等待误计为低负载。
    private static void prepare(GstMediaSession session) throws InterruptedException {
        session.setMute(true);
        session.setVolume(0);
        session.prepare();
        long start = System.nanoTime();
        while (!session.isPrepared()) {
            if (session.hasFailed() || System.nanoTime() - start > 8_000_000_000L)
                throw new IllegalStateException("Cannot prepare media");
            Thread.sleep(5);
        }
    }

    // 合成 22 秒的双声道 WAV，按可用逻辑处理器数折算整机占用。
    private static void audio() throws Exception {
        if (!GstMediaSession.awaitPendingClose()) throw new IllegalStateException("Previous session still closing");
        var os = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
        int samples = 44100 * 22;
        byte[] pcm = new byte[4 * samples];
        for (int i = 0; i < samples; i++) {
            short v = (short) (Math.sin(2 * Math.PI * 440 * i / 44100) * 2000);
            pcm[4 * i] = pcm[4 * i + 2] = (byte) v;
            pcm[4 * i + 1] = pcm[4 * i + 3] = (byte) (v >> 8);
        }
        Path wav = Files.createTempFile("lightmusic-bench-", ".wav");
        try {
            try (var stream = new AudioInputStream(new ByteArrayInputStream(pcm),
                    new AudioFormat(44100, 16, 2, true, false), samples)) {
                AudioSystem.write(stream, AudioFileFormat.Type.WAVE, wav.toFile());
            }
            try (var session = new GstMediaSession(wav.toUri().toASCIIString(), false, null)) {
                prepare(session);
                Thread.sleep(500);
                session.play();
                Thread.sleep(1800);
                for (int i = 0; i < 3; i++) {
                    double pos = session.getPositionSeconds();
                    long start = System.nanoTime(), cpu = os.getProcessCpuTime();
                    Thread.sleep(3500);
                    long delta = os.getProcessCpuTime() - cpu, elapsed = System.nanoTime() - start;
                    double end = session.getPositionSeconds();
                    if (cpu < 0 || delta < 0 || end - pos < 3 || session.hasFailed())
                        throw new IllegalStateException("Invalid CPU sample or playback interrupted");
                    System.out.printf(Locale.ROOT, "audio %d CPU=%.3f%% position=%.2f cpus=%d%n",
                            i, delta * 100.0 / elapsed / os.getAvailableProcessors(), end, os.getAvailableProcessors());
                }
            }
        } finally {
            GstMediaSession.awaitPendingClose();
            Files.deleteIfExists(wav);
        }
    }

    // 固定行高、视口和滚动步长，不将网络封面获取时间计入绘制。
    private static void list() {
        var model = new DefaultListModel<NetMusicInfo>();
        for (int i = 0; i < 300; i++) {
            var track = new NetMusicInfo();
            track.setId(Integer.toString(i));
            track.setName("第 " + i + " 首歌曲 Example Song / 星辰与海洋");
            track.setArtist("艺术家 " + i % 40);
            track.setAlbumName("album " + i);
            track.setDuration(210 + i);
            model.addElement(track);
        }
        var list = new CustomList<>(model);
        var renderer = new MusicListRenderer(null);
        renderer.setCurrentIndex(() -> -1);
        list.setCellRenderer(renderer);
        list.setFixedCellWidth(960);
        list.setFixedCellHeight(56);
        list.setSize(960, 56 * model.size());
        list.doLayout();
        for (double scale : new double[]{1, 1.5}) {
            var surface = new BufferedImage((int) (960 * scale), (int) (580 * scale), BufferedImage.TYPE_INT_ARGB_PRE);
            var g = surface.createGraphics();
            try {
                g.scale(scale, scale);
                for (int round = 0; round < 3; round++) {
                    long[] times = new long[450];
                    for (int i = -90; i < times.length; i++) {
                        long start = System.nanoTime();
                        int offset = (i + 90) * 23;
                        g.setClip(0, 0, 960, 580);
                        g.translate(0, -offset);
                        list.paint(g);
                        g.translate(0, offset);
                        if (i >= 0) times[i] = System.nanoTime() - start;
                    }
                    Arrays.sort(times);
                    System.out.printf(Locale.ROOT, "list %.1f median ms=%.3f P95 ms=%.3f%n",
                            scale, times[225] / 1e6, times[427] / 1e6);
                }
            } finally {
                g.dispose();
            }
        }
    }
}
