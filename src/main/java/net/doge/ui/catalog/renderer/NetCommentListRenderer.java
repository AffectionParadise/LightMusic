package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetCommentInfo;
import net.doge.i18n.I18n;
import net.doge.ui.catalog.CatalogText;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.widget.list.ListLayoutMetrics;
import net.doge.ui.widget.list.renderer.base.ListCellView;
import net.doge.ui.widget.list.renderer.base.ListText;

import javax.swing.*;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextLayout;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;

import static net.doge.infra.image.ScaleUtil.scale;

// 评论独立测量自然行高，收起时最多展示五行正文
public class NetCommentListRenderer extends ListCellView {
    // 头像回调会改变评论对象的 hashCode，按实例缓存可保留展开状态
    private final Map<NetCommentInfo, Body> bodies = new IdentityHashMap<>();
    private final int step = scale(23);

    @Override
    public ListLayoutMetrics metrics(CustomList<?> list) {
        return ListLayoutMetrics.COMMENT;
    }

    private int start(NetCommentInfo info) {
        return scale(info.isSub() ? 98 : 64);
    }

    @Override
    public void modelChanged() {
        bodies.clear();
    }

    private Body body(CustomList<?> list, NetCommentInfo info) {
        int width = Math.max(scale(24), list.getFixedCellWidth() - start(info) - scale(18));
        Body body = bodies.computeIfAbsent(info, key -> new Body());
        if (width == body.width && info.getContent() == body.content && body.font == Fonts.NAVIGATION) return body;
        body.font = Fonts.NAVIGATION;
        body.width = width;
        body.content = info.getContent();
        body.lines.clear();
        FontRenderContext context = list.getFontMetrics(Fonts.NAVIGATION).getFontRenderContext();
        String source = body.content == null ? "" : body.content;
        for (String paragraph : source.split("\\r\\n|[\\r\\n]", -1)) {
            if (paragraph.isEmpty()) paragraph = " ";
            LineBreakMeasurer measurer = new LineBreakMeasurer(ListText.attributed(paragraph, Fonts.NAVIGATION).getIterator(), context);
            while (measurer.getPosition() < paragraph.length()) body.lines.add(measurer.nextLayout(width));
        }
        return body;
    }

    @Override
    public Dimension getPreferredSize() {
        if (!(item instanceof NetCommentInfo)) return new Dimension(0, scale(80));
        Body b = body(owner, (NetCommentInfo) item);
        return new Dimension(owner.getFixedCellWidth(), scale(48) + step * (b.count() + (b.longText() ? 1 : 0)));
    }

    @Override
    public ListAction actionAt(CustomList<?> list, int index, Object value, Point point) {
        NetCommentInfo info = (NetCommentInfo) value;
        Body b = body(list, info);
        int y = scale(36) + b.count() * step;
        return b.longText() && new Rectangle(start(info), y, scale(96), step).contains(point) ? ListAction.EXPAND : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void expand(CustomList<?> list, int index) {
        DefaultListModel<NetCommentInfo> model = (DefaultListModel<NetCommentInfo>) list.getModel();
        NetCommentInfo info = model.get(index);
        Body body = body(list, info);
        body.expanded = !body.expanded;
        model.set(index, info);
    }

    @Override
    protected void paintContent(Graphics2D g) {
        NetCommentInfo info = (NetCommentInfo) item;
        Body b = body(owner, info);
        int x = start(info), size = scale(info.isSub() ? 30 : 40);
        artwork(g, new Rectangle(x - size - scale(12), scale(12), size, size), info.getProfile(), "status.avatar", true, 1);
        int right = getWidth() - scale(16), likes = info.hasLikedCount() && info.getLikedCount() > 0 ? scale(88) : 0;
        int usable = Math.max(0, right - x - likes);
        int nameWidth = Math.min(usable / 2, g.getFontMetrics(Fonts.NAVIGATION).stringWidth(info.getUsername() == null ? "" : info.getUsername()) + scale(6));
        text(g, info.getUsername(), x, scale(22), nameWidth, Fonts.NAVIGATION, 1);
        String meta = details(info.getTime(), info.getLocation(), info.hasScore() && info.getScore() > 0 ? I18n.getText("list.rating") + " " + info.getScore() : "");
        text(g, meta, x + nameWidth + scale(8), scale(22), usable - nameWidth - scale(8), Fonts.NORMAL_TINY, .6f);
        if (likes > 0) {
            icon(g, "action.favorite", 15, right - likes + scale(10), scale(22), .74f);
            text(g, CatalogText.number(info.getLikedCount()), right - likes + scale(23), scale(22), likes - scale(23), Fonts.NORMAL_TINY, .74f);
        }
        ink(g, textColor, .9f);
        for (int i = 0; i < b.count(); i++) {
            TextLayout line = b.lines.get(i);
            line.draw(g, x, scale(36) + i * step + (step + line.getAscent() - line.getDescent()) / 2);
        }
        if (b.longText()) {
            int y = scale(36) + b.count() * step + step / 2;
            text(g, I18n.getText(b.expanded ? "list.collapse" : "list.expand"), x, y, scale(96), Fonts.NORMAL_TINY,
                    pointer != null && actionAt(owner, row, info, pointer) != null ? 1 : .72f);
        }
    }

    private static final class Body {
        final ArrayList<TextLayout> lines = new ArrayList<>();
        int width;
        Font font;
        boolean expanded;
        String content;

        int count() {
            return expanded ? lines.size() : Math.min(5, lines.size());
        }

        boolean longText() {
            return lines.size() > 5;
        }
    }
}
