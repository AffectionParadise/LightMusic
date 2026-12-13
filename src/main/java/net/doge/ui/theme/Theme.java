package net.doge.ui.theme;

import net.doge.i18n.I18n;
import net.doge.infra.image.ImageUtil;
import net.doge.ui.theme.color.ColorContrast;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Map;

// 主题使用稳定 ID，图片资源按需加载；旧版控件仍可按原接口读取颜色
public final class Theme extends ThemeDefinition {
    private volatile ThemeColors palette;
    private final BufferedImage fallback;
    private volatile BufferedImage img, thumb;
    private volatile boolean failed;

    public Theme(String id, String name, String image, ThemeMode mode, Color bg, Map<String, Color> colors, double opacity) {
        super(id, name, image, mode, bg, colors, opacity);
        palette = resolve(mode == ThemeMode.LIGHT || mode != ThemeMode.DARK && ColorContrast.luminance(bg) > .4, null, 0);
        fallback = ImageUtil.dyeRect(2, 1, bg);
    }

    public boolean isCustom() {
        return id.startsWith("custom-");
    }

    public boolean isPreDefined() {
        return !isCustom();
    }

    public String getName() {
        return isCustom() ? nameKey : I18n.getText("theme.builtin." + nameKey);
    }

    public String getImgKey() {
        return image;
    }

    public boolean hasImg() {
        return image.isEmpty() || img != null;
    }

    public boolean isFailed() {
        return failed;
    }

    public BufferedImage getImg() {
        return img == null ? fallback : img;
    }

    public BufferedImage getImgThumb() {
        return thumb == null ? fallback : thumb;
    }

    public boolean hasThumb() {
        return thumb != null || image.isEmpty();
    }

    public void setThumbnail(BufferedImage thumb) {
        this.thumb = thumb;
    }

    public void setLoadedImage(BufferedImage img) {
        this.img = img;
        failed = img == null && !image.isEmpty();
    }

    public void releaseImage() {
        img = null;
    }

    public ThemeColors palette() {
        return palette;
    }

    public void setPalette(ThemeColors palette) {
        this.palette = palette;
    }

    public Color getBgColor() {
        return palette.background;
    }

    public Color getForeColor() {
        return palette.text;
    }

    public Color getTextColor() {
        return palette.text;
    }

    public Color getSelectedColor() {
        return palette.accent;
    }

    public Color getIconColor() {
        return palette.icon;
    }

    public Color getLyricColor() {
        return palette.lyric;
    }

    public Color getHighlightColor() {
        return palette.highlight;
    }

    public Color getTimeBarColor() {
        return palette.played;
    }

    public Color getScrollBarColor() {
        return palette.scroll;
    }

    public Color getSliderColor() {
        return palette.slider;
    }

    public Color getSpectrumColor() {
        return palette.spectrum;
    }
}
