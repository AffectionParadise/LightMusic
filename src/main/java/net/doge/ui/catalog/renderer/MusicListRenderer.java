package net.doge.ui.catalog.renderer;

import net.doge.ui.theme.ThemeManager;
import net.doge.playback.AudioQuality;
import net.doge.ui.typography.Fonts;
import net.doge.catalog.source.NetResourceSource;
import net.doge.playback.MusicPlayer;
import net.doge.library.model.AudioFile;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.ui.widget.list.*;
import net.doge.ui.widget.list.renderer.base.ListCellView;
import net.doge.util.media.DurationUtil;

import java.awt.*;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

import static net.doge.ui.widget.list.ListAction.*;
import static net.doge.infra.image.ScaleUtil.scale;

// 本地、在线和队列共用一套歌曲行及热区
public class MusicListRenderer extends ListCellView {
    private final MusicPlayer player;
    private final TrackArtwork covers = new TrackArtwork();
    private IntSupplier currentIndex;
    @lombok.Setter
    private BooleanSupplier loading = () -> false;
    private Predicate<MusicResource> favorite = value -> false;
    private static final ListAction[] ONLINE = {FAVORITE, ListAction.NEXT, DOWNLOAD, MORE};
    private static final ListAction[] LOCAL = {FAVORITE, ListAction.NEXT, LOCATE, MORE};

    public MusicListRenderer(MusicPlayer player) {
        this.player = player;
    }

    public void setCurrentIndex(IntSupplier index) {
        currentIndex = index;
    }

    public void setFavorite(Predicate<MusicResource> favorite) {
        this.favorite = favorite;
    }

    public void refreshCovers() {
        covers.refresh();
    }

    @Override
    public ListLayoutMetrics metrics(CustomList<?> list) {
        return ListLayoutMetrics.MUSIC;
    }

    private ListAction quick(boolean net, int count, int slot) {
        if (currentIndex != null && count == 4 && slot == 2) return REMOVE;
        if (count < 4 && slot == 0 && count > 1) return FAVORITE;
        if (count == 3 && slot == 1) return ListAction.NEXT;
        return (net ? ONLINE : LOCAL)[4 - count + slot];
    }

    @Override
    public ListAction actionAt(CustomList<?> list, int index, Object value, Point p) {
        MusicColumnLayout c = new MusicColumnLayout(list.getFixedCellWidth(), list.getFixedCellHeight());
        boolean net = value instanceof NetMusicInfo;
        if (c.number.contains(p)) return PLAY;
        for (int i = 0; i < c.slots; i++)
            if (c.button(i).contains(p)) return quick(net, c.slots, i);
        if (net) {
            NetMusicInfo song = (NetMusicInfo) value;
            if (song.hasMv() && c.cover.contains(p)) return VIDEO;
            if (song.hasArtist() && overText(list, c.artist, p, song.getArtist())) return ARTIST;
            if (song.hasAlbumName() && overText(list, c.album, p, song.getAlbumName())) return ALBUM;
        }
        return null;
    }

    private boolean overText(CustomList<?> list, Rectangle column, Point point, String value) {
        return column.contains(point) && point.x - column.x < list.getFontMetrics(Fonts.NAVIGATION).stringWidth(value);
    }

    @Override
    protected void paintContent(Graphics2D g) {
        if (!(item instanceof MusicResource)) return;
        MusicColumnLayout c = new MusicColumnLayout(getWidth(), getHeight());
        NetMusicInfo net = item instanceof NetMusicInfo ? (NetMusicInfo) item : null;
        AudioFile file = net == null ? (AudioFile) item : null;
        boolean active = currentIndex == null ? player.loadedMusicResource((MusicResource) item)
                : row == currentIndex.getAsInt() && player.loadedMusicResource();
        int y = getHeight() / 2;
        if (hover > .15f || active) {
            String symbol = active && loading.getAsBoolean() ? "status.loading"
                    : active && player.isPlaying() ? hover > .15f ? "player.pause" : "player.spectrum"
                    : active && player.isPaused() && hover <= .15f ? "player.pause" : "player.play";
            button(g, c.number, symbol, 1);
        } else
            line(g, String.valueOf(row + 1), c.number.x, y, c.number.width, Fonts.NORMAL_TINY, textColor, .6f, CENTER);

        if (c.cover.width > 0) {
            String icon = net != null && net.hasMv() ? "media.videoTrack" : net != null && net.isProgram() ? "media.podcast" : "media.track";
            java.awt.image.BufferedImage image = active ? player.getMetaMusicInfo().getAlbumImage() : null;
            if (image == null && net != null) image = covers.get(owner, row, net);
            artwork(g, c.cover, image, icon, false, 1);
            if (net != null && net.hasMv() && pointer != null && c.cover.contains(pointer)) {
                ink(g, Color.BLACK, .45f);
                g.fillRoundRect(c.cover.x, c.cover.y, c.cover.width, c.cover.height, scale(10), scale(10));
                icon(g, "media.video", 20, (int) c.cover.getCenterX(), y, 1);
            }
        }
        String name = net != null ? net.getName() : file.hasSongName() ? file.getSongName() : file.toString();
        String artist = net != null ? net.getArtist() : file.getArtist();
        String album = net != null ? net.getAlbumName() : file.getAlbum();
        String meta = net != null ? NetResourceSource.NAMES[net.getSource()]
                + (net.hasQualityType() ? "  " + AudioQuality.QT_NAMES[net.getQualityType()] : "") : file.getFormat();
        String lyric = net != null && net.hasLyricMatch() ? net.getLyricMatch() : null;
        String detail = c.stacked ? details(artist, lyric != null ? lyric : meta) : lyric != null ? lyric : meta;
        boolean two = getHeight() >= scale(56) && detail != null && !detail.isEmpty();
        if (active) {
            ink(g, iconColor == null ? textColor : iconColor, .95f);
            g.fillRoundRect(scale(2), y - scale(12), scale(3), scale(24), scale(3), scale(3));
        }
        line(g, name, c.title.x, two ? y - scale(10) : y, c.title.width, Fonts.NORMAL,
                active ? ThemeManager.colors().playing : textColor, 1, LEFT);
        if (two) text(g, detail, c.title.x, y + scale(11), c.title.width, Fonts.NORMAL_TINY, .68f);
        text(g, artist, c.artist.x, y, c.artist.width, Fonts.NAVIGATION, hot(c.artist, artist) ? 1 : .8f);
        text(g, album, c.album.x, y, c.album.width, Fonts.NAVIGATION, hot(c.album, album) ? 1 : .7f);
        double duration = net != null ? net.getDuration() : file.getDuration();
        line(g, duration > 0 ? DurationUtil.format(duration) : "--:--", c.duration.x, y, c.duration.width,
                Fonts.NORMAL_TINY, textColor, .74f, RIGHT);
        if (hover <= 0) return;
        for (int i = 0; i < c.slots; i++) {
            ListAction action = quick(net != null, c.slots, i);
            String key = action == FAVORITE ? favorite.test((MusicResource) item) ? "action.favorited" : "action.favorite"
                    : action == ListAction.NEXT ? "player.playNext" : action == DOWNLOAD ? "action.download"
                    : action == REMOVE ? "action.remove" : action == LOCATE ? "action.locateFile" : "player.more";
            button(g, c.button(i), key, hover);
        }
    }

    private boolean hot(Rectangle box, String value) {
        return item instanceof NetMusicInfo && pointer != null && value != null && overText(owner, box, pointer, value);
    }
}
