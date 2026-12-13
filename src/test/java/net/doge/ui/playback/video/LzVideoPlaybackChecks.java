package net.doge.ui.playback.video;

import net.doge.catalog.detail.VideoSource;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.source.NetResourceSource;
import net.doge.playback.VideoQuality;
import net.doge.playback.engine.gstreamer.GstAudioDetails;
import net.doge.playback.engine.gstreamer.GstDiagnostics;
import net.doge.playback.engine.gstreamer.GstMediaSession;
import net.doge.sdk.service.SdkResourceDetails;

import java.awt.image.BufferedImage;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

// 独立 JVM 联网检查。传入一个或多个视频 slug，静音播放，不保存媒体或临时地址。
public final class LzVideoPlaybackChecks {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.out.println("Usage: LzVideoPlaybackChecks <video-slug> ...");
            return;
        }
        try {
            GstMediaSession.initialize();
            for (String id : args) play(id);
        } finally {
            GstMediaSession.shutdownRuntime();
        }
    }

    private static void play(String id) throws Exception {
        NetMvInfo mvInfo = new NetMvInfo();
        mvInfo.setSource(NetResourceSource.LZ);
        mvInfo.setId(id);
        VideoSource source = VideoSource.resolve(new SdkResourceDetails(), mvInfo, null, VideoQuality.FHD);
        VideoFrames frames = new VideoFrames();
        try (GstMediaSession session = new GstMediaSession(source.uri.toASCIIString(), false, frames.createSink())) {
            session.setMute(true);
            session.setVolume(0);
            session.prepare();
            session.play();
            checkFrames(session, frames, 5, 40);

            CompletableFuture<GstAudioDetails> details = new CompletableFuture<>();
            session.readAudioDetails(details::complete);
            GstAudioDetails audio = details.get(3, TimeUnit.SECONDS);
            if (audio == null || audio.decoded.rate <= 0 || audio.decoded.channels <= 0)
                throw new AssertionError(id + " missing decoded audio");
            System.out.printf("%s %s %dHz %dch%n", id, session.usesAdaptivePipeline() ? "HLS" : "file",
                    audio.decoded.rate, audio.decoded.channels);
            if (session.canSeek() && session.getSeekEndSeconds() > 35) {
                session.seek(30);
                checkFrames(session, frames, 32, 20);
            }
        }
    }

    // 定位会立即更新逻辑位置，必须继续收到画面且播放时钟前进才能判定成功。
    private static void checkFrames(GstMediaSession session, VideoFrames frames, int target, int timeout) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeout);
        BufferedImage frame = null;
        int count = 0;
        while (!session.hasFailed() && System.nanoTime() < deadline) {
            BufferedImage next = frames.take(frame);
            if (next != null) {
                frame = next;
                count++;
            }
            double position = session.getPositionSeconds();
            if (session.isPlaying() && position >= target && count >= 30) {
                System.out.printf("%.2f/%.2fs %dx%d %d frames%n", position, session.getDurationSeconds(),
                        frame.getWidth(), frame.getHeight(), count);
                return;
            }
            Thread.sleep(15);
        }
        throw new AssertionError("position=" + session.getPositionSeconds() + ", frames=" + count
                + "\n" + GstDiagnostics.recentLog());
    }
}
