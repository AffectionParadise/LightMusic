package net.doge.ui.library;

import net.doge.library.model.LocalPlaylist;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.checkbox.AnimatedCheckBoxIcon;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListLayoutMetrics;
import net.doge.ui.widget.list.entity.ChoosableListItem;
import net.doge.ui.widget.list.renderer.base.ListCellView;

import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 收藏目标的勾选状态独立于键盘焦点和列表选择
public class LocalPlaylistListRenderer extends ListCellView {
    private final AnimatedCheckBoxIcon toggle = new AnimatedCheckBoxIcon();

    @Override
    public ListLayoutMetrics metrics(CustomList<?> list) {
        return ListLayoutMetrics.PLAYLIST;
    }

    @Override
    protected void paintContent(Graphics2D g) {
        ChoosableListItem<?> entry = (ChoosableListItem<?>) item;
        LocalPlaylist playlist = (LocalPlaylist) entry.getItem();
        int y = getHeight() / 2, x = getWidth() - scale(12) - toggle.getIconWidth();
        icon(g, "media.playlist", 20, scale(23), y, .86f);
        int tracks = playlist.getTracks().size();
        String count = tracks > 0 ? Integer.toString(tracks) : "";
        int countWidth = g.getFontMetrics(Fonts.NORMAL_TINY).stringWidth(count);
        int end = x - scale(12) - countWidth;
        text(g, playlist.getName(), scale(44), y, Math.max(0, end - scale(tracks > 0 ? 54 : 44)), Fonts.NORMAL, 1);
        if (tracks > 0)
            line(g, count, end, y, countWidth, Fonts.NORMAL_TINY, textColor, .7f, RIGHT);
        g.setComposite(AlphaComposite.SrcOver.derive(getExtendedOpacity()));
        toggle.paintProgress(this, g, x, y - toggle.getIconHeight() / 2, owner.toggleProgress(row, entry.isSelected()));
    }
}
