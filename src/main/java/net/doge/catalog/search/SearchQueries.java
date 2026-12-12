package net.doge.catalog.search;

import java.util.Set;

import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;

// 搜索、历史建议与热搜。
public interface SearchQueries {
    // 加载节目搜索子标签
    void initProgramSearchTag();

    // 获取热搜
    Set<String> getHotSearch();

    // 获取搜索建议
    Set<String> getSearchSuggestion(String keyword);

    // 根据关键词获取歌曲
    CommonResult<NetMusicInfo> searchMusic(int src, int type, String subType, String keyword, int page, int limit);

    // 根据关键词获取歌单
    CommonResult<NetPlaylistInfo> searchPlaylists(int src, String keyword, int page, int limit);

    // 根据关键词获取专辑
    CommonResult<NetAlbumInfo> searchAlbums(int src, String keyword, int page, int limit);

    // 根据关键词获取歌手
    CommonResult<NetArtistInfo> searchArtists(int src, String keyword, int page, int limit);

    // 根据关键词获取电台
    CommonResult<NetRadioInfo> searchRadios(int src, String keyword, int page, int limit);

    // 根据关键词获取 MV
    CommonResult<NetMvInfo> searchMvs(int src, String keyword, int page, int limit, String cursor);

    // 根据关键词获取用户
    CommonResult<NetUserInfo> searchUsers(int src, String keyword, int page, int limit);
}
