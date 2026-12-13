package net.doge.ui.background.filter;

import net.doge.infra.image.GaussianBlurHelper;
import net.doge.ui.background.BackgroundSettings;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.background.BackgroundReadability;
import net.doge.util.core.math.MathUtil;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

import static net.doge.ui.background.BackgroundSettings.Param.*;

// 模糊、颜色调整、可读性遮罩分层执行，逐像素调整合并为一次扫描。
public final class BackgroundFilters implements BackgroundFilter {
    private final BackgroundSettings settings;
    private final ThemeColors colors;
    private final boolean readable;

    public BackgroundFilters(BackgroundSettings settings, ThemeColors colors, boolean readable) {
        this.settings = settings;
        this.colors = colors;
        this.readable = readable;
    }

    @Override
    public BufferedImage apply(BufferedImage frame) {
        int w = frame.getWidth(), h = frame.getHeight();
        int blur = settings.get(BLUR);
        if (blur > 0) frame = GaussianBlurHelper.blur(frame, Math.max(1, Math.min(w, h) * blur / 950));
        adjust(frame);
        return readable && settings.adaptive ? BackgroundReadability.apply(frame, colors) : frame;
    }

    // 以中心为原点计算真实径向暗角，固定噪点种子避免暂停或重绘时闪烁。
    private void adjust(BufferedImage image) {
        int w = image.getWidth(), h = image.getHeight();
        double contrast = 1 + settings.get(CONTRAST) / 100d, sat = settings.get(SATURATION) / 100d;
        double offset = 127.5 * (1 - contrast) + settings.get(BRIGHTNESS) * 2.55;
        double warmth = settings.get(TEMPERATURE) * .65, shade = settings.get(VIGNETTE) / 100d;
        double overlay = settings.get(OVERLAY) / 100d;
        int grain = settings.get(GRAIN);
        if (contrast == 1 && sat == 1 && offset == 0 && warmth == 0 && shade == 0 && overlay == 0 && grain == 0) return;
        int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        int seed = 731;
        for (int y = 0, i = 0; y < h; y++) {
            double dy = (2d * y + 1) / h - 1;
            for (int x = 0; x < w; x++, i++) {
                int pixel = pixels[i], r = (pixel >> 16) & 255, g = (pixel >> 8) & 255, b = pixel & 255;
                double grey = (.2126 * r + .7152 * g + .0722 * b) * (1 - sat);
                double dx = (2d * x + 1) / w - 1, distance = (dx * dx + dy * dy) * .5;
                double scale = (1 - shade * distance * distance) * (1 - overlay);
                seed = 1664525 * seed + 1013904223;
                double noise = (seed >> 16) * (grain / 32768d);
                double base = (grey * contrast + offset) * scale + noise;
                double gain = sat * contrast * scale;
                pixels[i] = 0xff000000 | channel(r * gain + base + warmth * scale) << 16
                        | channel(g * gain + base) << 8 | channel(b * gain + base - warmth * scale);
            }
        }
    }

    private static int channel(double value) {
        return MathUtil.clamp((int) (value + .5), 0, 255);
    }
}
