package net.doge.sdk.service.album.info.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.playback.AudioQuality;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KwAlbumInfoReq {
    private static final class Holder {
        static final KwAlbumInfoReq INSTANCE = new KwAlbumInfoReq();
    }

    private KwAlbumInfoReq() {
    }

    public static KwAlbumInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 专辑信息 API (酷我)
    private final String ALBUM_DETAIL_KW_API = "https://kuwo.cn/api/www/album/albumInfo";

    private HttpRequest buildAlbumInfoRequest(String id, int page, int limit) {
        Map<String, Object> params = new HashMap<>();
        params.put("albumId", id);
        params.put("pn", page);
        params.put("rn", limit);
        params.put("httpsStatus", 1);
        return SdkCommon.kwRequest(ALBUM_DETAIL_KW_API)
                .queryParams(params);
    }

    /**
     * 根据专辑 id 获取专辑
     */
    public CommonResult<NetAlbumInfo> getAlbumInfo(String id) {
        List<NetAlbumInfo> res = new ArrayList<>();
        Integer t = 1;

        String albumInfoBody = buildAlbumInfoRequest(id, 1, 1)
                .executeAsStr();
        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
        JSONObject albumJson = albumInfoJson.getJSONObject("data");

        String albumId = albumJson.getString("albumid");
        String name = albumJson.getString("album");
        ArtistCredits credits = SdkUtil.parseArtists(albumJson);
        String artist = credits.names.replace("&", "、");
        String artistId = credits.ids;
        String publishTime = albumJson.getString("releaseDate");
        String coverImgThumbUrl = albumJson.getString("pic");
        Integer songNum = albumJson.getInteger("total");

        NetAlbumInfo albumInfo = new NetAlbumInfo();
        albumInfo.setSource(NetResourceSource.KW);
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
        String albumInfoBody = buildAlbumInfoRequest(id, 1, 1)
                .executeAsStr();
        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
        JSONObject data = albumInfoJson.getJSONObject("data");

        if (JsonUtil.notEmpty(data)) {
            String coverImgUrl = data.getString("pic");
            String description = data.getString("albuminfo");
            Integer songNum = data.getIntValue("total");

            if (!albumInfo.hasCoverImgUrl()) albumInfo.setCoverImgUrl(coverImgUrl);
            SdkTasks.loadImage(() -> albumInfo.setCoverImg(SdkUtil.getImageFromUrl(coverImgUrl)));
            albumInfo.setDescription(description);
            albumInfo.setSongNum(songNum);
        }
    }

    /**
     * 根据专辑 id 获取里面歌曲的粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInAlbum(NetAlbumInfo albumInfo, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        String id = albumInfo.getId();
        String albumInfoBody = buildAlbumInfoRequest(id, page, limit)
                .executeAsStr();
        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
        JSONObject data = albumInfoJson.getJSONObject("data");
        total = data.getIntValue("total");
        JSONArray songArray = data.getJSONArray("musicList");
        for (int i = 0, len = songArray.size(); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String songId = songJson.getString("rid");
            String name = songJson.getString("name");
            ArtistCredits credits = SdkUtil.parseArtists(songJson);
            String artist = credits.names.replace("&", "、");
            String artistId = credits.ids;
            String albumName = songJson.getString("album");
            String albumId = songJson.getString("albumid");
            Double duration = songJson.getDouble("duration");
            String mvId = songJson.getIntValue("hasmv") == 0 ? "" : songId;
            int qualityType;
            if (songJson.getBoolean("hasLossless")) qualityType = AudioQuality.SQ;
            else qualityType = AudioQuality.HQ;
            String albumThumbUrl = TrackCover.kuwo(songJson);
            if (albumThumbUrl == null) albumThumbUrl = TrackCover.kuwo(data);
            albumThumbUrl = TrackCover.fallback(albumThumbUrl, albumInfo.getCoverImgThumbUrl(), albumInfo.getCoverImgUrl());

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.KW);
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
