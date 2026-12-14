package net.doge.ui.widget.list.renderer.base;

import net.doge.ui.core.animation.CoverMotion;
import net.doge.catalog.model.*;
import net.doge.catalog.model.base.NetResource;
import net.doge.ui.catalog.CatalogText;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.widget.list.ListLayoutMetrics;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.function.Predicate;

import static net.doge.infra.image.ScaleUtil.scale;

// 推荐、收藏和搜索共用的封面模板，子类只负责提供已有元数据
public abstract class CoverListCellRenderer extends ListCellView {
    private Predicate<NetResource> favorite = value -> false;

    public void setFavorite(Predicate<NetResource> test) {
        favorite = test;
    }

    public static final class Card {
        final BufferedImage thumb, original;
        final String placeholder, title, plays;
        private final String[] fields;
        String titleIcon;

        public Card(BufferedImage image, String placeholder, String title, String... fields) {
            this(image, placeholder, title, null, fields);
        }

        public Card(BufferedImage image, String placeholder, String title, Long playCount, String... fields) {
            this(image, null, placeholder, title, playCount, fields);
        }

        // 同时提供原图和缩略图的资源在绘制阶段决定采样来源。
        public static Card withArtwork(BufferedImage thumb, BufferedImage original, String placeholder, String title, String... fields) {
            return new Card(thumb, original, placeholder, title, null, fields);
        }

        public static Card withArtwork(BufferedImage thumb, BufferedImage original, String placeholder, String title, Long playCount, String... fields) {
            return new Card(thumb, original, placeholder, title, playCount, fields);
        }

        private Card(BufferedImage thumb, BufferedImage original, String placeholder, String title, Long playCount, String... fields) {
            this.thumb = thumb;
            this.original = original;
            this.placeholder = placeholder;
            this.title = title;
            this.plays = playCount == null ? "" : CatalogText.number(playCount);
            this.fields = fields;
        }

        // 推荐和收藏会复用其他渲染器的卡片，因此在最终绘制时按物理像素挑选封面。
        BufferedImage bestArtwork(int pixels) {
            if (thumb == null) return original;
            int size = Math.min(thumb.getWidth(), thumb.getHeight());
            if (size >= pixels || original == null) return thumb;
            return Math.min(original.getWidth(), original.getHeight()) > size ? original : thumb;
        }

        // 可选标识跟随标题，保留统计字段的完整行宽。
        public Card withTitleIcon(String key) {
            titleIcon = key;
            return this;
        }

        // 按实际字宽逐项装入当前行，跳过缺失字段，超长单项交由文本渲染器截断。
        String[] rows(FontMetrics metrics, int width, int limit) {
            String[] rows = new String[limit];
            String separator = "  ·  ";
            int gap = metrics.stringWidth(separator);
            int index = 0, used = 0;
            for (String field : fields) {
                if (field == null || field.trim().isEmpty()) continue;
                int size = metrics.stringWidth(field);
                if (rows[index] != null && used + gap + size > width) {
                    if (++index == limit) break;
                }
                if (rows[index] == null) {
                    rows[index] = field;
                    used = size;
                } else {
                    rows[index] += separator + field;
                    used += gap + size;
                }
            }
            return rows;
        }
    }

    protected abstract Card describe(Object value);

    @Override
    public ListLayoutMetrics metrics(CustomList<?> list) {
        Object first = list.getModel().getSize() == 0 ? null : list.getModel().getElementAt(0);
        if (first instanceof NetMvInfo) return ListLayoutMetrics.VIDEO;
        if (first instanceof NetRankInfo) return ListLayoutMetrics.RANK;
        if (first instanceof NetSheetInfo) return ListLayoutMetrics.SHEET;
        return ListLayoutMetrics.COVER;
    }

    private Rectangle artBounds(int width, ListLayoutMetrics type) {
        if (type == ListLayoutMetrics.SHEET || type == ListLayoutMetrics.RANK)
            return new Rectangle(scale(12), scale(12), scale(type == ListLayoutMetrics.SHEET ? 72 : 96), scale(96));
        boolean wide = type == ListLayoutMetrics.VIDEO || type == ListLayoutMetrics.THEME;
        int art = Math.max(1, Math.min(width - scale(16), scale(wide ? 256 : 184)));
        return new Rectangle((width - art) / 2, scale(8), art, wide ? art * 9 / 16 : art);
    }

    // 圆形头像的按钮沿对角线内收，点击、悬停和绘制共用同一组坐标。
    // 获取当前封面在列表中的实际绘制区域，供进入详情时复用。
    public Rectangle artworkBounds(CustomList<?> list, Rectangle cell) {
        Rectangle art = artBounds(cell.width, metrics(list));
        art.translate(cell.x, cell.y);
        return art;
    }

    private Rectangle control(Rectangle art, Object value, boolean open) {
        boolean round = value instanceof NetArtistInfo || value instanceof NetUserInfo;
        int size = Math.min(scale(32), Math.min(art.width, art.height / 2));
        int inset = round ? (int) Math.ceil((art.width - size) * .15) + scale(3) : scale(6);
        inset = Math.max(0, Math.min(inset, Math.min(art.width - size, art.height / 2 - size)));
        return new Rectangle(art.x + art.width - inset - size, open ? art.y + art.height - inset - size : art.y + inset, size, size);
    }

    private ListAction primary(CustomList<?> list, Object value) {
        if (value instanceof NetAlbumInfo && ((NetAlbumInfo) value).isPhoto()) return ListAction.PLAY;
        return list.supports(ListAction.PLAY_ALL) && !(value instanceof NetMvInfo) ? ListAction.PLAY_ALL : ListAction.PLAY;
    }

    @Override
    public ListAction actionAt(CustomList<?> list, int index, Object value, Point p) {
        Rectangle art = artBounds(list.getFixedCellWidth(), metrics(list));
        if (list.supports(ListAction.PLAY) && control(art, value, true).contains(p)) return primary(list, value);
        if (list.supports(ListAction.FAVORITE) && control(art, value, false).contains(p)) return ListAction.FAVORITE;
        return null;
    }

    @Override
    protected void paintContent(Graphics2D g) {
        ListLayoutMetrics type = metrics(owner);
        Rectangle art = artBounds(getWidth(), type);
        int artworkPixels = (int) Math.ceil(Math.min(art.width, art.height) * Math.max(1, g.getTransform().getScaleX()));
        Card data = describe(item);
        if (data == null) return;
        BufferedImage image = data.bestArtwork(artworkPixels);
        if (image == null) ArtworkQueue.prioritize(item);
        boolean horizontal = type == ListLayoutMetrics.RANK || type == ListLayoutMetrics.SHEET;
        boolean round = item instanceof NetArtistInfo || item instanceof NetUserInfo;
        boolean moving = CoverMotion.hidden(owner, item);
        if (!moving)
            artwork(g, art, image, data.placeholder, round, CustomList.skipAnimations() ? 1 : 1 + .035f * hover);
        // 遮罩覆盖整个可见封面，圆形头像与圆角封面使用各自的轮廓。
        if (!moving && hover > 0 && (owner.supports(ListAction.PLAY) || owner.supports(ListAction.FAVORITE))) {
            int arc = round ? art.width : Math.min(scale(20), art.height / 3);
            ink(g, Color.BLACK, .16f * hover);
            g.fillRoundRect(art.x, art.y, art.width, art.height, arc, arc);
        }
        int x = horizontal ? art.x + art.width + scale(14) : art.x;
        int w = horizontal ? getWidth() - x - scale(12) : art.width;
        int y = horizontal ? scale(27) : art.y + art.height + scale(18);
        int align = round ? CENTER : LEFT;
        line(g, data.title, x, y, w, Fonts.NAVIGATION, textColor, 1, align, data.titleIcon);
        String[] rows = data.rows(g.getFontMetrics(Fonts.NORMAL_TINY), w, horizontal ? 3 : 2);
        for (int i = 0; i < rows.length && rows[i] != null; i++)
            line(g, rows[i], x, y + scale(22 + 20 * i), w, Fonts.NORMAL_TINY, textColor, i == 0 ? .78f : .64f, align);
        if (moving) return;
        if (!data.plays.isEmpty()) paintPlays(g, art, data.plays);
        if (hover > 0) {
            if (owner.supports(ListAction.PLAY))
                overlay(g, control(art, item, true), item instanceof NetMvInfo || primary(owner, item) == ListAction.PLAY_ALL ? "player.play" : "action.open");
            if (owner.supports(ListAction.FAVORITE) && item instanceof NetResource)
                overlay(g, control(art, item, false), favorite.test((NetResource) item) ? "action.favorited" : "action.favorite");
        }
        decorate(g, art);
    }

    // 左上角的播放量避开底部播放按钮，小封面悬停时为右上角收藏按钮让位。
    private void paintPlays(Graphics2D g, Rectangle art, String plays) {
        Font font = Fonts.NORMAL_TINY.deriveFont(Font.BOLD, (float) scale(11));
        int pad = scale(6), size = scale(12), gap = scale(3), height = scale(21);
        int width = Math.min(art.width - 2 * pad, 2 * pad + size + gap + g.getFontMetrics(font).stringWidth(plays));
        if (width < 2 * pad + size + gap + scale(7) || art.height < height + 2 * pad) return;
        int x = art.x + pad, y = art.y + pad;
        float alpha = owner.supports(ListAction.FAVORITE) && x + width > control(art, item, false).x ? 1f - hover : 1f;
        if (alpha <= 0) return;
        ink(g, Color.BLACK, .62f * alpha);
        g.fillRoundRect(x, y, width, height, height, height);
        icon(g, "player.play", 12, x + pad + size / 2, y + height / 2, alpha, Color.WHITE);
        line(g, plays, x + pad + size + gap, y + height / 2, width - 2 * pad - size - gap,
                font, Color.WHITE, alpha, LEFT);
    }

    protected void decorate(Graphics2D g, Rectangle art) {
    }

    private void overlay(Graphics2D g, Rectangle bounds, String key) {
        boolean hot = pointer != null && bounds.contains(pointer);
        Color tint = iconColor == null ? textColor : iconColor;
        Color base = tint.getRed() + tint.getGreen() + tint.getBlue() > 382 ? Color.BLACK : Color.WHITE;
        // 整个圆形按钮统一高亮，避免方形悬停层与圆形底色互相截切。
        ink(g, base, (hot ? .94f : .68f) * hover);
        g.fillOval(bounds.x, bounds.y, bounds.width, bounds.height);
        icon(g, key, hot ? 19 : 17, (int) bounds.getCenterX(), (int) bounds.getCenterY(), (hot ? 1f : .85f) * hover);
    }
}
