package net.doge.ui.playback.video;

import com.sun.net.httpserver.SimpleFileServer;
import net.doge.playback.audio.AudioEffectSettings;
import net.doge.playback.engine.gstreamer.GstMediaSession;

import java.awt.image.BufferedImage;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

// 使用外部合成样本，验证实际播放时钟、解码帧、音效及结束回调，服务仅监听本机。
public final class MediaPipelineChecks {
    public static void main(String[] args) throws Exception {
        var root = Path.of(System.getenv("LIGHTMUSIC_TEST_MEDIA")).toAbsolutePath();
        var server = SimpleFileServer.createFileServer(new InetSocketAddress("127.0.0.1", 0), root,
                SimpleFileServer.OutputLevel.NONE);
        server.start();
        try {
            GstMediaSession.initialize();
            for (String type : new String[]{"m4a", "wav", "mp3", "flac", "aiff", "ogg"})
                play(root.resolve("tone." + type).toUri().toASCIIString(), false);
            play(root.resolve("clip.mp4").toUri().toASCIIString(), true);
            String base = "http://127.0.0.1:" + server.getAddress().getPort() + "/";
            play(base + "tone.mp3", false);
            play(base + "live.m3u8", true);
        } finally {
            server.stop(0);
            GstMediaSession.shutdownRuntime();
        }
    }

    // 包含音频的测试视频也保持静音。
    private static void play(String source, boolean video) throws Exception {
        GstMediaSession.awaitPendingClose();
        long start = System.nanoTime();
        VideoFrames frames = new VideoFrames();
        AtomicBoolean ended = new AtomicBoolean();
        try (var session = new GstMediaSession(source, false, video ? frames.createSink() : null)) {
            session.setListener(new GstMediaSession.Listener() {
                @Override public void ended() { ended.set(true); }
            });
            session.setMute(true);
            session.setVolume(0);
            if (source.endsWith("wav")) {
                AudioEffectSettings effects = new AudioEffectSettings();
                effects.set(AudioEffectSettings.Parameter.PITCH, 2);
                effects.set(AudioEffectSettings.Parameter.EQUALIZER, 1);
                session.setAudioEffects(effects);
            }
            session.prepare();
            while (!session.isPrepared() && !session.hasFailed() && System.nanoTime() - start < 5_000_000_000L)
                Thread.sleep(10);
            session.play();
            int count = 0;
            double time = 0;
            long first = -1;
            BufferedImage previous = null;
            while (!session.hasFailed() && !ended.get() && System.nanoTime() - start < 14_000_000_000L) {
                time = Math.max(time, session.getPositionSeconds());
                if (video) {
                    var image = frames.take(previous);
                    if (image != null) {
                        previous = image;
                        count++;
                    }
                }
                if (first < 0 && (video ? count > 0 : time > 0)) first = (System.nanoTime() - start) / 1_000_000;
                Thread.sleep(10);
            }
            System.out.printf("%s first=%dms time=%.2fs frames=%d eos=%b%n",
                    source.substring(source.lastIndexOf('/') + 1), first, time, count, ended.get());
            if (session.hasFailed() || time < 1 || !ended.get() || video && count < 30)
                throw new AssertionError("Media pipeline did not finish correctly " + net.doge.playback.engine.gstreamer.GstDiagnostics.recentLog());
        }
    }
}
