package net.doge.catalog.recommend;

import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.query.CommonResult;

// 推荐、榜单与分类标签。
public interface Recommendations {
    // 加载推荐歌单标签
    void initRecPlaylistTag();

    // 加载歌单标签
    void initPlaylistTag();

    // 加载飙升歌曲标签
    void initHotSongTag();

    // 加载新歌标签
    void initNewSongTag();

    // 加载新碟标签
    void initNewAlbumTag();

    // 加载歌手标签
    void initArtistTag();

    // 加载电台标签
    void initRadioTag();

    // 加载节目标签
    void initProgramTag();

    // 加载 MV 标签
    void initMvTag();

    // 获取格言
    String getMotto();

    // 获取所有榜单
    CommonResult<NetRankInfo> getRanks(int src);

    // 获取推荐歌单
    CommonResult<NetPlaylistInfo> getRecommendPlaylists(int src, String tag, int page, int limit);

    // 获取精品歌单 + 网友精选碟，分页
    CommonResult<NetPlaylistInfo> getHighQualityPlaylists(int src, String tag, int page, int limit);

    // 获取歌手排行
    CommonResult<NetArtistInfo> getArtistLists(int src, String tag, int page, int limit);

    // 获取新晋电台
    CommonResult<NetRadioInfo> getNewRadios(int src, int page, int limit);

    // 获取个性电台 + 今日优选 + 热门电台 + 热门电台榜
    CommonResult<NetRadioInfo> getHotRadios(int src, String tag, int page, int limit);

    // 获取推荐节目
    CommonResult<NetMusicInfo> getRecommendPrograms(int src, String tag, int page, int limit);

    // 获取飙升歌曲
    CommonResult<NetMusicInfo> getHotMusicRecommend(int src, String tag, int page, int limit);

    // 获取推荐歌曲 + 新歌速递
    CommonResult<NetMusicInfo> getNewMusic(int src, String tag, int page, int limit);

    // 获取新碟上架
    CommonResult<NetAlbumInfo> getNewAlbums(int src, String tag, int page, int limit);

    // 获取 MV 排行 + 最新 MV + 推荐 MV
    CommonResult<NetMvInfo> getRecommendMvs(int src, String tag, int page, int limit);

    // 获取推荐电台
    CommonResult<NetRadioInfo> getRecRadios(NetMusicInfo musicInfo);
}
