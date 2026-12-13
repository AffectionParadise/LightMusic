package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetCommentInfo;
import net.doge.i18n.I18n;
import net.doge.ui.catalog.CatalogText;
import net.doge.ui.catalog.renderer.CommentListModel.Body;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.widget.list.ListLayoutMetrics;
import net.doge.ui.widget.list.renderer.base.ListCellView;

import java.awt.*;
import java.awt.font.TextLayout;

import static net.doge.infra.image.ScaleUtil.scale;
import static net.doge.ui.catalog.renderer.CommentListModel.Body.STEP;
import static net.doge.ui.catalog.renderer.CommentListModel.start;

// 评论独立测量自然行高，收起时最多展示五行正文
public class NetCommentListRenderer extends ListCellView {
    private static final int TEXT_TOP = scale(36);

    @Override
    public ListLayoutMetrics metrics(CustomList<?> list) {
        return ListLayoutMetrics.COMMENT;
    }

    @Override
    public Dimension getPreferredSize() {
        if (!(item instanceof NetCommentInfo)) return new Dimension(0, scale(80));
        Body b = ((CommentListModel) owner.getModel()).body(owner, row);
        return new Dimension(owner.getFixedCellWidth(), scale(48) + b.height + (b.longText() ? STEP : 0));
    }

    @Override
    public ListAction actionAt(CustomList<?> list, int index, Object value, Point point) {
        NetCommentInfo info = (NetCommentInfo) value;
        Body b = ((CommentListModel) list.getModel()).body(list, index);
        return b.longText() && new Rectangle(start(info), TEXT_TOP + b.height, scale(96), STEP).contains(point)
                ? ListAction.EXPAND : null;
    }

    @Override
    public void expand(CustomList<?> list, int index) {
        ((CommentListModel) list.getModel()).toggle(list, index);
    }

    @Override
    protected void paintContent(Graphics2D g) {
        NetCommentInfo info = (NetCommentInfo) item;
        Body b = ((CommentListModel) owner.getModel()).body(owner, row);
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
        // 只绘制视口内的正文。最后一行随高度逐像素露出，始终给展开按钮留出空间。
        Graphics2D body = (Graphics2D) g.create(x, TEXT_TOP, b.width, b.height);
        try {
            ink(body, textColor, .9f);
            Rectangle clip = body.getClipBounds();
            int first = Math.max(0, clip.y / STEP);
            int end = Math.min(b.height, clip.y + clip.height);
            for (int i = first; i * STEP < end; i++) {
                TextLayout line = b.line(i);
                line.draw(body, 0, i * STEP + (STEP + line.getAscent() - line.getDescent()) / 2);
            }
        } finally {
            body.dispose();
        }
        if (b.longText()) {
            int y = TEXT_TOP + b.height + STEP / 2;
            text(g, I18n.getText(b.expanded ? "list.collapse" : "list.expand"), x, y, scale(96), Fonts.NORMAL_TINY,
                    pointer != null && actionAt(owner, row, info, pointer) != null ? 1 : .72f);
        }
    }
}
