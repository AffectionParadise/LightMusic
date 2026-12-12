package net.doge.sdk.util;

import java.util.Set;

import net.doge.catalog.detail.ResourceDetails;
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
import net.doge.catalog.recommend.Recommendations;
import net.doge.catalog.search.SearchQueries;
import net.doge.catalog.source.SourceResolver;
import net.doge.sdk.service.SdkRecommendations;
import net.doge.sdk.service.SdkResourceDetails;
import net.doge.sdk.service.SdkSearchQueries;
import net.doge.sdk.service.SdkSourceResolver;

// 保留原有调用入口，具体查询由各领域的适配器完成。
public final class MusicServerUtil {
    public static final SearchQueries SEARCH = new SdkSearchQueries();
    public static final ResourceDetails DETAIL = new SdkResourceDetails();
    public static final Recommendations RECOMMEND = new SdkRecommendations();
    public static final SourceResolver SOURCE = new SdkSourceResolver();

    public static void initProgramSearchTag() {
        SEARCH.initProgramSearchTag();
    }

    public static void initRecPlaylistTag() {
        RECOMMEND.initRecPlaylistTag();
    }

    public static void initPlaylistTag() {
        RECOMMEND.initPlaylistTag();
    }

    public static void initHotSongTag() {
        RECOMMEND.initHotSongTag();
    }

    public static void initNewSongTag() {
        RECOMMEND.initNewSongTag();
    }

    public static void initNewAlbumTag() {
        RECOMMEND.initNewAlbumTag();
    }

    public static void initArtistTag() {
        RECOMMEND.initArtistTag();
    }

    public static void initRadioTag() {
        RECOMMEND.initRadioTag();
    }

    public static void initProgramTag() {
        RECOMMEND.initProgramTag();
    }

    public static void initMvTag() {
        RECOMMEND.initMvTag();
    }

    public static String getMotto() {
        return RECOMMEND.getMotto();
    }

    public static Set<String> getHotSearch() {
        return SEARCH.getHotSearch();
    }

    public static Set<String> getSearchSuggestion(String keyword) {
        return SEARCH.getSearchSuggestion(keyword);
    }

    public static CommonResult<NetMusicInfo> searchMusic(int src, int type, String subType, String keyword, int page, int limit) {
        return SEARCH.searchMusic(src, type, subType, keyword, page, limit);
    }

    public static void fillMusicInfo(NetMusicInfo musicInfo) {
        DETAIL.fillMusicInfo(musicInfo);
    }

    public static void fillMusicUrl(NetMusicInfo musicInfo, boolean forDownload) {
        SOURCE.fillMusicUrl(musicInfo, forDownload);
    }

    public static CommonResult<NetPlaylistInfo> searchPlaylists(int src, String keyword, int page, int limit) {
        return SEARCH.searchPlaylists(src, keyword, page, limit);
    }

    public static CommonResult<NetAlbumInfo> searchAlbums(int src, String keyword, int page, int limit) {
        return SEARCH.searchAlbums(src, keyword, page, limit);
    }

    public static CommonResult<NetArtistInfo> searchArtists(int src, String keyword, int page, int limit) {
        return SEARCH.searchArtists(src, keyword, page, limit);
    }

    public static CommonResult<NetRadioInfo> searchRadios(int src, String keyword, int page, int limit) {
        return SEARCH.searchRadios(src, keyword, page, limit);
    }

    public static CommonResult<NetMvInfo> searchMvs(int src, String keyword, int page, int limit, String cursor) {
        return SEARCH.searchMvs(src, keyword, page, limit, cursor);
    }

    public static CommonResult<NetRankInfo> getRanks(int src) {
        return RECOMMEND.getRanks(src);
    }

    public static CommonResult<NetUserInfo> searchUsers(int src, String keyword, int page, int limit) {
        return SEARCH.searchUsers(src, keyword, page, limit);
    }

    public static CommonResult<NetCommentInfo> getComments(NetResource resource, String type, int page, int limit, String cursor) {
        return DETAIL.getComments(resource, type, page, limit, cursor);
    }

    public static CommonResult<NetSheetInfo> getSheets(NetMusicInfo musicInfo) {
        return DETAIL.getSheets(musicInfo);
    }

    public static CommonResult<String> getSheetImgUrls(NetSheetInfo sheetInfo) {
        return DETAIL.getSheetImgUrls(sheetInfo);
    }

    public static CommonResult<String> getAlbumImgUrls(NetAlbumInfo albumInfo, int page, int limit, String cursor) {
        return DETAIL.getAlbumImgUrls(albumInfo, page, limit, cursor);
    }

    public static CommonResult<String> getArtistImgUrls(NetArtistInfo artistInfo, int page) {
        return DETAIL.getArtistImgUrls(artistInfo, page);
    }

    public static CommonResult<String> getRadioImgUrls(NetRadioInfo radioInfo, int page) {
        return DETAIL.getRadioImgUrls(radioInfo, page);
    }

    public static CommonResult<String> getRadioPosterUrls(NetRadioInfo radioInfo, int page) {
        return DETAIL.getRadioPosterUrls(radioInfo, page);
    }

    public static CommonResult<NetPlaylistInfo> getRecommendPlaylists(int src, String tag, int page, int limit) {
        return RECOMMEND.getRecommendPlaylists(src, tag, page, limit);
    }

    public static CommonResult<NetPlaylistInfo> getHighQualityPlaylists(int src, String tag, int page, int limit) {
        return RECOMMEND.getHighQualityPlaylists(src, tag, page, limit);
    }

    public static CommonResult<NetArtistInfo> getArtistLists(int src, String tag, int page, int limit) {
        return RECOMMEND.getArtistLists(src, tag, page, limit);
    }

    public static CommonResult<NetRadioInfo> getNewRadios(int src, int page, int limit) {
        return RECOMMEND.getNewRadios(src, page, limit);
    }

    public static CommonResult<NetRadioInfo> getHotRadios(int src, String tag, int page, int limit) {
        return RECOMMEND.getHotRadios(src, tag, page, limit);
    }

    public static CommonResult<NetMusicInfo> getRecommendPrograms(int src, String tag, int page, int limit) {
        return RECOMMEND.getRecommendPrograms(src, tag, page, limit);
    }

    public static CommonResult<NetMusicInfo> getHotMusicRecommend(int src, String tag, int page, int limit) {
        return RECOMMEND.getHotMusicRecommend(src, tag, page, limit);
    }

    public static CommonResult<NetMusicInfo> getNewMusic(int src, String tag, int page, int limit) {
        return RECOMMEND.getNewMusic(src, tag, page, limit);
    }

    public static CommonResult<NetAlbumInfo> getNewAlbums(int src, String tag, int page, int limit) {
        return RECOMMEND.getNewAlbums(src, tag, page, limit);
    }

    public static CommonResult<NetMvInfo> getRecommendMvs(int src, String tag, int page, int limit) {
        return RECOMMEND.getRecommendMvs(src, tag, page, limit);
    }

    public static void preloadPlaylistInfo(NetPlaylistInfo playlistInfo) {
        DETAIL.preloadPlaylistInfo(playlistInfo);
    }

    public static CommonResult<NetPlaylistInfo> getPlaylistInfo(int source, String id) {
        return DETAIL.getPlaylistInfo(source, id);
    }

    public static void fillPlaylistInfo(NetPlaylistInfo playlistInfo) {
        DETAIL.fillPlaylistInfo(playlistInfo);
    }

    public static void preloadAlbumInfo(NetAlbumInfo albumInfo) {
        DETAIL.preloadAlbumInfo(albumInfo);
    }

    public static CommonResult<NetAlbumInfo> getAlbumInfo(int source, String id) {
        return DETAIL.getAlbumInfo(source, id);
    }

    public static void fillAlbumInfo(NetAlbumInfo albumInfo) {
        DETAIL.fillAlbumInfo(albumInfo);
    }

    public static void preloadArtistInfo(NetArtistInfo artistInfo) {
        DETAIL.preloadArtistInfo(artistInfo);
    }

    public static CommonResult<NetArtistInfo> getArtistInfo(int source, String id) {
        return DETAIL.getArtistInfo(source, id);
    }

    public static void fillArtistInfo(NetArtistInfo artistInfo) {
        DETAIL.fillArtistInfo(artistInfo);
    }

    public static void preloadRadioInfo(NetRadioInfo radioInfo) {
        DETAIL.preloadRadioInfo(radioInfo);
    }

    public static CommonResult<NetRadioInfo> getRadioInfo(int source, String id) {
        return DETAIL.getRadioInfo(source, id);
    }

    public static void fillRadioInfo(NetRadioInfo radioInfo) {
        DETAIL.fillRadioInfo(radioInfo);
    }

    public static void preloadMvInfo(NetMvInfo mvInfo) {
        DETAIL.preloadMvInfo(mvInfo);
    }

    public static void fillMvInfo(NetMvInfo mvInfo, boolean forDownload) {
        DETAIL.fillMvInfo(mvInfo, forDownload);
    }

    public static void fillMvDetail(NetMvInfo mvInfo) {
        DETAIL.fillMvDetail(mvInfo);
    }

    public static void preloadRankInfo(NetRankInfo rankInfo) {
        DETAIL.preloadRankInfo(rankInfo);
    }

    public static void fillRankInfo(NetRankInfo rankInfo) {
        DETAIL.fillRankInfo(rankInfo);
    }

    public static void preloadUserInfo(NetUserInfo userInfo) {
        DETAIL.preloadUserInfo(userInfo);
    }

    public static void fillUserInfo(NetUserInfo userInfo) {
        DETAIL.fillUserInfo(userInfo);
    }

    public static void fillResourceInfo(NetResource item) {
        DETAIL.fillResourceInfo(item);
    }

    public static CommonResult<NetMusicInfo> getMusicInfoInResource(NetResource item, int order, int page, int limit) {
        return DETAIL.getMusicInfoInResource(item, order, page, limit);
    }

    public static CommonResult<NetMusicInfo> getMusicInfoInPlaylist(NetPlaylistInfo playlistInfo, int page, int limit) {
        return DETAIL.getMusicInfoInPlaylist(playlistInfo, page, limit);
    }

    public static CommonResult<NetMusicInfo> getMusicInfoInAlbum(NetAlbumInfo albumInfo, int page, int limit) {
        return DETAIL.getMusicInfoInAlbum(albumInfo, page, limit);
    }

    public static CommonResult<NetMusicInfo> getMusicInfoInArtist(NetArtistInfo artistInfo, int page, int limit) {
        return DETAIL.getMusicInfoInArtist(artistInfo, page, limit);
    }

    public static CommonResult<NetAlbumInfo> getAlbumInfoInArtist(NetArtistInfo artistInfo, int page, int limit) {
        return DETAIL.getAlbumInfoInArtist(artistInfo, page, limit);
    }

    public static CommonResult<NetMvInfo> getMvInfoInArtist(NetArtistInfo artistInfo, int page, int limit) {
        return DETAIL.getMvInfoInArtist(artistInfo, page, limit);
    }

    public static CommonResult<NetMusicInfo> getMusicInfoInRadio(NetRadioInfo radioInfo, int sortType, int page, int limit) {
        return DETAIL.getMusicInfoInRadio(radioInfo, sortType, page, limit);
    }

    public static CommonResult<NetMusicInfo> getMusicInfoInRank(String rankId, int source, int page, int limit) {
        return DETAIL.getMusicInfoInRank(rankId, source, page, limit);
    }

    public static CommonResult<NetMusicInfo> getMusicInfoInUser(int recordType, NetUserInfo userInfo, int page, int limit) {
        return DETAIL.getMusicInfoInUser(recordType, userInfo, page, limit);
    }

    public static CommonResult<NetMusicInfo> getSimilarSongs(NetMusicInfo musicInfo) {
        return DETAIL.getSimilarSongs(musicInfo);
    }

    public static CommonResult<NetPlaylistInfo> getUserPlaylists(NetCommentInfo commentInfo, int page, int limit) {
        return DETAIL.getUserPlaylists(commentInfo, page, limit);
    }

    public static CommonResult<NetAlbumInfo> getUserAlbums(NetCommentInfo commentInfo, int page, int limit) {
        return DETAIL.getUserAlbums(commentInfo, page, limit);
    }

    public static CommonResult<NetPlaylistInfo> getUserPlaylists(NetUserInfo userInfo, int page, int limit) {
        return DETAIL.getUserPlaylists(userInfo, page, limit);
    }

    public static CommonResult<NetAlbumInfo> getUserAlbums(NetUserInfo userInfo, int page, int limit) {
        return DETAIL.getUserAlbums(userInfo, page, limit);
    }

    public static CommonResult<NetRadioInfo> getUserRadios(NetUserInfo userInfo, int page, int limit) {
        return DETAIL.getUserRadios(userInfo, page, limit);
    }

    public static CommonResult<NetMvInfo> getUserVideos(NetUserInfo userInfo, int sortType, int page, int limit, String cursor) {
        return DETAIL.getUserVideos(userInfo, sortType, page, limit, cursor);
    }

    public static CommonResult<NetPlaylistInfo> getRelatedPlaylists(NetMusicInfo musicInfo) {
        return DETAIL.getRelatedPlaylists(musicInfo);
    }

    public static CommonResult<NetPlaylistInfo> getSimilarPlaylists(NetPlaylistInfo playlistInfo) {
        return DETAIL.getSimilarPlaylists(playlistInfo);
    }

    public static CommonResult<NetMvInfo> getRelatedMvs(NetMusicInfo musicInfo, int page, int limit) {
        return DETAIL.getRelatedMvs(musicInfo, page, limit);
    }

    public static CommonResult<NetMvInfo> getSimilarMvs(NetMvInfo mvInfo) {
        return DETAIL.getSimilarMvs(mvInfo);
    }

    public static CommonResult<NetMvInfo> getVideoEpisodes(NetMvInfo mvInfo, int page, int limit) {
        return DETAIL.getVideoEpisodes(mvInfo, page, limit);
    }

    public static CommonResult<NetAlbumInfo> getSimilarAlbums(NetAlbumInfo albumInfo) {
        return DETAIL.getSimilarAlbums(albumInfo);
    }

    public static CommonResult<NetArtistInfo> getSimilarArtists(NetArtistInfo artistInfo) {
        return DETAIL.getSimilarArtists(artistInfo);
    }

    public static CommonResult<NetUserInfo> getPlaylistSubscribers(NetPlaylistInfo playlistInfo, int page, int limit) {
        return DETAIL.getPlaylistSubscribers(playlistInfo, page, limit);
    }

    public static CommonResult<NetUserInfo> getArtistFans(NetArtistInfo artistInfo, int page, int limit) {
        return DETAIL.getArtistFans(artistInfo, page, limit);
    }

    public static CommonResult<NetArtistInfo> getArtistBuddies(NetArtistInfo artistInfo, int page, int limit) {
        return DETAIL.getArtistBuddies(artistInfo, page, limit);
    }

    public static CommonResult<NetRadioInfo> getArtistRadios(NetArtistInfo artistInfo, int page, int limit) {
        return DETAIL.getArtistRadios(artistInfo, page, limit);
    }

    public static CommonResult<NetUserInfo> getRadioSubscribers(NetRadioInfo radioInfo, int page, int limit) {
        return DETAIL.getRadioSubscribers(radioInfo, page, limit);
    }

    public static CommonResult<NetRadioInfo> getRecRadios(NetMusicInfo musicInfo) {
        return RECOMMEND.getRecRadios(musicInfo);
    }

    public static CommonResult<NetRadioInfo> getSimilarRadios(NetRadioInfo radioInfo) {
        return DETAIL.getSimilarRadios(radioInfo);
    }

    public static CommonResult<NetArtistInfo> getRadioArtists(NetRadioInfo radioInfo) {
        return DETAIL.getRadioArtists(radioInfo);
    }

    public static CommonResult<NetUserInfo> getUserInfo(int source, String id) {
        return DETAIL.getUserInfo(source, id);
    }

    public static CommonResult<NetUserInfo> getUserFollows(NetUserInfo userInfo, int page, int limit) {
        return DETAIL.getUserFollows(userInfo, page, limit);
    }

    public static CommonResult<NetUserInfo> getUserFans(NetUserInfo userInfo, int page, int limit) {
        return DETAIL.getUserFans(userInfo, page, limit);
    }

    public static void fillLyric(NetMusicInfo musicInfo) {
        DETAIL.fillLyric(musicInfo);
    }
}
