package net.doge.sdk.service;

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
import net.doge.sdk.service.album.info.AlbumInfoReq;
import net.doge.sdk.service.album.menu.AlbumMenuReq;
import net.doge.sdk.service.artist.info.ArtistInfoReq;
import net.doge.sdk.service.artist.menu.ArtistMenuReq;
import net.doge.sdk.service.comment.CommentReq;
import net.doge.sdk.service.music.info.MusicInfoReq;
import net.doge.sdk.service.music.menu.MusicMenuReq;
import net.doge.sdk.service.mv.info.MvInfoReq;
import net.doge.sdk.service.mv.menu.MvMenuReq;
import net.doge.sdk.service.playlist.info.PlaylistInfoReq;
import net.doge.sdk.service.playlist.menu.PlaylistMenuReq;
import net.doge.sdk.service.radio.info.RadioInfoReq;
import net.doge.sdk.service.radio.menu.RadioMenuReq;
import net.doge.sdk.service.rank.info.RankInfoReq;
import net.doge.sdk.service.sheet.SheetReq;
import net.doge.sdk.service.user.info.UserInfoReq;
import net.doge.sdk.service.user.menu.UserMenuReq;

// 资源详情与关联查询的 SDK 适配。
public final class SdkResourceDetails implements ResourceDetails {
    @Override
    public void fillMusicInfo(NetMusicInfo musicInfo) {
        MusicInfoReq.getInstance().fillMusicInfo(musicInfo);
    }

    @Override
    public CommonResult<NetCommentInfo> getComments(NetResource resource, String type, int page, int limit, String cursor) {
        return CommentReq.getInstance().getComments(resource, type, page, limit, cursor);
    }

    @Override
    public CommonResult<NetSheetInfo> getSheets(NetMusicInfo musicInfo) {
        return SheetReq.getInstance().getSheets(musicInfo);
    }

    @Override
    public CommonResult<String> getSheetImgUrls(NetSheetInfo sheetInfo) {
        return SheetReq.getInstance().getSheetImgUrls(sheetInfo);
    }

    @Override
    public CommonResult<String> getAlbumImgUrls(NetAlbumInfo albumInfo, int page, int limit, String cursor) {
        return AlbumMenuReq.getInstance().getAlbumImgUrls(albumInfo, page, limit, cursor);
    }

    @Override
    public CommonResult<String> getArtistImgUrls(NetArtistInfo artistInfo, int page) {
        return ArtistMenuReq.getInstance().getArtistImgUrls(artistInfo, page);
    }

    @Override
    public CommonResult<String> getRadioImgUrls(NetRadioInfo radioInfo, int page) {
        return RadioInfoReq.getInstance().getRadioImgUrls(radioInfo, page);
    }

    @Override
    public CommonResult<String> getRadioPosterUrls(NetRadioInfo radioInfo, int page) {
        return RadioInfoReq.getInstance().getRadioPosterUrls(radioInfo, page);
    }

    @Override
    public void preloadPlaylistInfo(NetPlaylistInfo playlistInfo) {
        PlaylistInfoReq.getInstance().preloadPlaylistInfo(playlistInfo);
    }

    @Override
    public CommonResult<NetPlaylistInfo> getPlaylistInfo(int source, String id) {
        return PlaylistInfoReq.getInstance().getPlaylistInfo(source, id);
    }

    @Override
    public void fillPlaylistInfo(NetPlaylistInfo playlistInfo) {
        PlaylistInfoReq.getInstance().fillPlaylistInfo(playlistInfo);
    }

    @Override
    public void preloadAlbumInfo(NetAlbumInfo albumInfo) {
        AlbumInfoReq.getInstance().preloadAlbumInfo(albumInfo);
    }

    @Override
    public CommonResult<NetAlbumInfo> getAlbumInfo(int source, String id) {
        return AlbumInfoReq.getInstance().getAlbumInfo(source, id);
    }

    @Override
    public void fillAlbumInfo(NetAlbumInfo albumInfo) {
        AlbumInfoReq.getInstance().fillAlbumInfo(albumInfo);
    }

    @Override
    public void preloadArtistInfo(NetArtistInfo artistInfo) {
        ArtistInfoReq.getInstance().preloadArtistInfo(artistInfo);
    }

    @Override
    public CommonResult<NetArtistInfo> getArtistInfo(int source, String id) {
        return ArtistInfoReq.getInstance().getArtistInfo(source, id);
    }

    @Override
    public void fillArtistInfo(NetArtistInfo artistInfo) {
        ArtistInfoReq.getInstance().fillArtistInfo(artistInfo);
    }

    @Override
    public void preloadRadioInfo(NetRadioInfo radioInfo) {
        RadioInfoReq.getInstance().preloadRadioInfo(radioInfo);
    }

    @Override
    public CommonResult<NetRadioInfo> getRadioInfo(int source, String id) {
        return RadioInfoReq.getInstance().getRadioInfo(source, id);
    }

    @Override
    public void fillRadioInfo(NetRadioInfo radioInfo) {
        RadioInfoReq.getInstance().fillRadioInfo(radioInfo);
    }

    @Override
    public void preloadMvInfo(NetMvInfo mvInfo) {
        MvInfoReq.getInstance().preloadMvInfo(mvInfo);
    }

    @Override
    public void fillMvInfo(NetMvInfo mvInfo, boolean forDownload) {
        MvInfoReq.getInstance().fillMvInfo(mvInfo, forDownload);
    }

    @Override
    public void fillMvDetail(NetMvInfo mvInfo) {
        MvInfoReq.getInstance().fillMvDetail(mvInfo);
    }

    @Override
    public void preloadRankInfo(NetRankInfo rankInfo) {
        RankInfoReq.getInstance().preloadRankInfo(rankInfo);
    }

    @Override
    public void fillRankInfo(NetRankInfo rankInfo) {
        RankInfoReq.getInstance().fillRankInfo(rankInfo);
    }

    @Override
    public void preloadUserInfo(NetUserInfo userInfo) {
        UserInfoReq.getInstance().preloadUserInfo(userInfo);
    }

    @Override
    public void fillUserInfo(NetUserInfo userInfo) {
        UserInfoReq.getInstance().fillUserInfo(userInfo);
    }

    @Override
    public void fillResourceInfo(NetResource item) {
        if (item instanceof NetPlaylistInfo) fillPlaylistInfo((NetPlaylistInfo) item);
        else if (item instanceof NetAlbumInfo) fillAlbumInfo((NetAlbumInfo) item);
        else if (item instanceof NetArtistInfo) fillArtistInfo((NetArtistInfo) item);
        else if (item instanceof NetRadioInfo) fillRadioInfo((NetRadioInfo) item);
        else if (item instanceof NetRankInfo) fillRankInfo((NetRankInfo) item);
        else if (item instanceof NetUserInfo) fillUserInfo((NetUserInfo) item);
        else throw new IllegalArgumentException("Unsupported resource: " + item.getClass());
    }

    @Override
    public CommonResult<NetMusicInfo> getMusicInfoInResource(NetResource item, int order, int page, int limit) {
        if (item instanceof NetPlaylistInfo) return getMusicInfoInPlaylist((NetPlaylistInfo) item, page, limit);
        if (item instanceof NetAlbumInfo) return getMusicInfoInAlbum((NetAlbumInfo) item, page, limit);
        if (item instanceof NetArtistInfo) return getMusicInfoInArtist((NetArtistInfo) item, page, limit);
        if (item instanceof NetRadioInfo) return getMusicInfoInRadio((NetRadioInfo) item, order, page, limit);
        if (item instanceof NetRankInfo)
            return getMusicInfoInRank(((NetRankInfo) item).getId(), item.getSource(), page, limit);
        if (item instanceof NetUserInfo) return getMusicInfoInUser(order, (NetUserInfo) item, page, limit);
        throw new IllegalArgumentException("Unsupported resource: " + item.getClass());
    }

    @Override
    public CommonResult<NetMusicInfo> getMusicInfoInPlaylist(NetPlaylistInfo playlistInfo, int page, int limit) {
        return PlaylistInfoReq.getInstance().getMusicInfoInPlaylist(playlistInfo, page, limit);
    }

    @Override
    public CommonResult<NetMusicInfo> getMusicInfoInAlbum(NetAlbumInfo albumInfo, int page, int limit) {
        return AlbumInfoReq.getInstance().getMusicInfoInAlbum(albumInfo, page, limit);
    }

    @Override
    public CommonResult<NetMusicInfo> getMusicInfoInArtist(NetArtistInfo artistInfo, int page, int limit) {
        return ArtistInfoReq.getInstance().getMusicInfoInArtist(artistInfo, page, limit);
    }

    @Override
    public CommonResult<NetAlbumInfo> getAlbumInfoInArtist(NetArtistInfo artistInfo, int page, int limit) {
        return ArtistMenuReq.getInstance().getAlbumInfoInArtist(artistInfo, page, limit);
    }

    @Override
    public CommonResult<NetMvInfo> getMvInfoInArtist(NetArtistInfo artistInfo, int page, int limit) {
        return ArtistMenuReq.getInstance().getMvInfoInArtist(artistInfo, page, limit);
    }

    @Override
    public CommonResult<NetMusicInfo> getMusicInfoInRadio(NetRadioInfo radioInfo, int sortType, int page, int limit) {
        return RadioInfoReq.getInstance().getMusicInfoInRadio(radioInfo, sortType, page, limit);
    }

    @Override
    public CommonResult<NetMusicInfo> getMusicInfoInRank(String rankId, int source, int page, int limit) {
        return RankInfoReq.getInstance().getMusicInfoInRank(rankId, source, page, limit);
    }

    @Override
    public CommonResult<NetMusicInfo> getMusicInfoInUser(int recordType, NetUserInfo userInfo, int page, int limit) {
        return UserInfoReq.getInstance().getMusicInfoInUser(recordType, userInfo, page, limit);
    }

    @Override
    public CommonResult<NetMusicInfo> getSimilarSongs(NetMusicInfo musicInfo) {
        return MusicMenuReq.getInstance().getSimilarSongs(musicInfo);
    }

    @Override
    public CommonResult<NetPlaylistInfo> getUserPlaylists(NetCommentInfo commentInfo, int page, int limit) {
        return UserMenuReq.getInstance().getUserPlaylists(commentInfo, page, limit);
    }

    @Override
    public CommonResult<NetAlbumInfo> getUserAlbums(NetCommentInfo commentInfo, int page, int limit) {
        return UserMenuReq.getInstance().getUserAlbums(commentInfo, page, limit);
    }

    @Override
    public CommonResult<NetPlaylistInfo> getUserPlaylists(NetUserInfo userInfo, int page, int limit) {
        return UserMenuReq.getInstance().getUserPlaylists(userInfo, page, limit);
    }

    @Override
    public CommonResult<NetAlbumInfo> getUserAlbums(NetUserInfo userInfo, int page, int limit) {
        return UserMenuReq.getInstance().getUserAlbums(userInfo, page, limit);
    }

    @Override
    public CommonResult<NetRadioInfo> getUserRadios(NetUserInfo userInfo, int page, int limit) {
        return UserMenuReq.getInstance().getUserRadios(userInfo, page, limit);
    }

    @Override
    public CommonResult<NetMvInfo> getUserVideos(NetUserInfo userInfo, int sortType, int page, int limit, String cursor) {
        return UserMenuReq.getInstance().getUserVideos(userInfo, sortType, page, limit, cursor);
    }

    @Override
    public CommonResult<NetPlaylistInfo> getRelatedPlaylists(NetMusicInfo musicInfo) {
        return MusicMenuReq.getInstance().getRelatedPlaylists(musicInfo);
    }

    @Override
    public CommonResult<NetPlaylistInfo> getSimilarPlaylists(NetPlaylistInfo playlistInfo) {
        return PlaylistMenuReq.getInstance().getSimilarPlaylists(playlistInfo);
    }

    @Override
    public CommonResult<NetMvInfo> getRelatedMvs(NetMusicInfo musicInfo, int page, int limit) {
        return MvMenuReq.getInstance().getRelatedMvs(musicInfo, page, limit);
    }

    @Override
    public CommonResult<NetMvInfo> getSimilarMvs(NetMvInfo mvInfo) {
        return MvMenuReq.getInstance().getSimilarMvs(mvInfo);
    }

    @Override
    public CommonResult<NetMvInfo> getVideoEpisodes(NetMvInfo mvInfo, int page, int limit) {
        return MvMenuReq.getInstance().getVideoEpisodes(mvInfo, page, limit);
    }

    @Override
    public CommonResult<NetAlbumInfo> getSimilarAlbums(NetAlbumInfo albumInfo) {
        return AlbumMenuReq.getInstance().getSimilarAlbums(albumInfo);
    }

    @Override
    public CommonResult<NetArtistInfo> getSimilarArtists(NetArtistInfo artistInfo) {
        return ArtistMenuReq.getInstance().getSimilarArtists(artistInfo);
    }

    @Override
    public CommonResult<NetUserInfo> getPlaylistSubscribers(NetPlaylistInfo playlistInfo, int page, int limit) {
        return PlaylistMenuReq.getInstance().getPlaylistSubscribers(playlistInfo, page, limit);
    }

    @Override
    public CommonResult<NetUserInfo> getArtistFans(NetArtistInfo artistInfo, int page, int limit) {
        return ArtistMenuReq.getInstance().getArtistFans(artistInfo, page, limit);
    }

    @Override
    public CommonResult<NetArtistInfo> getArtistBuddies(NetArtistInfo artistInfo, int page, int limit) {
        return ArtistMenuReq.getInstance().getArtistBuddies(artistInfo, page, limit);
    }

    @Override
    public CommonResult<NetRadioInfo> getArtistRadios(NetArtistInfo artistInfo, int page, int limit) {
        return ArtistMenuReq.getInstance().getArtistRadios(artistInfo, page, limit);
    }

    @Override
    public CommonResult<NetUserInfo> getRadioSubscribers(NetRadioInfo radioInfo, int page, int limit) {
        return RadioMenuReq.getInstance().getRadioSubscribers(radioInfo, page, limit);
    }

    @Override
    public CommonResult<NetRadioInfo> getSimilarRadios(NetRadioInfo radioInfo) {
        return RadioMenuReq.getInstance().getSimilarRadios(radioInfo);
    }

    @Override
    public CommonResult<NetArtistInfo> getRadioArtists(NetRadioInfo radioInfo) {
        return RadioMenuReq.getInstance().getRadioArtists(radioInfo);
    }

    @Override
    public CommonResult<NetUserInfo> getUserInfo(int source, String id) {
        return UserInfoReq.getInstance().getUserInfo(source, id);
    }

    @Override
    public CommonResult<NetUserInfo> getUserFollows(NetUserInfo userInfo, int page, int limit) {
        return UserMenuReq.getInstance().getUserFollows(userInfo, page, limit);
    }

    @Override
    public CommonResult<NetUserInfo> getUserFans(NetUserInfo userInfo, int page, int limit) {
        return UserMenuReq.getInstance().getUserFans(userInfo, page, limit);
    }

    @Override
    public void fillLyric(NetMusicInfo musicInfo) {
        MusicInfoReq.getInstance().fillLyric(musicInfo);
    }
}
