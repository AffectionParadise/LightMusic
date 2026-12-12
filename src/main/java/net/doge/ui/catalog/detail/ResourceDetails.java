package net.doge.ui.catalog.detail;

import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.i18n.I18n;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.model.base.NetResource;
import net.doge.util.core.text.LangUtil;

import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import java.util.function.Supplier;

// 六类实体共用的展示数据。保留原文供复制，格式化只发生在视图中。
final class ResourceDetails {
    final NetResource resource;
    final String type, name, byline, tags, description, imageUrl;
    final Supplier<String> statistics;
    final Supplier<BufferedImage> cover;
    final Supplier<BufferedImage> thumb;
    final Consumer<Runnable> onCover;

    private ResourceDetails(NetResource resource, String type, String name, String byline,
                            String tags, String description, String imageUrl, Supplier<String> statistics,
                            Supplier<BufferedImage> cover, Supplier<BufferedImage> thumb, Consumer<Runnable> onCover) {
        this.resource = resource;
        this.type = type;
        this.name = clean(name);
        this.byline = clean(byline);
        this.tags = clean(tags);
        this.description = clean(description);
        this.imageUrl = clean(imageUrl);
        this.statistics = statistics;
        this.cover = cover;
        this.thumb = thumb;
        this.onCover = onCover;
    }

    static ResourceDetails from(NetResource item) {
        if (item instanceof NetPlaylistInfo) {
            NetPlaylistInfo p = (NetPlaylistInfo) item;
            return new ResourceDetails(p, "netPlaylist", p.getName(), p.getCreator(), p.getTag(), p.getDescription(),
                    p.hasCoverImgUrl() ? p.getCoverImgUrl() : p.getCoverImgThumbUrl(),
                    () -> join(count(p.getTrackCount(), "listTracks"), count(p.getPlayCount(), "listPlays")),
                    p::getCoverImg, p::getCoverImgThumb, p::setInvokeLater);
        }
        if (item instanceof NetAlbumInfo) {
            NetAlbumInfo a = (NetAlbumInfo) item;
            return new ResourceDetails(a, "netAlbum", a.getName(), a.getArtist(), "", a.getDescription(),
                    a.hasCoverImgUrl() ? a.getCoverImgUrl() : a.getCoverImgThumbUrl(),
                    () -> join(count(a.getSongNum(), a.isPhoto() ? "listImages" : "listTracks"), a.getPublishTime()),
                    a::getCoverImg, a::getCoverImgThumb, a::setInvokeLater);
        }
        if (item instanceof NetArtistInfo) {
            NetArtistInfo a = (NetArtistInfo) item;
            return new ResourceDetails(a, "netArtist", a.getName(), "", profile(a::getTag), a.getDescription(),
                    a.hasCoverImgUrl() ? a.getCoverImgUrl() : a.getCoverImgThumbUrl(),
                    () -> join(count(a.getSongNum(), "listTracks"), count(a.getAlbumNum(), "listAlbums"), count(a.getMvNum(), "listVideos")),
                    a::getCoverImg, a::getCoverImgThumb, a::setInvokeLater);
        }
        if (item instanceof NetRadioInfo) {
            NetRadioInfo r = (NetRadioInfo) item;
            return new ResourceDetails(r, "netRadio", r.getName(), join(r.getDj(), r.getCategory()), r.getTag(), r.getDescription(),
                    r.hasCoverImgUrl() ? r.getCoverImgUrl() : r.getCoverImgThumbUrl(),
                    () -> join(count(r.getTrackCount(), "listEpisodes"), count(r.getPlayCount(), "listPlays")),
                    r::getCoverImg, r::getCoverImgThumb, r::setInvokeLater);
        }
        if (item instanceof NetRankInfo) {
            NetRankInfo r = (NetRankInfo) item;
            return new ResourceDetails(r, "netRank", r.getName(), r.getUpdateFre(), "", r.getDescription(), r.getCoverImgUrl(),
                    () -> join(count(r.getPlayCount(), "listPlays"), r.getUpdateTime()),
                    r::getCoverImg, r::getCoverImgThumb, r::setInvokeLater);
        }
        if (item instanceof NetUserInfo) {
            NetUserInfo u = (NetUserInfo) item;
            return new ResourceDetails(u, "netUser", u.getName(), "", profile(u::getTag), u.getSign(),
                    u.hasAvatarUrl() ? u.getAvatarUrl() : u.getAvatarThumbUrl(),
                    () -> join(count(u.getPlaylistCount(), "listPlaylists"), count(u.getFan(), "listFollowers")),
                    u::getAvatar, u::getAvatarThumb, u::setInvokeLater);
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

    private static String count(Number value, String unit) {
        if (value == null || value.longValue() < 0) return "";
        return LangUtil.formatNumber(value.longValue()) + " " + I18n.getText(unit);
    }

    private static String join(String... values) {
        java.util.StringJoiner result = new java.util.StringJoiner("  ·  ");
        for (String value : values) if (!clean(value).isEmpty()) result.add(value.trim());
        return result.toString();
    }
}
