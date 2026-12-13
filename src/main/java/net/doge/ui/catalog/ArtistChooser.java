package net.doge.ui.catalog;

import net.doge.catalog.model.ArtistCredits;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.base.PopupHost;
import net.doge.ui.widget.menu.CustomMenuItem;
import net.doge.ui.widget.menu.CustomPopupMenu;
import net.doge.util.core.text.StringUtil;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

// 单人直接进入详情，多人由列表、播放卡片和右键菜单共用同一选择器。
public final class ArtistChooser {
    public static void choose(Component anchor, String names, String ids, boolean user, Consumer<ArtistCredits> select) {
        List<ArtistCredits> entries = new ArtistCredits(names, ids).entries();
        if (entries.isEmpty()) return;
        if (entries.size() == 1) {
            ArtistCredits artist = entries.get(0);
            if (ArtistCredits.validId(artist.ids) || !artist.names.isEmpty()) select.accept(artist);
            return;
        }
        if (!anchor.isShowing()) return;
        Window window = SwingUtilities.getWindowAncestor(anchor);
        PopupHost host = window instanceof PopupHost ? (PopupHost) window : null;
        CustomPopupMenu menu = menu(host, entries, user, select);
        Point point = anchor.getMousePosition();
        if (point == null) point = new Point(anchor.getWidth() / 2, anchor.getHeight() / 2);
        menu.show(anchor, point.x, point.y);
    }

    // 绑定本次选择的署名，异步请求完成前列表切换也不会改变目标。
    static CustomPopupMenu menu(PopupHost host, List<ArtistCredits> entries, boolean user, Consumer<ArtistCredits> select) {
        CustomPopupMenu menu = new CustomPopupMenu(host);
        for (ArtistCredits artist : entries) {
            String label = artist.names.isEmpty() ? artist.ids : artist.names;
            CustomMenuItem item = new CustomMenuItem(SwingText.renderFontFallback(StringUtil.shorten(label, 42)));
            item.setIcon(ThemeIcon.load(user ? "media.user" : "media.artist", 16).tint(ThemeManager.target().icon));
            item.getAccessibleContext().setAccessibleName(label);
            item.addActionListener(e -> select.accept(artist));
            menu.add(item);
        }
        return menu;
    }
}
