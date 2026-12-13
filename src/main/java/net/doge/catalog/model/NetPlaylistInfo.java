package net.doge.catalog.model;

import lombok.Data;
import net.doge.catalog.model.base.NetResource;
import net.doge.catalog.source.NetResourceSource;
import net.doge.util.core.text.StringUtil;

import java.awt.image.BufferedImage;
import java.util.Objects;

/**
 * @author Doge
 * @description 歌单
 * @date 2020/12/7
 */
@Data
public class NetPlaylistInfo implements NetResource {
    // 歌单来源
    private int source = NetResourceSource.NC;
    // 歌单 id
    private String id;
    // 歌单名称
    private String name;
    // 创建者
    private String creator;
    // 创建者 id
    private String creatorId;
    // 封面图片
    private BufferedImage coverImg;
    // 封面图片缩略图
    private BufferedImage coverImgThumb;
    // 封面图片 url
    private String coverImgUrl;
    // 封面图片缩略图 url
    private String coverImgThumbUrl;
    // 描述
    private String description;
    // 更新时间
//    private String updateTime;
    // 标签
    private String tag;
    // 播放量
    private Long playCount;
    // 歌曲数量
    private Integer trackCount;

    // 部分平台只在歌单推荐响应中返回可用曲目，避免将预览数据写入收藏文件。
    private transient java.util.List<NetMusicInfo> trackPreview;

    // 缩略图加载后的回调函数
    private Runnable invokeLater;

    public boolean hasName() {
        return StringUtil.notEmpty(name);
    }

    public boolean hasCreator() {
        return StringUtil.notEmpty(creator);
    }

    public boolean hasCreatorId() {
        return StringUtil.notEmpty(creatorId);
    }

    public boolean hasTag() {
        return StringUtil.notEmpty(tag);
    }

    public boolean hasTrackCount() {
        return trackCount != null && trackCount >= 0;
    }

    public boolean hasPlayCount() {
        return playCount != null && playCount >= 0;
    }

    public boolean hasCoverImgUrl() {
        return StringUtil.notEmpty(coverImgUrl);
    }

    public boolean hasCoverImg() {
        return coverImg != null;
    }

    public boolean hasCoverImgThumb() {
        return coverImgThumb != null;
    }

    public void setCoverImgThumb(BufferedImage coverImgThumb) {
        this.coverImgThumb = coverImgThumb;
        callback();
    }

    public void setCoverImg(BufferedImage coverImg) {
        this.coverImg = coverImg;
        callback();
    }

    public void callback() {
        ArtworkUpdates.publish(this);
        if (invokeLater == null) return;
        invokeLater.run();
        // 调用后丢弃
        invokeLater = null;
    }

//    private String buildCoverImgThumbPath() {
//        return SimplePath.IMG_CACHE_PATH + source + " - " + id + " - playlist - thumb.png";
//    }
//
//    private String buildCoverImgPath() {
//        return SimplePath.IMG_CACHE_PATH + source + " - " + id + " - playlist.png";
//    }

    /**
     * 判断歌单信息是否完整
     *
     * @return
     */
    public boolean isIntegrated() {
        return hasCoverImg();
    }

    @Override
    public boolean equals(Object o) {
        if (o instanceof NetPlaylistInfo) {
            NetPlaylistInfo playlistInfo = (NetPlaylistInfo) o;
            return hashCode() == playlistInfo.hashCode();
        }
        return false;
    }

    @Override
    public int hashCode() {
        return Objects.hash(source, id);
    }

    public String toString() {
        return NetResourceSource.NAMES[source] + " - " + toSimpleString();
    }

    public String toSimpleString() {
        return name
                + (StringUtil.isEmpty(creator) ? "" : " - " + creator);
    }
}
