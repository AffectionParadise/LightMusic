package net.doge.sdk.service.playlist.info.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.playback.AudioQuality;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KwPlaylistInfoReq {
    private static final class Holder {
        static final KwPlaylistInfoReq INSTANCE = new KwPlaylistInfoReq();
    }

    private KwPlaylistInfoReq() {
    }

    public static KwPlaylistInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌单信息 API (酷我)
//    private final String PLAYLIST_DETAIL_KW_API = "https://kuwo.cn/api/www/playlist/playListInfo?pid=%s&pn=%s&rn=%s&httpsStatus=1";
    private final String PLAYLIST_DETAIL_KW_API = "http://nplserver.kuwo.cn/pl.svc";

    /**
     * 根据歌单 id 获取歌单
     */
    public CommonResult<NetPlaylistInfo> getPlaylistInfo(String id) {
        List<NetPlaylistInfo> res = new ArrayList<>();
        Integer t = 1;

        //            String playlistInfoBody = SdkCommon.kwRequest(String.format(PLAYLIST_DETAIL_KW_API, id, 1, 1))
//                    .executeAsync()
//                    .body();
//            JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
//            JSONObject playlistJson = playlistInfoJson.getJSONObject("data");
//            if (JsonUtil.notEmpty(playlistJson)) {
//                String playlistId = playlistJson.getString("id");
//                String name = playlistJson.getString("name");
//                String creator = playlistJson.getString("userName");
//                Long playCount = playlistJson.getLong("listencnt");
//                Integer trackCount = playlistJson.getIntValue("total");
//                String coverImgThumbUrl = playlistJson.getString("img");
//
//                NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
//                playlistInfo.setSource(NetMusicSource.KW);
//                playlistInfo.setId(playlistId);
//                playlistInfo.setName(name);
//                playlistInfo.setCreator(creator);
//                playlistInfo.setTrackCount(trackCount);
//                playlistInfo.setPlayCount(playCount);
//                playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
//                SdkTasks.loadImage(() -> {
//                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
//                    playlistInfo.setCoverImgThumb(coverImgThumb);
//                });
//
//                res.add(playlistInfo);
//            }

        String playlistInfoBody = buildPlaylistDetailRequest(id, 0, 1)
                .executeAsStr();
        JSONObject playlistJson = JSONObject.parseObject(playlistInfoBody);
        if (JsonUtil.notEmpty(playlistJson)) {
            String playlistId = playlistJson.getString("id");
            String name = playlistJson.getString("title");
            String creator = playlistJson.getString("uname");
            String creatorId = playlistJson.getString("uid");
            Long playCount = playlistJson.getLong("playnum");
            Integer trackCount = playlistJson.getIntValue("total");
            String coverImgThumbUrl = playlistJson.getString("pic");

            NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
            playlistInfo.setSource(NetResourceSource.KW);
            playlistInfo.setId(playlistId);
            playlistInfo.setName(name);
            playlistInfo.setCreator(creator);
            playlistInfo.setCreatorId(creatorId);
            playlistInfo.setTrackCount(trackCount);
            playlistInfo.setPlayCount(playCount);
            playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            SdkTasks.loadImage(() -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                playlistInfo.setCoverImgThumb(coverImgThumb);
            });

            res.add(playlistInfo);
        }

        return new CommonResult<>(res, t);
    }

    /**
     * 根据歌单 id 补全歌单信息(包括封面图、描述)
     */
    public void fillPlaylistInfo(NetPlaylistInfo playlistInfo) {
        String id = playlistInfo.getId();
        //            String playlistInfoBody = SdkCommon.kwRequest(String.format(PLAYLIST_DETAIL_KW_API, id, 1, 1))
//                    .executeAsync()
//                    .body();
//            JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
//            JSONObject data = playlistInfoJson.getJSONObject("data");
//
//            String coverImgUrl = data.getString("img500");
//            String description = data.getString("info");
//
//            if (!playlistInfo.hasCoverImgUrl()) playlistInfo.setCoverImgUrl(coverImgUrl);
//            SdkTasks.loadImage(() -> playlistInfo.setCoverImg(SdkUtil.getImageFromUrl(coverImgUrl)));
//            playlistInfo.setDescription(description);
//            if (!playlistInfo.hasTag()) playlistInfo.setTag(data.getString("tag").replace(",", "、"));

        String playlistInfoBody = buildPlaylistDetailRequest(id, 0, 1)
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(playlistInfoBody);

        String coverImgUrl = data.getString("pic");
        String description = data.getString("info");

        if (!playlistInfo.hasCoverImgUrl()) playlistInfo.setCoverImgUrl(coverImgUrl);
        SdkTasks.loadImage(() -> playlistInfo.setCoverImg(SdkUtil.getImageFromUrl(coverImgUrl)));
        playlistInfo.setDescription(description);
        if (!playlistInfo.hasTag()) playlistInfo.setTag(data.getString("tag").replace(",", "、"));
    }

    /**
     * 根据歌单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInPlaylist(NetPlaylistInfo playlistInfo, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        String id = playlistInfo.getId();
        //            String playlistInfoBody = SdkCommon.kwRequest(String.format(PLAYLIST_DETAIL_KW_API, id, page, limit))
//                    .executeAsync()
//                    .body();
//            JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
//            JSONObject data = playlistInfoJson.getJSONObject("data");
//            JSONArray songArray = data.getJSONArray("musicList");
//            total.set(data.getIntValue("total"));
//            for (int i = 0, len = songArray.size(); i < len; i++) {
//                JSONObject songJson = songArray.getJSONObject(i);
//
//                String songId = songJson.getString("rid");
//                String name = songJson.getString("name");
//                String artist = songJson.getString("artist").replace("&", "、");
//                String artistId = songJson.getString("artistid");
//                String albumName = songJson.getString("album");
//                String albumId = songJson.getString("albumid");
//                Double duration = songJson.getDouble("duration");
//                String mvId = songJson.getIntValue("hasmv") == 0 ? "" : songId;
//
//                NetMusicInfo musicInfo = new NetMusicInfo();
//                musicInfo.setSource(NetMusicSource.KW);
//                musicInfo.setId(songId);
//                musicInfo.setName(name);
//                musicInfo.setArtist(artist);
//                musicInfo.setArtistId(artistId);
//                musicInfo.setAlbumName(albumName);
//                musicInfo.setAlbumId(albumId);
//                musicInfo.setDuration(duration);
//                musicInfo.setMvId(mvId);
//
//                res.add(musicInfo);
//            }

        String playlistInfoBody = buildPlaylistDetailRequest(id, page - 1, limit)
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(playlistInfoBody);
        JSONArray songArray = data.getJSONArray("musiclist");
        total = data.getIntValue("total");
        for (int i = 0, len = songArray.size(); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String songId = songJson.getString("id");
            String name = songJson.getString("name");
            ArtistCredits credits = SdkUtil.parseArtists(songJson);
            String artist = credits.names.replace("&", "、");
            String artistId = credits.ids;
            String albumName = songJson.getString("album");
            String albumId = songJson.getString("albumid");
            Double duration = songJson.getDouble("duration");
            String mvId = songJson.getIntValue("hasmv") == 0 ? "" : songId;
            String formats = songJson.getString("formats");
            int qualityType = AudioQuality.UNKNOWN;
            if (formats.contains("HIRFLAC")) qualityType = AudioQuality.HR;
            else if (formats.contains("ALFLAC")) qualityType = AudioQuality.SQ;
            else if (formats.contains("MP3H")) qualityType = AudioQuality.HQ;
            else if (formats.contains("MP3128")) qualityType = AudioQuality.LQ;
            String albumThumbUrl = TrackCover.kuwo(songJson);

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

    private HttpRequest buildPlaylistDetailRequest(String id, int page, int limit) {
        Map<String, Object> params = new HashMap<>();
        params.put("op", "getlistinfo");
        params.put("pid", id);
        params.put("pn", page);
        params.put("rn", limit);
        params.put("encode", "utf8");
        params.put("keyset", "pl2012");
        params.put("identity", "kuwo");
        params.put("pcmp4", 1);
        params.put("vipver", "MUSIC_9.0.5.0_W1");
        params.put("newver", 1);
        return HttpRequest.get(PLAYLIST_DETAIL_KW_API)
                .queryParams(params);
    }
}
