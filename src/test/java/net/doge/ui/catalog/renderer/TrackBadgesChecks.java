package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.resources.manager.LMIconManager;
import net.doge.library.model.AudioFile;
import net.doge.platform.Format;
import net.doge.playback.AudioQuality;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.download.DownloadColumnLayout;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import static net.doge.infra.image.ScaleUtil.scale;

// 从实际打包的图标库读取各档标记，检查颜色、尺寸、未知值和窄列退让。
public final class TrackBadgesChecks {
    public static void main(String[] args) {
        UIPreProcessor.process();
        NetMusicInfo track = new NetMusicInfo();
        for (boolean light : new boolean[]{false, true}) checkPalette(track, light);
        checkFormats(track);
        checkWidths(track);
    }

    private static void checkPalette(NetMusicInfo track, boolean light) {
        Set<Integer> stripes = new HashSet<>(), colors = new HashSet<>();
        for (int i = 0; i <= NetResourceSource.ALL; i++) {
            track.setSource(i);
            NetMusicInfo row = i == NetResourceSource.ALL ? null : track;
            BufferedImage image = LMIconManager.getImage(TrackBadges.variant(TrackBadges.source(row), light));
            require(image.getHeight() == scale(20) && image.getWidth() == image.getHeight(), "source size");
            require(stripes.add(image.getRGB(image.getWidth() / 2, image.getHeight() * 11 / 12)), "stripe " + i);
            require(!TrackBadges.description(row).isEmpty(), "accessible source");
        }
        require(TrackBadges.source(track) == null && TrackBadges.quality(null) == null, "aggregate or local");
        track.setSource(NetResourceSource.NC);
        for (int i = AudioQuality.HR; i <= AudioQuality.LQ; i++) {
            track.setQualityType(i);
            BufferedImage image = LMIconManager.getImage(TrackBadges.variant(TrackBadges.quality(track), light));
            require(image.getWidth() == scale(30) && image.getHeight() == scale(20), "quality size");
            require(colors.add(image.getRGB(scale(3), image.getHeight() / 2)), "quality color " + i);
        }
        for (String suffix : Format.AUDIO_TYPE_SUPPORTED) {
            String key = TrackBadges.variant(TrackBadges.format(suffix), light);
            require(LMIconManager.getImage(key).getHeight() == scale(20), key);
        }
    }

    private static void checkWidths(NetMusicInfo track) {
        BufferedImage canvas = new BufferedImage(scale(100), scale(30), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        try {
            require(TrackBadges.paint(g, track, null, 0, scale(15), scale(19)) == 0, "clipped badge");
            require(TrackBadges.paint(g, track, null, 0, scale(15), scale(30)) == scale(20) + scale(5), "source first");
            int gap = scale(5), source = scale(20), flac = scale(44);
            AudioFile local = new AudioFile("track.FLAC");
            require(TrackBadges.paint(g, null, local, 0, scale(15), scale(90)) == source + flac + 2 * gap, "local");
            require(TrackBadges.paintDownload(g, track, "FLAC", 0, scale(15), scale(72)) == source + flac + 2 * gap, "download");
            require(TrackBadges.paintDownload(g, track, "FLAC", 0, scale(15), flac) == flac + gap, "format first");
            require(TrackBadges.paintDownload(g, track, "FLAC", 0, scale(15), flac - 1) == 0, "no partial format");
            for (int width : new int[]{320, 450, 739, 740, 900}) {
                DownloadColumnLayout columns = new DownloadColumnLayout(scale(width), scale(72));
                int space = columns.stacked ? columns.progress.x - columns.title.x - scale(8) : columns.type.width;
                require(space >= source + gap + flac && columns.progress.width > 0, "download layout " + width);
            }
        } finally {
            g.dispose();
        }
        track.setQualityType(AudioQuality.UNKNOWN);
        require(TrackBadges.quality(track) == null, "unknown quality");
    }

    // 验证打包资源及本地、网络和下载记录使用的格式识别规则。
    private static void checkFormats(NetMusicInfo track) {
        for (String suffix : Format.AUDIO_TYPE_SUPPORTED) {
            String upper = suffix.toUpperCase(Locale.ROOT);
            String key = TrackBadges.format(" ." + upper + " ");
            require(key.equals("format." + suffix), upper);
            BufferedImage icon = LMIconManager.getImage(key);
            require(icon.getHeight() == scale(20) && icon.getWidth() == scale(suffix.length() == 3 ? 36 : 44), upper);
            require(suffix.equals(Format.audioSuffix("https://test/audio." + upper + "?file=.mp3#track.wav")), upper);
        }
        require(LMIconManager.getImage(TrackBadges.format("FLV")).getHeight() == scale(20), "video");
        require("format.unknown".equals(TrackBadges.format(null)), "pending");
        require("format.unknown".equals(TrackBadges.format(" ")), "empty");
        require(LMIconManager.getImage(TrackBadges.format("unlisted")).getHeight() == scale(20), "unknown");
        AudioFile file = new AudioFile("file.OGG");
        require("format.ogg".equals(TrackBadges.format(TrackBadges.fileFormat(file))), "local extension");
        file.setFormat("opus");
        require("opus".equals(TrackBadges.fileFormat(file)), "local metadata");
        for (String url : new String[]{null, "", "https://test/flac.mp3/stream?token=.wav", "https://test.mp3", "//test.wav"})
            require(Format.audioSuffix(url) == null, "unexpected format " + url);
        require(TrackBadges.resolvedFormat(track) == null, "default must not imply MP3");
        track.setPlayUrl("https://test/record.WAV?key=1");
        require("wav".equals(TrackBadges.resolvedFormat(track)), "wave");
        track.setPlayUrl(null);
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }
}
