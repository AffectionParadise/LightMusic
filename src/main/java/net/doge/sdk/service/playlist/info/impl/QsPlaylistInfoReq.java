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

public class QsPlaylistInfoReq {
    private static final class Holder {
        static final QsPlaylistInfoReq INSTANCE = new QsPlaylistInfoReq();
    }

    private QsPlaylistInfoReq() {
    }

    public static QsPlaylistInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌单信息 API (汽水)
    private final String PLAYLIST_DETAIL_QS_API = "https://api.qishui.com/luna/pc/playlist/detail";

    private HttpRequest buildPlaylistDetailRequest(String id) {
        Map<String, Object> params = new HashMap<>();
        params.put("playlist_id", id);
        return HttpRequest.get(PLAYLIST_DETAIL_QS_API)
                .queryParams(params);
    }

    /**
     * 根据歌单 id 获取歌单
     */
    public CommonResult<NetPlaylistInfo> getPlaylistInfo(String id) {
        List<NetPlaylistInfo> res = new ArrayList<>();
        Integer t = 1;

        String playlistInfoBody = buildPlaylistDetailRequest(id)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONObject playlistJson = playlistInfoJson.getJSONObject("playlist");
        if (JsonUtil.notEmpty(playlistJson)) {
            JSONObject owner = playlistJson.getJSONObject("owner");
            JSONObject stats = playlistJson.getJSONObject("stats");

            String playlistId = playlistJson.getString("id");
            String playlistName = playlistJson.getString("title");
            String creator = JsonUtil.isEmpty(owner) ? "" : owner.getString("nickname");
            String creatorId = JsonUtil.isEmpty(owner) ? "" : owner.getString("id");
            Long playCount = stats.getLong("count_visible");
            Integer trackCount = playlistJson.getIntValue("count_tracks");
            String coverImgThumbUrl = SdkUtil.parseQsCoverImgUrl(playlistJson);

            NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
            playlistInfo.setSource(NetResourceSource.QS);
            playlistInfo.setId(playlistId);
            playlistInfo.setName(playlistName);
            playlistInfo.setCreator(creator);
            playlistInfo.setCreatorId(creatorId);
            playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            playlistInfo.setPlayCount(playCount);
            playlistInfo.setTrackCount(trackCount);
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
        String playlistInfoBody = buildPlaylistDetailRequest(id)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONObject playlistJson = playlistInfoJson.getJSONObject("playlist");

        String coverImgUrl = SdkUtil.parseQsCoverImgUrl(playlistJson);

        if (!playlistInfo.hasCoverImgUrl()) playlistInfo.setCoverImgUrl(coverImgUrl);
        SdkTasks.loadImage(() -> playlistInfo.setCoverImg(SdkUtil.getImageFromUrl(coverImgUrl)));
        playlistInfo.setDescription("");
        playlistInfo.setTag("");
    }

    /**
     * 根据歌单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInPlaylist(NetPlaylistInfo playlistInfo, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        String id = playlistInfo.getId();
        String playlistInfoBody = buildPlaylistDetailRequest(id)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONArray songArray = playlistInfoJson.getJSONArray("media_resources");
        total = songArray.size();
        for (int i = (page - 1) * limit, len = Math.min(songArray.size(), page * limit); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i).getJSONObject("entity").getJSONObject("track_wrapper").getJSONObject("track");
            JSONObject albumJson = SdkUtil.optionalObject(songJson, "album");

            String songId = songJson.getString("id");
            String songName = songJson.getString("name");
            ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
            String artist = songJsonCredits.names;
            String artistId = songJsonCredits.ids;
            String albumName = albumJson.getString("name");
            String albumId = albumJson.getString("id");
            Double duration = songJson.getDouble("duration") / 1000;
            int qualityType = AudioQuality.UNKNOWN;
            JSONArray bitRates = songJson.getJSONArray("bit_rates");
            if (JsonUtil.hasObject(bitRates, "quality", "hi_res"))
                qualityType = AudioQuality.HR;
            else if (JsonUtil.hasObject(bitRates, "quality", "lossless"))
                qualityType = AudioQuality.SQ;
            else if (JsonUtil.hasObject(bitRates, "quality", "highest"))
                qualityType = AudioQuality.HQ;
            else if (JsonUtil.hasObject(bitRates, "quality", "higher"))
                qualityType = AudioQuality.MQ;
            else if (JsonUtil.hasObject(bitRates, "quality", "medium"))
                qualityType = AudioQuality.LQ;
            String albumThumbUrl = TrackCover.qishui(songJson);
            if (albumThumbUrl == null) albumThumbUrl = TrackCover.qishui(albumJson);

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.QS);
            musicInfo.setId(songId);
            musicInfo.setName(songName);
            musicInfo.setArtist(artist);
            musicInfo.setArtistId(artistId);
            musicInfo.setAlbumName(albumName);
            musicInfo.setAlbumId(albumId);
            musicInfo.setAlbumThumbUrl(albumThumbUrl);
            musicInfo.setDuration(duration);
            musicInfo.setQualityType(qualityType);

            res.add(musicInfo);
        }

        return new CommonResult<>(res, total);
    }
}
