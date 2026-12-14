package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.infra.image.ImageConstants;
import net.doge.library.model.AudioFile;
import net.doge.playback.MusicPlayer;
import net.doge.ui.catalog.detail.TrackPageModel;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.widget.list.ListLayoutMetrics;
import net.doge.ui.widget.list.MusicColumnLayout;
import net.doge.ui.widget.list.renderer.base.ListCellView;
import net.doge.util.media.DurationUtil;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

import static net.doge.infra.image.ScaleUtil.scale;
import static net.doge.ui.widget.list.ListAction.*;

// 本地、在线和队列共用一套歌曲行及热区
public class MusicListRenderer extends ListCellView {
    private final MusicPlayer player;
    private final TrackArtwork covers = new TrackArtwork();
    private MusicColumnLayout columns;
    private int columnWidth, columnHeight;
    private IntSupplier currentIndex;
    private boolean floatingQueue;
    @lombok.Setter
    private BooleanSupplier loading = () -> false;
    private Predicate<MusicResource> favorite = value -> false;
    private static final ListAction[] ONLINE = {FAVORITE, ListAction.NEXT, DOWNLOAD, MORE};
    private static final ListAction[] LOCAL = {FAVORITE, ListAction.NEXT, LOCATE, MORE};

    public MusicListRenderer(MusicPlayer player) {
        this.player = player;
    }

    // 根据当前行按需读取完整名称，不在滚动时重复创建辅助文本。
    @Override
    public javax.accessibility.AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) accessibleContext = new AccessibleJLabel() {
            @Override
            public String getAccessibleName() {
                if (!(item instanceof MusicResource)) return super.getAccessibleName();
                NetMusicInfo track = item instanceof NetMusicInfo ? (NetMusicInfo) item : null;
                String suffix = item instanceof AudioFile ? TrackBadges.fileFormat((AudioFile) item) : TrackBadges.resolvedFormat(track);
                return details(track == null ? item.toString() : track.toSimpleString(), TrackBadges.description(track), suffix);
            }
        };
        return accessibleContext;
    }

    // 浮窗只展示队列内可直接完成的操作。
    public void setFloatingQueue(boolean floatingQueue) {
        this.floatingQueue = floatingQueue;
    }

    public void setCurrentIndex(IntSupplier index) {
        currentIndex = index;
    }

    public void setFavorite(Predicate<MusicResource> favorite) {
        this.favorite = favorite;
    }

    @Override
    public void artworkChanged(CustomList<?> list, Set<Object> items) {
        covers.invalidate(list, items);
    }

    @Override
    public void modelChanged() {
        covers.modelChanged();
    }

    public void refreshCovers() {
        covers.refresh();
    }

    @Override
    protected int artworkCacheEdge() {
        return MusicColumnLayout.COVER_EDGE;
    }

    @Override
    public ListLayoutMetrics metrics(CustomList<?> list) {
        return ListLayoutMetrics.MUSIC;
    }

    private ListAction quick(boolean net, int count, int slot) {
        if (floatingQueue) return slot == count - 1 ? REMOVE : FAVORITE;
        if (currentIndex != null && count == 4 && slot == 2) return REMOVE;
        if (count < 4 && slot == 0 && count > 1) return FAVORITE;
        if (count == 3 && slot == 1) return ListAction.NEXT;
        return (net ? ONLINE : LOCAL)[4 - count + slot];
    }

    @Override
    public ListAction actionAt(CustomList<?> list, int index, Object value, Point p) {
        MusicColumnLayout c = new MusicColumnLayout(list.getFixedCellWidth(), list.getFixedCellHeight());
        boolean net = value instanceof NetMusicInfo;
        if (c.number.contains(p) || floatingQueue && c.cover.contains(p)) return PLAY;
        for (int i = 0; i < c.slots; i++)
            if (c.button(i).contains(p)) return quick(net, c.slots, i);
        if (floatingQueue) return null;
        if (net) {
            NetMusicInfo song = (NetMusicInfo) value;
            if (song.hasMv() && c.cover.contains(p)) return VIDEO;
            if (song.hasArtist()) {
                if (overText(list, c.artist, p, song.getArtist())) return ARTIST;
                if (c.stacked && c.title.height >= scale(56) && c.title.contains(p) && p.y >= c.title.height / 2) {
                    int left = TrackBadges.detailStart(song, c.title.x, c.title.width);
                    if (overArtist(list, left, p, song.getArtist())) return ARTIST;
                }
            }
            if (song.hasAlbumName() && overText(list, c.album, p, song.getAlbumName())) return ALBUM;
        }
        return null;
    }

    private boolean overArtist(CustomList<?> list, int left, Point point, String artist) {
        return point.x >= left && point.x - left < list.getFontMetrics(Fonts.NORMAL_TINY).stringWidth(artist);
    }

    private boolean overText(CustomList<?> list, Rectangle column, Point point, String value) {
        return column.contains(point) && point.x - column.x < list.getFontMetrics(Fonts.NAVIGATION).stringWidth(value);
    }

    @Override
    protected void paintContent(Graphics2D g) {
        if (!(item instanceof MusicResource)) return;
        if (columns == null || columnWidth != getWidth() || columnHeight != getHeight()) {
            columnWidth = getWidth();
            columnHeight = getHeight();
            columns = new MusicColumnLayout(columnWidth, columnHeight);
        }
        MusicColumnLayout c = columns;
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
            line(g, String.valueOf(owner.getModel() instanceof TrackPageModel
                            ? ((TrackPageModel) owner.getModel()).number(row) : row + 1),
                    c.number.x, y, c.number.width, Fonts.NORMAL_TINY, textColor, .6f, CENTER);

        if (c.cover.width > 0) {
            String icon = net != null && net.hasMv() ? "media.videoTrack" : net != null && net.isProgram() ? "media.podcast" : "media.track";
            // 蓝色默认封面只用于播放界面，缺图的列表行仍使用半透明类型图标。
            BufferedImage playing = active ? player.getMetaMusicInfo().getAlbumImage() : null;
            // 密度变化只改变绘制范围，始终复用标准行的缩略图和圆角蒙版。
            BufferedImage image = covers.get(owner, (MusicResource) item,
                    playing == ImageConstants.DEFAULT_IMG ? null : playing);
            artwork(g, c.cover, image, c.cover.width < scale(20) ? null : icon, false, 1);
            if (c.cover.width >= scale(20) && !floatingQueue && net != null && net.hasMv() && pointer != null && c.cover.contains(pointer)) {
                ink(g, Color.BLACK, .45f);
                g.fillRoundRect(c.cover.x, c.cover.y, c.cover.width, c.cover.height, scale(10), scale(10));
                icon(g, "media.video", 20, (int) c.cover.getCenterX(), y, 1);
            }
        }
        String name = net != null ? net.getName() : file.hasSongName() ? file.getSongName() : file.toString();
        String artist = net != null ? net.getArtist() : file.getArtist();
        String album = net != null ? net.getAlbumName() : file.getAlbum();
        String lyric = net != null && net.hasLyricMatch() ? net.getLyricMatch() : null;
        String detail = details(c.stacked ? artist : null, lyric);
        boolean badges = TrackBadges.source(net) != null || TrackBadges.quality(net) != null
                || TrackBadges.resolvedFormat(net) != null;
        // 行内徽标先淡出，再让第二行浮现，避免在标题移动途中叠字。
        float split = badges || !detail.isEmpty() ? (c.stacked ? 1 : c.expansion) : 0;
        int titleX = c.title.x, detailX = c.title.x;
        int right = c.title.x + c.title.width;
        float detailAlpha = Math.max(0, split * 2 - 1);
        if (split < 1) {
            float inline = Math.max(0, 1 - split * 3);
            ink(g, textColor, inline);
            int end = TrackBadges.paint(inline > 0 ? g : null, net, file, titleX, y,
                    Math.min(c.title.width * 2 / 5, c.title.width - scale(48)));
            titleX = split == 0 ? end : titleX + Math.round((end - titleX) * (1 - c.coverProgress));
        }
        if (detailAlpha > 0) {
            ink(g, textColor, detailAlpha);
            detailX = TrackBadges.paint(g, net, file, detailX, y + scale(11), c.title.width);
        }
        if (active) {
            ink(g, iconColor == null ? textColor : iconColor, .95f);
            g.fillRoundRect(scale(2), y - scale(12), scale(3), scale(24), scale(3), scale(3));
        }
        line(g, name, titleX, y - Math.round(scale(11) * split), right - titleX, Fonts.NORMAL,
                active ? ThemeManager.colors().playing : textColor, 1, LEFT);
        if (detailAlpha > 0 && right > detailX) {
            boolean hot = !floatingQueue && c.stacked && net != null && net.hasArtist() && pointer != null && pointer.y >= y
                    && pointer.x < right && overArtist(owner, detailX, pointer, artist);
            text(g, detail, detailX, y + scale(11), right - detailX, Fonts.NORMAL_TINY, detailAlpha * (hot ? 1 : .72f));
        }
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
