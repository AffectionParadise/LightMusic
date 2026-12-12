package net.doge.sdk.service;

import java.util.Set;

import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.search.SearchQueries;
import net.doge.sdk.service.album.search.AlbumSearchReq;
import net.doge.sdk.service.artist.search.ArtistSearchReq;
import net.doge.sdk.service.music.search.HotSearchReq;
import net.doge.sdk.service.music.search.MusicSearchReq;
import net.doge.sdk.service.music.search.SearchSuggestionReq;
import net.doge.sdk.service.music.tag.MusicSearchTagReq;
import net.doge.sdk.service.mv.search.MvSearchReq;
import net.doge.sdk.service.playlist.search.PlaylistSearchReq;
import net.doge.sdk.service.radio.search.RadioSearchReq;
import net.doge.sdk.service.user.search.UserSearchReq;

// 搜索、历史建议与热搜的 SDK 适配。
public final class SdkSearchQueries implements SearchQueries {
    @Override
    public void initProgramSearchTag() {
        MusicSearchTagReq.getInstance().initProgramSearchTag();
    }

    @Override
    public Set<String> getHotSearch() {
        return HotSearchReq.getInstance().getHotSearch();
    }

    @Override
    public Set<String> getSearchSuggestion(String keyword) {
        return SearchSuggestionReq.getInstance().getSearchSuggestion(keyword);
    }

    @Override
    public CommonResult<NetMusicInfo> searchMusic(int src, int type, String subType, String keyword, int page, int limit) {
        return MusicSearchReq.getInstance().searchMusic(src, type, subType, keyword, page, limit);
    }

    @Override
    public CommonResult<NetPlaylistInfo> searchPlaylists(int src, String keyword, int page, int limit) {
        return PlaylistSearchReq.getInstance().searchPlaylists(src, keyword, page, limit);
    }

    @Override
    public CommonResult<NetAlbumInfo> searchAlbums(int src, String keyword, int page, int limit) {
        return AlbumSearchReq.getInstance().searchAlbums(src, keyword, page, limit);
    }

    @Override
    public CommonResult<NetArtistInfo> searchArtists(int src, String keyword, int page, int limit) {
        return ArtistSearchReq.getInstance().searchArtists(src, keyword, page, limit);
    }

    @Override
    public CommonResult<NetRadioInfo> searchRadios(int src, String keyword, int page, int limit) {
        return RadioSearchReq.getInstance().searchRadios(src, keyword, page, limit);
    }

    @Override
    public CommonResult<NetMvInfo> searchMvs(int src, String keyword, int page, int limit, String cursor) {
        return MvSearchReq.getInstance().searchMvs(src, keyword, page, limit, cursor);
    }

    @Override
    public CommonResult<NetUserInfo> searchUsers(int src, String keyword, int page, int limit) {
        return UserSearchReq.getInstance().searchUsers(src, keyword, page, limit);
    }
}
