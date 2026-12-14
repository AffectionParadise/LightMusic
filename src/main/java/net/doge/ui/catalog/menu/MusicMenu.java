package net.doge.ui.catalog.menu;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.i18n.I18n;
import net.doge.library.model.AudioFile;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.base.PopupHost;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.menu.CustomMenuItem;
import net.doge.ui.widget.menu.CustomPopupMenu;
import net.doge.ui.widget.menu.CustomSeparator;
import net.doge.ui.widget.menu.CustomSubMenu;

import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Predicate;

// 本地、网络和播放队列共享分组与可用性判断，各列表继续提供自己的业务操作。
public final class MusicMenu extends CustomPopupMenu {
    public enum Source {LIBRARY, ONLINE, QUEUE}

    public final CustomMenuItem play = item("menu.play"), nextPlay = item("menu.playNext");
    public final CustomMenuItem playMv = item("menu.playMv"), collect = item("menu.addFavorite");
    public final CustomMenuItem download = item("menu.download"), comment = item("menu.comment");
    public final CustomMenuItem sheet = item("menu.sheet"), searchSong = item("menu.searchSong");
    public final CustomMenuItem similarSong = item("menu.similarSong"), relatedPlaylist = item("menu.relatedPlaylist");
    public final CustomMenuItem author = item("menu.author"), album = item("menu.album");
    public final CustomMenuItem recRadio = item("menu.recommendedStations"), relatedMv = item("menu.relatedMv");
    public final CustomMenuItem copyName = item("menu.copyName"), locateFile = item("menu.locateFile");
    public final CustomMenuItem editInfo = item("metadata.dialogTitle"), remove;
    public final CustomMenuItem append = item("detail.append"), details = item("audio.info.menu");
    private final CustomMenuItem summary = new CustomMenuItem();
    private final CustomSubMenu related = new CustomSubMenu(I18n.getText("menu.related"), "discover.relatedTracks");
    private final CustomSubMenu files = new CustomSubMenu(I18n.getText("menu.files"), "action.folder");
    private final CustomPopupMenu background;
    private final Source source;

    public MusicMenu(PopupHost host, Source source) {
        super(host);
        this.source = source;
        background = new CustomPopupMenu(host);
        remove = item(source == Source.QUEUE ? "menu.removeFromQueue" : "menu.remove");
        remove.setDangerous(true);
        summary.setEnabled(false);
        add(summary);
        add(play);
        add(nextPlay);
        if (source != Source.QUEUE) add(append);
        addSeparator();
        add(collect);
        add(download);
        add(comment);
        addSeparator();
        add(playMv);
        add(sheet);
        related.add(author);
        related.add(album);
        related.getPopupMenu().add(new CustomSeparator());
        related.add(similarSong);
        related.add(relatedPlaylist);
        related.add(relatedMv);
        related.add(recRadio);
        add(related);
        add(searchSong);
        addSeparator();
        add(copyName);
        if (source != Source.ONLINE) {
            files.add(locateFile);
            files.add(editInfo);
            add(files);
            addSeparator();
            add(remove);
        }
        addSeparator();
        add(details);
    }

    private static CustomMenuItem item(String key) {
        return new CustomMenuItem(I18n.getText(key));
    }

    // 空白区域不能沿用旧选区，右键落在多选项内则保持批量选择。
    public void open(CustomList<? extends MusicResource> list, MouseEvent event,
                     Predicate<MusicResource> favorite, Predicate<MusicResource> current) {
        if (!list.selectForPopup(event.getPoint())) {
            if (list.getModel().getSize() == 0) return;
            background.removeAll();
            CustomMenuItem all = item("action.all");
            all.setIcon(ThemeIcon.load("action.apply", 17).tint(ThemeManager.target().icon));
            all.addActionListener(e -> {
                int last = list.getModel().getSize() - 1;
                if (last >= 0) list.setSelectionInterval(0, last);
            });
            background.add(all);
            background.show(list, event.getX(), event.getY());
            return;
        }
        List<? extends MusicResource> selected = list.getSelectedValuesList();
        if (selected.isEmpty()) return;
        MusicResource first = selected.get(0);
        boolean single = selected.size() == 1;
        boolean online = single && first instanceof NetMusicInfo;
        boolean local = single && first instanceof AudioFile;
        boolean exists = local && ((AudioFile) first).exists();
        boolean saved = single && favorite.test(first);
        long available = selected.stream().filter(NetMusicInfo.class::isInstance).count();
        summary.setVisible(!single);
        summary.setText(String.format(I18n.getText("list.selected"), selected.size()));
        play.setVisible(single || source != Source.QUEUE);
        play.setText(I18n.getText(single ? "menu.play" : "menu.playSelected"));
        collect.setText(I18n.getText(saved ? "menu.favorited" : "menu.addFavorite"));
        collect.setIcon(ThemeIcon.load(saved ? "action.unfavorite" : "action.favorite", 17).tint(ThemeManager.target().icon));
        download.setVisible(available > 0);
        download.setText(I18n.getText("menu.download") + (!single ? "  " + available : ""));
        comment.setVisible(online);
        sheet.setVisible(online);
        playMv.setVisible(online && ((NetMusicInfo) first).hasMv());
        related.setVisible(online);
        searchSong.setVisible(single);
        copyName.setVisible(single);
        files.setVisible(local);
        files.setEnabled(exists);
        locateFile.setEnabled(exists);
        editInfo.setEnabled(exists);
        append.setIcon(ThemeIcon.load("player.append", 17).tint(ThemeManager.target().icon));
        details.setVisible(single && current.test(first));
        details.setIcon(ThemeIcon.load("media.audioInfo", 17).tint(ThemeManager.target().icon));
        show(list, event.getX(), event.getY());
    }
}
