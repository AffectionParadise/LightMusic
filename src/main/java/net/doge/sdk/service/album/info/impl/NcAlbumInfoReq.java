package net.doge.sdk.service.album.info.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.infra.http.constant.Method;
import net.doge.playback.AudioQuality;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.core.time.TimeUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class NcAlbumInfoReq {
    private static final class Holder {
        static final NcAlbumInfoReq INSTANCE = new NcAlbumInfoReq();
    }

    private NcAlbumInfoReq() {
    }

    public static NcAlbumInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 专辑信息 API (网易云)
    private final String ALBUM_DETAIL_NC_API = "https://music.163.com/weapi/v1/album/%s";

    /**
     * 根据专辑 id 获取专辑
     */
    public CommonResult<NetAlbumInfo> getAlbumInfo(String id) {
        List<NetAlbumInfo> res = new ArrayList<>();
        Integer t = 1;

        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String albumInfoBody = SdkCommon.ncRequest(Method.POST, String.format(ALBUM_DETAIL_NC_API, id), "{}", options)
                .executeAsStr();
        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
        JSONObject albumJson = albumInfoJson.getJSONObject("album");

        String albumId = albumJson.getString("id");
        String name = albumJson.getString("name");
        ArtistCredits albumJsonCredits = SdkUtil.parseArtists(albumJson);
        String artist = albumJsonCredits.names;
        String artistId = albumJsonCredits.ids;
        String publishTime = TimeUtil.msToDate(albumJson.getLong("publishTime"));
        String coverImgThumbUrl = albumJson.getString("picUrl");
        Integer songNum = albumJson.getIntValue("size");

        NetAlbumInfo albumInfo = new NetAlbumInfo();
        albumInfo.setId(albumId);
        albumInfo.setName(name);
        albumInfo.setArtist(artist);
        albumInfo.setArtistId(artistId);
        albumInfo.setPublishTime(publishTime);
        albumInfo.setCoverImgThumbUrl(coverImgThumbUrl);
        albumInfo.setSongNum(songNum);
        SdkTasks.loadImage(() -> {
            BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
            albumInfo.setCoverImgThumb(coverImgThumb);
        });

        res.add(albumInfo);

        return new CommonResult<>(res, t);
    }

    /**
     * 根据专辑 id 补全专辑信息(包括封面图、描述)
     */
    public void fillAlbumInfo(NetAlbumInfo albumInfo) {
        String id = albumInfo.getId();
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String albumInfoBody = SdkCommon.ncRequest(Method.POST, String.format(ALBUM_DETAIL_NC_API, id), "{}", options)
                .executeAsStr();
        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
        JSONObject albumJson = albumInfoJson.getJSONObject("album");

        String coverImgUrl = albumJson.getString("picUrl");
        String description = albumJson.getString("description");
        if (!albumInfo.hasSongNum()) albumInfo.setSongNum(albumJson.getIntValue("size"));
        if (!albumInfo.hasPublishTime())
            albumInfo.setPublishTime(TimeUtil.msToDate(albumJson.getLong("publishTime")));

        if (!albumInfo.hasCoverImgUrl()) albumInfo.setCoverImgUrl(coverImgUrl);
        SdkTasks.loadImage(() -> albumInfo.setCoverImg(SdkUtil.getImageFromUrl(coverImgUrl)));
        albumInfo.setDescription(description);
    }

    /**
     * 根据专辑 id 获取里面歌曲的粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInAlbum(NetAlbumInfo albumInfo, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        String id = albumInfo.getId();
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String albumInfoBody = SdkCommon.ncRequest(Method.POST, String.format(ALBUM_DETAIL_NC_API, id), "{}", options)
                .executeAsStr();
        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
        JSONArray songArray = albumInfoJson.getJSONArray("songs");
        total = songArray.size();
        for (int i = (page - 1) * limit, len = Math.min(songArray.size(), page * limit); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);
            JSONObject albumJson = SdkUtil.optionalObject(songJson, "al");

            String songId = songJson.getString("id");
            String name = songJson.getString("name").trim();
            ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
            String artist = songJsonCredits.names;
            String artistId = songJsonCredits.ids;
            String albumName = albumJson.getString("name");
            String albumId = albumJson.getString("id");
            Double duration = songJson.getDouble("dt") / 1000;
            String mvId = songJson.getString("mv");
            int qualityType = AudioQuality.UNKNOWN;
            if (JsonUtil.notEmpty(songJson.getJSONObject("hr"))) qualityType = AudioQuality.HR;
            else if (JsonUtil.notEmpty(songJson.getJSONObject("sq"))) qualityType = AudioQuality.SQ;
            else if (JsonUtil.notEmpty(songJson.getJSONObject("h"))) qualityType = AudioQuality.HQ;
            else if (JsonUtil.notEmpty(songJson.getJSONObject("m"))) qualityType = AudioQuality.MQ;
            else if (JsonUtil.notEmpty(songJson.getJSONObject("l"))) qualityType = AudioQuality.LQ;
            String albumThumbUrl = TrackCover.netease(songJson, albumJson);
            if (albumThumbUrl == null)
                albumThumbUrl = TrackCover.first(SdkUtil.optionalObject(albumInfoJson, "album"), "picUrl");
            albumThumbUrl = TrackCover.fallback(albumThumbUrl, albumInfo.getCoverImgThumbUrl(), albumInfo.getCoverImgUrl());

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setId(songId);
            musicInfo.setName(name);
            musicInfo.setArtist(artist);
            musicInfo.setArtistId(artistId);
            musicInfo.setAlbumName(albumName);
            musicInfo.setAlbumId(albumId);
            musicInfo.setAlbumThumbUrl(albumThumbUrl);
            musicInfo.setDuration(duration);
            musicInfo.setMvId(mvId);
            musicInfo.setQualityType(qualityType);

            res.add(musicInfo);
        }

        return new CommonResult<>(res, total);
    }
}
