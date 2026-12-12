package net.doge.catalog.detail;

import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetCommentInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.model.NetSheetInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.model.base.NetResource;
import net.doge.catalog.query.CommonResult;

// 资源详情与关联查询。
public interface ResourceDetails {
    // 补充 NetMusicInfo 歌曲信息(包括 时长、专辑名称、封面图片、歌词)
    void fillMusicInfo(NetMusicInfo musicInfo);

    // 获取评论
    CommonResult<NetCommentInfo> getComments(NetResource resource, String type, int page, int limit, String cursor);

    // 获取歌曲乐谱
    CommonResult<NetSheetInfo> getSheets(NetMusicInfo musicInfo);

    // 获取乐谱图片链接
    CommonResult<String> getSheetImgUrls(NetSheetInfo sheetInfo);

    // 获取专辑照片链接
    CommonResult<String> getAlbumImgUrls(NetAlbumInfo albumInfo, int page, int limit, String cursor);

    // 获取歌手照片链接
    CommonResult<String> getArtistImgUrls(NetArtistInfo artistInfo, int page);

    // 获取电台照片链接
    CommonResult<String> getRadioImgUrls(NetRadioInfo radioInfo, int page);

    // 获取电台海报链接
    CommonResult<String> getRadioPosterUrls(NetRadioInfo radioInfo, int page);

    // 根据歌单 id 和 source 预加载歌单信息
    void preloadPlaylistInfo(NetPlaylistInfo playlistInfo);

    // 根据歌单 id 获取歌单
    CommonResult<NetPlaylistInfo> getPlaylistInfo(int source, String id);

    // 根据歌单 id 补全歌单信息(包括封面图、描述)
    void fillPlaylistInfo(NetPlaylistInfo playlistInfo);

    // 根据专辑 id 预加载专辑信息
    void preloadAlbumInfo(NetAlbumInfo albumInfo);

    // 根据专辑 id 获取专辑
    CommonResult<NetAlbumInfo> getAlbumInfo(int source, String id);

    // 根据专辑 id 补全专辑信息(包括封面图、描述)
    void fillAlbumInfo(NetAlbumInfo albumInfo);

    // 根据歌手 id 预加载歌手信息
    void preloadArtistInfo(NetArtistInfo artistInfo);

    // 根据歌手 id 获取歌手
    CommonResult<NetArtistInfo> getArtistInfo(int source, String id);

    // 根据歌手 id 补全歌手信息(包括封面图、描述)
    void fillArtistInfo(NetArtistInfo artistInfo);

    // 根据电台 id 预加载电台信息
    void preloadRadioInfo(NetRadioInfo radioInfo);

    // 根据电台 id 获取电台
    CommonResult<NetRadioInfo> getRadioInfo(int source, String id);

    // 根据电台 id 补全电台信息(包括封面图、描述)
    void fillRadioInfo(NetRadioInfo radioInfo);

    // 根据 MV id 预加载 MV 信息
    void preloadMvInfo(NetMvInfo mvInfo);

    // 根据 MV id 补全 MV 信息(只包含 url)
    void fillMvInfo(NetMvInfo mvInfo, boolean forDownload);

    // 根据 MV id 补全 MV 基本信息
    void fillMvDetail(NetMvInfo mvInfo);

    // 根据榜单 id 预加载榜单信息(包括封面图)
    void preloadRankInfo(NetRankInfo rankInfo);

    // 根据榜单 id 补全榜单信息(包括封面图)
    void fillRankInfo(NetRankInfo rankInfo);

    // 根据用户 id 预加载用户信息
    void preloadUserInfo(NetUserInfo userInfo);

    // 根据用户 id 补全用户信息(包括封面图、描述)
    void fillUserInfo(NetUserInfo userInfo);

    // 各详情入口按实体类型补全资料，独立于右侧歌曲请求。
    void fillResourceInfo(NetResource item);

    // 统一请求实体下的歌曲，排序参数只传递给实际支持的音源。
    CommonResult<NetMusicInfo> getMusicInfoInResource(NetResource item, int order, int page, int limit);

    // 根据歌单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
    CommonResult<NetMusicInfo> getMusicInfoInPlaylist(NetPlaylistInfo playlistInfo, int page, int limit);

    // 根据专辑 id 获取里面歌曲的粗略信息，分页，返回 NetMusicInfo
    CommonResult<NetMusicInfo> getMusicInfoInAlbum(NetAlbumInfo albumInfo, int page, int limit);

    // 根据歌手 id 获取里面歌曲的粗略信息，分页，返回 NetMusicInfo
    CommonResult<NetMusicInfo> getMusicInfoInArtist(NetArtistInfo artistInfo, int page, int limit);

    // 根据歌手 id 获取里面专辑的粗略信息，分页，返回 NetAlbumInfo
    CommonResult<NetAlbumInfo> getAlbumInfoInArtist(NetArtistInfo artistInfo, int page, int limit);

    // 根据歌手 id 获取里面 MV 的粗略信息，分页，返回 NetMvInfo
    CommonResult<NetMvInfo> getMvInfoInArtist(NetArtistInfo artistInfo, int page, int limit);

    // 根据电台 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
    CommonResult<NetMusicInfo> getMusicInfoInRadio(NetRadioInfo radioInfo, int sortType, int page, int limit);

    // 根据榜单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
    CommonResult<NetMusicInfo> getMusicInfoInRank(String rankId, int source, int page, int limit);

    // 根据用户 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
    CommonResult<NetMusicInfo> getMusicInfoInUser(int recordType, NetUserInfo userInfo, int page, int limit);

    // 获取相似歌曲
    CommonResult<NetMusicInfo> getSimilarSongs(NetMusicInfo musicInfo);

    // 获取用户歌单（通过评论）
    CommonResult<NetPlaylistInfo> getUserPlaylists(NetCommentInfo commentInfo, int page, int limit);

    // 获取用户专辑（通过评论）
    CommonResult<NetAlbumInfo> getUserAlbums(NetCommentInfo commentInfo, int page, int limit);

    // 获取用户歌单（通过用户）
    CommonResult<NetPlaylistInfo> getUserPlaylists(NetUserInfo userInfo, int page, int limit);

    // 获取用户专辑（通过用户）
    CommonResult<NetAlbumInfo> getUserAlbums(NetUserInfo userInfo, int page, int limit);

    // 获取用户电台（通过用户）
    CommonResult<NetRadioInfo> getUserRadios(NetUserInfo userInfo, int page, int limit);

    // 获取用户视频 (通过用户)
    CommonResult<NetMvInfo> getUserVideos(NetUserInfo userInfo, int sortType, int page, int limit, String cursor);

    // 获取相关歌单（通过歌曲）
    CommonResult<NetPlaylistInfo> getRelatedPlaylists(NetMusicInfo musicInfo);

    // 获取相关歌单（通过歌单）
    CommonResult<NetPlaylistInfo> getSimilarPlaylists(NetPlaylistInfo playlistInfo);

    // 获取相关 MV (通过歌曲)
    CommonResult<NetMvInfo> getRelatedMvs(NetMusicInfo musicInfo, int page, int limit);

    // 获取相似 MV (通过 MV)
    CommonResult<NetMvInfo> getSimilarMvs(NetMvInfo mvInfo);

    // 获取视频分集
    CommonResult<NetMvInfo> getVideoEpisodes(NetMvInfo mvInfo, int page, int limit);

    // 获取相似专辑
    CommonResult<NetAlbumInfo> getSimilarAlbums(NetAlbumInfo albumInfo);

    // 获取相似歌手 (通过歌手)
    CommonResult<NetArtistInfo> getSimilarArtists(NetArtistInfo artistInfo);

    // 获取歌单收藏者
    CommonResult<NetUserInfo> getPlaylistSubscribers(NetPlaylistInfo playlistInfo, int page, int limit);

    // 获取歌手粉丝
    CommonResult<NetUserInfo> getArtistFans(NetArtistInfo artistInfo, int page, int limit);

    // 获取歌手合作人
    CommonResult<NetArtistInfo> getArtistBuddies(NetArtistInfo artistInfo, int page, int limit);

    // 获取歌手电台
    CommonResult<NetRadioInfo> getArtistRadios(NetArtistInfo artistInfo, int page, int limit);

    // 获取电台订阅者
    CommonResult<NetUserInfo> getRadioSubscribers(NetRadioInfo radioInfo, int page, int limit);

    // 获取相似电台
    CommonResult<NetRadioInfo> getSimilarRadios(NetRadioInfo radioInfo);

    // 获取电台演职员
    CommonResult<NetArtistInfo> getRadioArtists(NetRadioInfo radioInfo);

    // 获取用户实体 (通过用户 id)
    CommonResult<NetUserInfo> getUserInfo(int source, String id);

    // 获取用户关注 (通过用户)
    CommonResult<NetUserInfo> getUserFollows(NetUserInfo userInfo, int page, int limit);

    // 获取用户粉丝 (通过用户)
    CommonResult<NetUserInfo> getUserFans(NetUserInfo userInfo, int page, int limit);

    // 根据为 NetMusicInfo 填充歌词字符串（包括原文、翻译、罗马音），没有的部分填充 ""
    void fillLyric(NetMusicInfo musicInfo);
}
