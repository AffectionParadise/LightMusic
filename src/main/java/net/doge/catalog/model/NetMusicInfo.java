package net.doge.catalog.model;

import lombok.AccessLevel;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import net.doge.catalog.model.base.Downloadable;
import net.doge.catalog.model.base.MusicResource;
import net.doge.catalog.model.base.NetResource;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.image.ImageConstants;
import net.doge.infra.image.ImageFiles;
import net.doge.infra.io.FileUtil;
import net.doge.platform.Format;
import net.doge.platform.SimplePath;
import net.doge.util.core.text.StringUtil;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Objects;

/**
 * @author Doge
 * @description 在线音乐
 * @date 2020/12/7
 */
@Data
public class NetMusicInfo implements MusicResource, NetResource, Downloadable {
    // 来源
    private int source = NetResourceSource.NC;
    // 歌曲 id
    private String id;
    // 酷狗的歌曲 hash，这个参数与上面的 id 不同
    private String hash;
    // 网易云的电台节目 id，这个参数与上面的 id 不同
    private String programId;
    // MV id
    private String mvId;
    // 播放 url
    private String playUrl;
    // 下载 url
    private String downUrl;
    // 播放音频格式
    private String playFormat = Format.MP3;
    // 下载音频格式
    private String downFormat = Format.MP3;
    // 时长(秒)
    private double duration;
    // 音质类型
    private int qualityType = -1;
    // 当前使用的播放音质
    private int playQuality;
    // 当前使用的下载音质
    private int downQuality;
    // 歌曲名称
    private String name;
    // 艺术家
    private String artist;
    // 艺术家 id
    private String artistId;
    // 专辑名称
    private String albumName;
    // 专辑 id
    private String albumId;
    // 列表预览仅使用接口随歌曲返回的地址，不写入歌曲缓存或播放配置。
    private transient String albumThumbUrl;
    // 歌词
    private String lyric;
    // 歌词匹配
    private String lyricMatch;
    // 歌词翻译
    private String trans;
    // 罗马音歌词
    private String roma;

    // 封面图加载后的回调函数
    private transient Runnable invokeLater;
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private transient int pendingCovers;

    private static final String SEPARATOR = " - ";

    public BufferedImage getAlbumImage() {
        return ImageFiles.read(albumImageFile());
    }

    // 将封面写入当前缓存目录，并按实际文件路径创建父目录
    public void cacheAlbumImage(BufferedImage albumImage) {
        if (albumImage == null || albumImage == ImageConstants.DEFAULT_IMG) return;
        File file = albumImageFile();
        FileUtil.mkDir(file.getParentFile());
        ImageFiles.toFile(albumImage, file);
        if (file.isFile()) ArtworkUpdates.publish(this);
    }

    // 封面读写使用同一个文件路径
    private File albumImageFile() {
        return new File(SimplePath.getImageCacheDirectory(), toAlbumImageFileName());
    }

    // 提交异步任务前记录请求，区别尚未返回与已返回空封面。
    public synchronized void beginCoverLoad() {
        pendingCovers++;
    }

    // 只有仍在加载封面时才推迟写入，避免错过已经结束的请求。
    public void afterCoverLoad(Runnable action) {
        synchronized (this) {
            if (pendingCovers > 0) {
                Runnable previous = invokeLater;
                invokeLater = previous == null ? action : () -> {
                    previous.run();
                    action.run();
                };
                return;
            }
        }
        action.run();
    }

    // 在锁外执行文件写入，空结果和加载失败也要通知等待者。
    public void callback() {
        Runnable action;
        synchronized (this) {
            if (pendingCovers > 0 && --pendingCovers > 0) return;
            action = invokeLater;
            invokeLater = null;
        }
        if (action != null) action.run();
    }

    // 判断歌曲信息是否完整
    public boolean isIntegrated() {
        return hasPlayUrl() && hasLyric() && hasAlbumImage();
    }

    // 判断当前播放音质是否与设置的匹配
    public boolean isPlayQualityMatch(int requested) {
        return playQuality == requested;
    }

    // 为异步换源建立单独的请求对象，结果仅在原会话仍有效时应用
    public NetMusicInfo copyForPlaybackUrl() {
        NetMusicInfo copy = new NetMusicInfo();
        copy.source = source;
        copy.id = id;
        copy.hash = hash;
        copy.programId = programId;
        copy.name = name;
        copy.artist = artist;
        copy.artistId = artistId;
        copy.albumName = albumName;
        copy.albumThumbUrl = albumThumbUrl;
        copy.duration = duration;
        copy.qualityType = qualityType;
        return copy;
    }

    // 复制歌曲与歌词字段，不共享异步封面回调。
    private NetMusicInfo copyMetadata() {
        NetMusicInfo copy = copyForPlaybackUrl();
        copy.albumId = albumId;
        copy.mvId = mvId;
        copy.lyric = lyric;
        copy.lyricMatch = lyricMatch;
        copy.trans = trans;
        copy.roma = roma;
        return copy;
    }

    // 下载元数据单独补齐，不共享地址、质量缓存和界面回调。
    public NetMusicInfo copyForDownload() {
        NetMusicInfo copy = copyMetadata();
        copy.downFormat = downFormat;
        return copy;
    }

    // 切歌时隔离仍在解析的链接和歌词，保留已缓存的音质与播放地址。
    public NetMusicInfo copyForPlayback() {
        NetMusicInfo copy = copyMetadata();
        copy.applyPlaybackUrl(this);
        return copy;
    }

    // 取链完成后仅同步播放相关字段，保留同时更新的封面、歌词和下载信息。
    public void applyPlaybackUrl(NetMusicInfo resolved) {
        playUrl = resolved.playUrl;
        playFormat = resolved.playFormat;
        playQuality = resolved.playQuality;
        if (!hasDuration() && resolved.hasDuration()) duration = resolved.duration;
    }

    // 判断当前下载音质是否与设置的匹配
    public boolean isDownQualityMatch(int requested) {
        return downQuality == requested;
    }

    public boolean hasProgramId() {
        return StringUtil.notEmpty(programId);
    }

    // 判断是不是电台节目
    public boolean isProgram() {
        return source == NetResourceSource.XM || source == NetResourceSource.HF || source == NetResourceSource.GG
                || source == NetResourceSource.FS || source == NetResourceSource.ME || source == NetResourceSource.BI || hasProgramId();
    }

    // 判断有没有 hash(酷狗)
    public boolean hasHash() {
        return StringUtil.notEmpty(hash);
    }

    public boolean hasName() {
        return StringUtil.notEmpty(name);
    }

    public boolean hasArtist() {
        return StringUtil.notEmpty(artist);
    }

    public boolean hasArtistId() {
        return StringUtil.notEmpty(artistId);
    }

    // 详情接口可补全旧记录中只有首位歌手的 ID，已有完整署名不被简略信息覆盖。
    public void mergeArtistCredits(ArtistCredits credits) {
        ArtistCredits merged = new ArtistCredits(artist, artistId).supplement(credits);
        if (!merged.names.isEmpty()) setArtist(merged.names);
        if (!merged.ids.isEmpty()) setArtistId(merged.ids);
    }

    public boolean hasAlbumName() {
        return StringUtil.notEmpty(albumName);
    }

    public boolean hasAlbumId() {
        return StringUtil.notEmpty(albumId);
    }

    public boolean hasAlbumImage() {
        File imgFile = albumImageFile();
        return imgFile.exists() && imgFile.length() != 0;
    }

    public boolean hasMv() {
        return StringUtil.notEmpty(mvId) && !"0".equals(mvId);
    }

    public boolean hasQualityType() {
        return qualityType != -1;
    }

    public boolean hasPlayUrl() {
        return StringUtil.notEmpty(playUrl);
    }

    public boolean hasDownUrl() {
        return StringUtil.notEmpty(downUrl);
    }

    // 判断歌词是否完整
    public boolean isLyricIntegrated() {
        return hasLyric();
    }

    public boolean hasLyric() {
        return StringUtil.notEmpty(lyric);
    }

    public boolean hasTrans() {
        return StringUtil.notEmpty(trans);
    }

    public boolean hasRoma() {
        return StringUtil.notEmpty(roma);
    }

    public boolean hasLyricMatch() {
        return StringUtil.notEmpty(lyricMatch);
    }

    public boolean hasDuration() {
        return duration != 0 && Double.isFinite(duration);
    }

    public boolean isMp3PlayFormat() {
        return Format.MP3.equalsIgnoreCase(playFormat);
    }

    public boolean isM4aPlayFormat() {
        return Format.M4A.equalsIgnoreCase(playFormat);
    }

    public boolean isFlacPlayFormat() {
        return Format.FLAC.equalsIgnoreCase(playFormat);
    }

    @Override
    public boolean equals(Object o) {
        if (o instanceof NetMusicInfo) {
            NetMusicInfo musicInfo = (NetMusicInfo) o;
            return source == musicInfo.source && Objects.equals(id, musicInfo.id);
        }
        return false;
    }

    // 必须重写 hashCode 和 equals 方法才能在 Set 判断是否重复！
    @Override
    public int hashCode() {
        return Objects.hash(source, id);
    }

    public String toAlbumImageFileName() {
        return FileUtil.filterFileName(toCacheFileBaseName() + "." + Format.JPG);
    }

    // 用于缓存的文件名
    public String toCacheFileName() {
        return FileUtil.filterFileName(toCacheFileBaseName() + "." + playFormat);
    }

    // 用于下载的文件名
    public String toDownloadFileName() {
        return FileUtil.filterFileName(toDownloadFileBaseName() + "." + downFormat);
    }

    public String toCacheLyricFileName() {
        return FileUtil.filterFileName(toCacheFileBaseName() + "." + Format.LRC);
    }

    public String toDownloadLyricFileName() {
        return FileUtil.filterFileName(toDownloadFileBaseName() + "." + Format.LRC);
    }

    public String toCacheLmlFileName() {
        return FileUtil.filterFileName(toCacheFileBaseName() + "." + Format.LML);
    }

    public String toDownloadLmlFileName() {
        return FileUtil.filterFileName(toDownloadFileBaseName() + "." + Format.LML);
    }

    public String toString() {
        return NetResourceSource.NAMES[source] + SEPARATOR + toSimpleString();
    }

    public String toSimpleString() {
        return StringUtil.shorten(name + (StringUtil.notEmpty(artist) ? SEPARATOR + artist : ""), 230);
    }

    public String toDownloadFileBaseName() {
        return toSimpleString();
    }

    public String toCacheFileBaseName() {
        return toDownloadFileBaseName() + SEPARATOR + id;
    }

    public String toKeywords() {
        return name + (StringUtil.notEmpty(artist) ? " " + artist.replace("、", " ") : "");
    }
}
