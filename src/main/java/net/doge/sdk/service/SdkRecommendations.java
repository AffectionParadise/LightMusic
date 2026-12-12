package net.doge.sdk.service;

import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.recommend.Recommendations;
import net.doge.sdk.service.album.rcmd.NewAlbumReq;
import net.doge.sdk.service.album.tag.NewAlbumTagReq;
import net.doge.sdk.service.artist.rcmd.ArtistListReq;
import net.doge.sdk.service.artist.tag.ArtistTagReq;
import net.doge.sdk.service.motto.MottoReq;
import net.doge.sdk.service.music.menu.MusicMenuReq;
import net.doge.sdk.service.music.rcmd.HotMusicRecommendReq;
import net.doge.sdk.service.music.rcmd.NewMusicReq;
import net.doge.sdk.service.music.rcmd.RecommendProgramReq;
import net.doge.sdk.service.music.tag.HotSongTagReq;
import net.doge.sdk.service.music.tag.NewSongTagReq;
import net.doge.sdk.service.music.tag.ProgramTagReq;
import net.doge.sdk.service.mv.rcmd.RecommendMvReq;
import net.doge.sdk.service.mv.tag.MvTagReq;
import net.doge.sdk.service.playlist.rcmd.HighQualityPlaylistReq;
import net.doge.sdk.service.playlist.rcmd.RecommendPlaylistReq;
import net.doge.sdk.service.playlist.tag.HotPlaylistTagReq;
import net.doge.sdk.service.playlist.tag.RecPlaylistTagReq;
import net.doge.sdk.service.radio.rcmd.HotRadioReq;
import net.doge.sdk.service.radio.rcmd.NewRadioReq;
import net.doge.sdk.service.radio.tag.HotRadioTagReq;
import net.doge.sdk.service.rank.fetch.RankFetchReq;

// 推荐、榜单与分类标签的 SDK 适配。
public final class SdkRecommendations implements Recommendations {
    @Override
    public void initRecPlaylistTag() {
        RecPlaylistTagReq.getInstance().initRecPlaylistTag();
    }

    @Override
    public void initPlaylistTag() {
        HotPlaylistTagReq.getInstance().initHotPlaylistTag();
    }

    @Override
    public void initHotSongTag() {
        HotSongTagReq.getInstance().initHotSongTag();
    }

    @Override
    public void initNewSongTag() {
        NewSongTagReq.getInstance().initNewSongTag();
    }

    @Override
    public void initNewAlbumTag() {
        NewAlbumTagReq.getInstance().initNewAlbumTag();
    }

    @Override
    public void initArtistTag() {
        ArtistTagReq.getInstance().initArtistTag();
    }

    @Override
    public void initRadioTag() {
        HotRadioTagReq.getInstance().initRadioTag();
    }

    @Override
    public void initProgramTag() {
        ProgramTagReq.getInstance().initProgramTag();
    }

    @Override
    public void initMvTag() {
        MvTagReq.getInstance().initMvTag();
    }

    @Override
    public String getMotto() {
        return MottoReq.getInstance().getMotto();
    }

    @Override
    public CommonResult<NetRankInfo> getRanks(int src) {
        return RankFetchReq.getInstance().getRanks(src);
    }

    @Override
    public CommonResult<NetPlaylistInfo> getRecommendPlaylists(int src, String tag, int page, int limit) {
        return RecommendPlaylistReq.getInstance().getRecommendPlaylists(src, tag, page, limit);
    }

    @Override
    public CommonResult<NetPlaylistInfo> getHighQualityPlaylists(int src, String tag, int page, int limit) {
        return HighQualityPlaylistReq.getInstance().getHighQualityPlaylists(src, tag, page, limit);
    }

    @Override
    public CommonResult<NetArtistInfo> getArtistLists(int src, String tag, int page, int limit) {
        return ArtistListReq.getInstance().getArtistLists(src, tag, page, limit);
    }

    @Override
    public CommonResult<NetRadioInfo> getNewRadios(int src, int page, int limit) {
        return NewRadioReq.getInstance().getNewRadios(src, page, limit);
    }

    @Override
    public CommonResult<NetRadioInfo> getHotRadios(int src, String tag, int page, int limit) {
        return HotRadioReq.getInstance().getHotRadios(src, tag, page, limit);
    }

    @Override
    public CommonResult<NetMusicInfo> getRecommendPrograms(int src, String tag, int page, int limit) {
        return RecommendProgramReq.getInstance().getRecommendPrograms(src, tag, page, limit);
    }

    @Override
    public CommonResult<NetMusicInfo> getHotMusicRecommend(int src, String tag, int page, int limit) {
        return HotMusicRecommendReq.getInstance().getHotMusicRecommend(src, tag, page, limit);
    }

    @Override
    public CommonResult<NetMusicInfo> getNewMusic(int src, String tag, int page, int limit) {
        return NewMusicReq.getInstance().getNewMusic(src, tag, page, limit);
    }

    @Override
    public CommonResult<NetAlbumInfo> getNewAlbums(int src, String tag, int page, int limit) {
        return NewAlbumReq.getInstance().getNewAlbums(src, tag, page, limit);
    }

    @Override
    public CommonResult<NetMvInfo> getRecommendMvs(int src, String tag, int page, int limit) {
        return RecommendMvReq.getInstance().getRecommendMvs(src, tag, page, limit);
    }

    @Override
    public CommonResult<NetRadioInfo> getRecRadios(NetMusicInfo musicInfo) {
        return MusicMenuReq.getInstance().getRecRadios(musicInfo);
    }
}
