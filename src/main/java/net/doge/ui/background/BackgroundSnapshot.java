package net.doge.ui.background;

import net.doge.ui.background.filter.BackgroundFilters;
import net.doge.ui.background.renderer.Artwork;
import net.doge.ui.background.renderer.BackgroundRenderer;
import net.doge.ui.theme.ThemeColors;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;

import static net.doge.ui.background.BackgroundSettings.Param.*;

// 一次渲染所需的全部状态，后台线程不读取正在变化的 Swing 组件。
public final class BackgroundSnapshot {
    public final boolean fallback;
    private final BackgroundCache cache;
    private final BackgroundRenderer renderer;
    private final BackgroundFilters filters;
    private final List<?> key;
    private final int width, height, zoom;

    public BackgroundSnapshot(BackgroundCache cache, BackgroundSettings settings, BufferedImage album,
                              BufferedImage theme, ThemeColors colors, boolean readable, int w, int h, int limit) {
        this.cache = cache;
        BackgroundSettings s = settings.copy();
        Artwork artwork = cache.resolve(s, album, theme);
        fallback = artwork.fallback;
        renderer = artwork.renderer(s.style);
        filters = new BackgroundFilters(s, colors, readable);
        int cap = s.style.animated() ? 480 : s.get(BLUR) > 0 ? 960 : 2560;
        double scale = Math.min(1, Math.min(cap, limit) / (double) Math.max(1, Math.max(w, h)));
        width = Math.max(1, (int) Math.round(w * scale));
        height = Math.max(1, (int) Math.round(h * scale));
        zoom = s.get(ZOOM);
        // 仅动画参数改变时可继续复用静态帧。
        key = Arrays.asList(artwork.id, s.style, width, height, readable && s.adaptive, colors.text, colors.background,
                zoom, s.get(BLUR), s.get(BRIGHTNESS), s.get(CONTRAST), s.get(SATURATION), s.get(TEMPERATURE),
                s.get(VIGNETTE), s.get(OVERLAY), s.get(GRAIN));
    }

    public BufferedImage still() {
        BufferedImage image = cache.get(key);
        if (image == null) {
            image = frame(0);
            cache.put(key, image);
        }
        return image;
    }

    public BufferedImage frame(double time) {
        BufferedImage image = renderer.render(width, height, time);
        if (zoom != 100) image = Artwork.cover(image, width, height, zoom / 100d);
        return filters.apply(image);
    }
}
