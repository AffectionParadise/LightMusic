package net.doge.ui.theme.editor;

import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.resource.ThemeRepository;
import net.doge.i18n.I18n;
import net.doge.ui.theme.Theme;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListLayoutMetrics;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

import static net.doge.infra.image.ScaleUtil.scale;

// 宽幅主题预览显示实际配色和使用状态
public class ThemeListRenderer extends CoverListCellRenderer {
    private final java.util.Set<Theme> loading = new java.util.HashSet<>();

    // 按源图身份缓存已缩放和裁圆角的成品，异步替换缩略图后自然失效。
    private final Map<BufferedImage, BufferedImage> previews = new LinkedHashMap<>(24, .75f, true);
    private long cachedPixels;

    @Override
    protected BufferedImage cachedArtwork(BufferedImage image) {
        return previews.get(image);
    }

    // 混合不同缩放比例的预览图时按实际像素数淘汰，成品位图合计最多约 12 MB。
    @Override
    protected boolean retainArtwork(BufferedImage image, BufferedImage preview) {
        long size = pixels(preview);
        if (size > 3_000_000) return false;
        BufferedImage previous = previews.put(image, preview);
        cachedPixels += size - (previous == null ? 0 : pixels(previous));
        Iterator<BufferedImage> oldest = previews.values().iterator();
        while (previews.size() > 24 || cachedPixels > 3_000_000) {
            cachedPixels -= pixels(oldest.next());
            oldest.remove();
        }
        return true;
    }

    private static long pixels(BufferedImage image) {
        return (long) image.getWidth() * image.getHeight();
    }

    // 只请求滚动到可见区域的缩略图
    private void thumbnail(Theme theme) {
        if (theme.hasThumb() || !loading.add(theme)) return;
        ThemeRepository.loadImage(theme, true).whenComplete((image, error) -> javax.swing.SwingUtilities.invokeLater(() -> {
            loading.remove(theme);
            theme.setThumbnail(error == null ? image : theme.getImgThumb());
            if (owner != null) owner.repaint();
        }));
    }

    @Override
    public ListLayoutMetrics metrics(CustomList<?> list) {
        return ListLayoutMetrics.THEME;
    }

    @Override
    protected Card describe(Object value) {
        Theme theme = (Theme) value;
        thumbnail(theme);
        String type = I18n.getText(theme.isCustom() ? "custom" : "preset");
        if (ThemeManager.favorites().contains(theme.id)) type = details(type, I18n.getText("themeStarred"));
        if (ThemeManager.current() == theme) type = details(type, I18n.getText("inUse"));
        return new Card(theme.getImgThumb(), null, theme.getName(), type, "", "");
    }

    @Override
    protected void decorate(Graphics2D g, Rectangle art) {
        Theme theme = (Theme) item;
        Color[] colors = {theme.getBgColor(), theme.palette().accent, theme.palette().highlight, theme.getTextColor()};
        int x = art.x + scale(10), y = art.y + art.height - scale(22);
        for (Color color : colors) {
            if (color == null) continue;
            ink(g, color, 1);
            g.fillOval(x, y, scale(12), scale(12));
            x += scale(16);
        }
        if (theme == ThemeManager.current()) {
            ink(g, textColor, .9f);
            g.setStroke(new BasicStroke(scale(2)));
            g.drawRoundRect(art.x, art.y, art.width, art.height, scale(20), scale(20));
        }
    }
}
