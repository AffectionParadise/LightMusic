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

// 在独立 JVM 中运行，需要本机 GStreamer 和可用音频设备。静音播放 1 kHz WAV，验证时钟与频谱。
public final class GstPlaybackChecks {
    public static void main(String[] args) throws Exception {
        Path source = Files.createTempFile("lightmusic-seek-", ".wav");
        try {
            int rate = 32000, frames = rate * 8;
            AudioFormat format = new AudioFormat(rate, 16, 2, true, false);
            byte[] tone = new byte[frames * format.getFrameSize()];
            for (int i = 0; i < frames; i++) {
                int sample = (int) (4000 * Math.sin(2 * Math.PI * 1000 * i / rate));
                tone[4 * i] = tone[4 * i + 2] = (byte) sample;
                tone[4 * i + 1] = tone[4 * i + 3] = (byte) (sample >> 8);
            }
            try (AudioInputStream stream = new AudioInputStream(new ByteArrayInputStream(tone), format, frames)) {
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
                // 1 kHz 正弦波应在对应频带出现峰值，检测原生取值错误、全零帧及音调改变。
                float[] bands = frame.magnitudes();
                int peak = 0;
                for (int i = 1; i < bands.length; i++) if (bands[i] > bands[peak]) peak = i;
                double frequency = (double) peak * frame.rate / (2 * bands.length);
                if (Math.abs(frequency - 1000) > 65 || bands[peak] <= SpectrumConstants.THRESHOLD)
                    throw new AssertionError("Spectrum peak at " + frequency + " Hz");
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
