package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.resources.manager.LMIconManager;
import net.doge.library.model.AudioFile;
import net.doge.platform.Format;
import net.doge.playback.AudioQuality;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.download.DownloadColumnLayout;
import net.doge.ui.theme.ThemeManager;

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
        track.setSource(NetResourceSource.NC);
        track.setQualityType(AudioQuality.HR);
        for (double dpi : new double[]{1, 1.25, 1.5, 1.75, 2}) checkDevicePixels(track, dpi);
    }

    // 歌曲行与下载行均应使用目标尺寸的矢量原图，避免分数缩放导致描边变糊。
    private static void checkDevicePixels(NetMusicInfo track, double dpi) {
        var canvas = new BufferedImage(scale(240), scale(180), BufferedImage.TYPE_INT_ARGB);
        var g = canvas.createGraphics();
        try {
            g.translate(.32, .61);
            g.scale(dpi, dpi);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            TrackBadges.paint(g, track, null, 3, scale(20), scale(98));
            TrackBadges.paintDownload(g, track, "FLAC", 3, scale(60), scale(98));
        } finally {
            g.dispose();
        }
        int second = 3 + scale(20) + scale(5);
        checkRaster(canvas, TrackBadges.source(track), 20, 3, scale(20), dpi);
        checkRaster(canvas, TrackBadges.quality(track), 30, second, scale(20), dpi);
        checkRaster(canvas, TrackBadges.format("flac"), 44, second, scale(60), dpi);
    }

    // 在像素网格上逐点核对图标透明度。
    private static void checkRaster(BufferedImage canvas, String key, int width, int x, int center, double dpi) {
        String variant = TrackBadges.variant(key, ThemeManager.colors().light);
        var raw = LMIconManager.raster(variant, (int) Math.round(scale(width) * dpi));
        int left = (int) Math.round(.32 + x * dpi);
        int top = (int) Math.round(.61 + (center - scale(20) / 2) * dpi);
        for (int row = 0; row < raw.getHeight(); row++)
            for (int col = 0; col < raw.getWidth(); col++)
                if (raw.getRGB(col, row) >>> 24 != canvas.getRGB(left + col, top + row) >>> 24)
                    throw new AssertionError(key + " resampled at " + dpi + " (" + col + ", " + row + ")");
    }

    private static void checkPalette(NetMusicInfo track, boolean light) {
        Set<Integer> backgrounds = new HashSet<>(), colors = new HashSet<>();
        for (int i = 0; i <= NetResourceSource.ALL; i++) {
            track.setSource(i);
            NetMusicInfo row = i == NetResourceSource.ALL ? null : track;
            BufferedImage image = LMIconManager.getImage(TrackBadges.variant(TrackBadges.source(row), light));
            require(image.getHeight() == scale(20) && image.getWidth() == image.getHeight(), "source size");
            int middle = image.getWidth() / 2;
            int background = image.getRGB(0, middle);
            require(backgrounds.add(background), "source color " + i);
            require(background == image.getRGB(middle, image.getHeight() - 2)
                    && (background >>> 24) == 255 && (image.getRGB(0, 0) >>> 24) < 128, "rounded color fill " + i);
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
