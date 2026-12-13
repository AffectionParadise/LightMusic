package net.doge.ui.theme.editor;

import net.doge.i18n.I18n;
import net.doge.ui.theme.Theme;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.resource.ThemeRepository;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListLayoutMetrics;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;

import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 宽幅主题预览显示实际配色和使用状态
public class ThemeListRenderer extends CoverListCellRenderer {
    private final java.util.Set<Theme> loading = new java.util.HashSet<>();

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
        String type = I18n.getText(theme.isCustom() ? "theme.custom" : "theme.preset");
        if (ThemeManager.favorites().contains(theme.id)) type = details(type, I18n.getText("theme.starred"));
        if (ThemeManager.current() == theme) type = details(type, I18n.getText("theme.inUse"));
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
