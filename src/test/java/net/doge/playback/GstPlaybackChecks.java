package net.doge.playback;

import net.doge.playback.audio.SpectrumConstants;
import net.doge.playback.audio.SpectrumFrame;
import net.doge.playback.engine.gstreamer.GstMediaSession;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BooleanSupplier;

// 在独立 JVM 中运行，需要本机 GStreamer 和可用音频设备。用静音 WAV 检查真实媒体时钟。
public final class GstPlaybackChecks {
    public static void main(String[] args) throws Exception {
        Path source = Files.createTempFile("lightmusic-seek-", ".wav");
        try {
            int rate = 32000, frames = rate * 8;
            AudioFormat format = new AudioFormat(rate, 16, 2, true, false);
            byte[] silence = new byte[frames * format.getFrameSize()];
            try (AudioInputStream stream = new AudioInputStream(new ByteArrayInputStream(silence), format, frames)) {
                AudioSystem.write(stream, AudioFileFormat.Type.WAVE, source.toFile());
            }
            for (double speed : new double[]{.5, 1, 2}) verifySpeed(source, speed);
        } finally {
            GstMediaSession.shutdownRuntime();
            Files.deleteIfExists(source);
        }
    }

    private static void verifySpeed(Path source, double speed) throws Exception {
        try (GstMediaSession session = new GstMediaSession(source.toUri().toString(), false, null)) {
            session.setMute(true);
            session.setVolume(0);
            session.setSpeed(speed);
            session.prepare();
            PlaybackController.Binding binding = new PlaybackController().bind(session);
            until(binding::canSeek, "seekability");
            double target = binding.seek(2);
            until(() -> Math.abs(session.getPositionSeconds() - target) < .1, "paused seek");
            Thread.sleep(250);
            if (session.isPlayRequested() || session.isPlaying() || Math.abs(session.getPositionSeconds() - target) > .1)
                throw new AssertionError("Unexpected resume while seeking");
            session.play();
            until(session::isPlaying, "resume");
            Thread.sleep(180);
            double position = session.getPositionSeconds();
            long start = System.nanoTime();
            Thread.sleep(850);
            double rate = (session.getPositionSeconds() - position) * 1e9 / (System.nanoTime() - start);
            System.out.printf("Speed %.2f, measured %.2f%n", speed, rate);
            if (!Double.isFinite(rate) || Math.abs(rate - speed) > .25) throw new AssertionError("Incorrect speed");
            if (session.supportsSpectrum()) {
                until(() -> session.lastSpectrum() != null, "spectrum frame");
                SpectrumFrame frame = session.lastSpectrum();
                if (frame.rate <= 0 || frame.magnitudes().length != SpectrumConstants.NUM_BANDS
                        || frame.generation != session.spectrumGeneration())
                    throw new AssertionError("Invalid spectrum frame");
                binding.seek(3);
                until(() -> frame.generation != session.spectrumGeneration(), "spectrum generation after seek");
                until(() -> session.lastSpectrum() != null && session.lastSpectrum().generation != frame.generation,
                        "new spectrum after seek");
                System.out.printf("Spectrum sample rate %d Hz%n", frame.rate);
            }
            session.pause();
            if (session.lastSpectrum() != null) throw new AssertionError("Stale spectrum after pause");
            until(() -> !session.isPlaying(), "pause");
        }
    }

    private static void until(BooleanSupplier condition, String operation) throws InterruptedException {
        for (int i = 0; i < 120; i++) {
            if (condition.getAsBoolean()) return;
            Thread.sleep(50);
        }
        throw new AssertionError(operation);
    }
}
