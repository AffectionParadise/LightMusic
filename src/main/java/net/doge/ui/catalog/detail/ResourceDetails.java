package net.doge.ui.catalog.detail;

import net.doge.catalog.model.*;
import net.doge.catalog.model.base.NetResource;
import net.doge.catalog.source.NetResourceSource;

import java.awt.image.BufferedImage;
import java.util.function.Supplier;

import static net.doge.ui.catalog.CatalogText.count;

// 六类实体共用的展示数据。保留原文供复制，格式化只发生在视图中。
final class ResourceDetails {
    final NetResource resource;
    final String type, icon, name, byline, tags, description, imageUrl;
    final Supplier<String> statistics;
    final Supplier<BufferedImage> cover;
    final Supplier<BufferedImage> thumb;

    private ResourceDetails(NetResource resource, String type, String icon, String name, String byline,
                            String tags, String description, String imageUrl, Supplier<String> statistics,
                            Supplier<BufferedImage> cover, Supplier<BufferedImage> thumb) {
        this.resource = resource;
        this.type = type;
        this.icon = icon;
        this.name = clean(name);
        this.byline = clean(byline);
        this.tags = clean(tags);
        this.description = clean(description);
        this.imageUrl = clean(imageUrl);
        this.statistics = statistics;
        this.cover = cover;
        this.thumb = thumb;
    }

    static ResourceDetails from(NetResource item) {
        if (item instanceof NetPlaylistInfo) {
            NetPlaylistInfo p = (NetPlaylistInfo) item;
            return new ResourceDetails(p, "navigation.playlist", "media.playlist", p.getName(), p.getCreator(), p.getTag(), p.getDescription(),
                    p.hasCoverImgUrl() ? p.getCoverImgUrl() : p.getCoverImgThumbUrl(),
                    () -> join(count(p.getTrackCount(), "list.unit.tracks"), count(p.getPlayCount(), "list.unit.plays")),
                    p::getCoverImg, p::getCoverImgThumb);
        }
        if (item instanceof NetAlbumInfo) {
            NetAlbumInfo a = (NetAlbumInfo) item;
            return new ResourceDetails(a, "navigation.album", "media.album", a.getName(), a.getArtist(), "", a.getDescription(),
                    a.hasCoverImgUrl() ? a.getCoverImgUrl() : a.getCoverImgThumbUrl(),
                    () -> join(count(a.getSongNum(), a.isPhoto() ? "list.unit.images" : "list.unit.tracks"), a.getPublishTime()),
                    a::getCoverImg, a::getCoverImgThumb);
        }
        if (item instanceof NetArtistInfo) {
            NetArtistInfo a = (NetArtistInfo) item;
            return new ResourceDetails(a, "navigation.artist", "media.artist", a.getName(), "", profile(a::getTag), a.getDescription(),
                    a.hasCoverImgUrl() ? a.getCoverImgUrl() : a.getCoverImgThumbUrl(),
                    () -> join(count(a.getSongNum(), a.fromME() ? "list.unit.stations" : "list.unit.tracks"), count(a.getAlbumNum(), "list.unit.albums"), count(a.getMvNum(), "list.unit.mv")),
                    a::getCoverImg, a::getCoverImgThumb);
        }
        if (item instanceof NetRadioInfo) {
            NetRadioInfo r = (NetRadioInfo) item;
            return new ResourceDetails(r, "navigation.radio", "media.radio", r.getName(), join(r.getDj(), r.getCategory()), r.getTag(), r.getDescription(),
                    r.hasCoverImgUrl() ? r.getCoverImgUrl() : r.getCoverImgThumbUrl(),
                    () -> join(count(r.getTrackCount(), "list.unit.episodes"), count(r.getPlayCount(), "list.unit.plays")),
                    r::getCoverImg, r::getCoverImgThumb);
        }
        if (item instanceof NetRankInfo) {
            NetRankInfo r = (NetRankInfo) item;
            return new ResourceDetails(r, "navigation.charts", "media.chart", r.getName(), r.getUpdateFre(), "", r.getDescription(), r.getCoverImgUrl(),
                    () -> join(count(r.getPlayCount(), "list.unit.plays"), r.getUpdateTime()),
                    r::getCoverImg, r::getCoverImgThumb);
        }
        if (item instanceof NetUserInfo) {
            NetUserInfo u = (NetUserInfo) item;
            return new ResourceDetails(u, "navigation.user", "media.user", u.getName(), "", profile(u::getTag), u.getSign(),
                    u.hasAvatarUrl() ? u.getAvatarUrl() : u.getAvatarThumbUrl(),
                    () -> join(count(u.getPlaylistCount(), "list.unit.playlists"), count(u.getFan(), "list.unit.followers")),
                    u::getAvatar, u::getAvatarThumb);
        }
        throw new IllegalArgumentException("Unsupported detail type: " + item.getClass());
    }

    String source() {
        int i = resource.getSource();
        return i >= 0 && i < NetResourceSource.ALL ? NetResourceSource.NAMES[i] : "";
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    // 个别音源会返回不完整的生日字段，保留其余可用信息。
    private static String profile(Supplier<String> summary) {
        try {
            return summary.get();
        } catch (IllegalArgumentException | IndexOutOfBoundsException malformed) {
            return "";
        }
    }

    private static String join(String... values) {
        java.util.StringJoiner result = new java.util.StringJoiner("  ·  ");
        for (String value : values) if (!clean(value).isEmpty()) result.add(value.trim());
        return result.toString();
    }
}
