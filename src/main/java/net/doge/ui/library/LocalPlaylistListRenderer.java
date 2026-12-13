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
        int countWidth = tracks > 0 ? scale(56) : 0;
        text(g, playlist.getName(), scale(44), y, x - scale(56) - countWidth, Fonts.NORMAL, 1);
        if (tracks > 0)
            line(g, Integer.toString(tracks), x - scale(64), y, scale(50), Fonts.NORMAL_TINY, textColor, .7f, RIGHT);
        g.setComposite(AlphaComposite.SrcOver.derive(getExtendedOpacity()));
        toggle.paintProgress(this, g, x, y - toggle.getIconHeight() / 2, owner.toggleProgress(row, entry.isSelected()));
    }
}
