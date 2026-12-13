package net.doge.catalog.detail;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.source.MediaRequest;

import java.io.File;
import java.net.URI;
import java.util.Locale;

// 打开时复制资源身份，临时 URL 只属于本次解析，收藏和下载不持有播放地址。
public final class VideoSource {
    public final NetMvInfo item;
    public final File file;
    public final int requestedQuality;
    public final URI uri;

    private VideoSource(NetMvInfo item, File file, int requestedQuality, URI uri) {
        this.item = item;
        this.file = file;
        this.requestedQuality = requestedQuality;
        this.uri = uri;
    }

    // 只为有稳定标识、时长和直接文件地址的点播流分配缓存键。
    public String cacheKey() {
        if (file != null || !item.hasDuration() || item.getDuration() <= 0 || uri.getRawQuery() != null || uri.getFragment() != null)
            return null;
        String path = uri.getPath();
        if (path == null || !path.toLowerCase(Locale.ROOT).matches(".+[.](mp4|m4v|webm|mov|mkv|ogv)")) return null;
        String id = item.getId();
        if (id == null || id.trim().isEmpty()) id = item.getBvId();
        if (id == null || id.trim().isEmpty()) return null;
        return "video:" + item.getSource() + ":" + item.getType() + ":" + id + ":" + requestedQuality
                + ":" + item.getDuration() + ":" + uri.toASCIIString();
    }

    public static NetMvInfo fromSong(Object value) {
        if (!(value instanceof NetMusicInfo)) return null;
        NetMusicInfo song = (NetMusicInfo) value;
        if (!song.hasMv()) return null;
        NetMvInfo video = new NetMvInfo();
        video.setSource(song.getSource());
        video.setId(song.getMvId());
        video.setArtist(song.getArtist());
        video.setName(song.getName());
        return video;
    }

    public static VideoSource resolve(ResourceDetails details, NetMvInfo snapshot, File file, int quality) {
        if (file != null) {
            String name = file.getName().toLowerCase(Locale.ROOT);
            if (!file.isFile() || !file.canRead() || file.length() == 0
                    || !name.matches(".+\\.(mp4|flv|m4v|webm|ogv|mov|mkv|avi|ts)"))
                throw new IllegalArgumentException("Unavailable video file");
            return new VideoSource(snapshot, file, -1, file.toURI());
        }
        NetMvInfo working = snapshot.copyForResolution();
        details.fillMvInfo(working, new MediaRequest(MediaRequest.Purpose.PLAYBACK, quality, quality));
        if (!working.hasPlayUrl()) throw new IllegalArgumentException("Missing video stream");
        URI uri;
        try {
            uri = URI.create(working.getPlayUrl().replace(" ", "%20"));
        } catch (IllegalArgumentException invalid) {
            throw new IllegalArgumentException("Invalid video address");
        }
        if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                || uri.getHost() == null || uri.getUserInfo() != null)
            throw new IllegalArgumentException("Unsupported video address");
        return new VideoSource(working.copyForResolution(), null, quality, uri);
    }
}
