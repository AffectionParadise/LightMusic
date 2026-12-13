package net.doge.sdk.service.playlist.info.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.playback.AudioQuality;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class QiPlaylistInfoReq {
    private static final class Holder {
        static final QiPlaylistInfoReq INSTANCE = new QiPlaylistInfoReq();
    }

    private QiPlaylistInfoReq() {
    }

    public static QiPlaylistInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌单信息 API (千千)
    private final String PLAYLIST_DETAIL_QI_API = "https://music.91q.com/v1/tracklist/info";

    /**
     * 根据歌单 id 获取歌单
     */
    public CommonResult<NetPlaylistInfo> getPlaylistInfo(String id) {
        List<NetPlaylistInfo> res = new ArrayList<>();
        Integer t = 1;

        Map<String, Object> params = new TreeMap<>();
        params.put("id", id);
        params.put("pageNo", 1);
        params.put("pageSize", 1);
        String playlistInfoBody = SdkCommon.qiRequest(PLAYLIST_DETAIL_QI_API, params)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONObject playlistJson = playlistInfoJson.getJSONObject("data");
        if (JsonUtil.notEmpty(playlistJson)) {
            String playlistId = playlistJson.getString("id");
            String name = playlistJson.getString("title");
            Integer trackCount = playlistJson.getIntValue("trackCount");
            String coverImgThumbUrl = playlistJson.getString("pic");

            NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
            playlistInfo.setSource(NetResourceSource.QI);
            playlistInfo.setId(playlistId);
            playlistInfo.setName(name);
            playlistInfo.setTrackCount(trackCount);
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
        Map<String, Object> params = new TreeMap<>();
        params.put("id", id);
        params.put("pageNo", 1);
        params.put("pageSize", 1);
        String playlistInfoBody = SdkCommon.qiRequest(PLAYLIST_DETAIL_QI_API, params)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONObject playlistJson = playlistInfoJson.getJSONObject("data");

        String coverImgUrl = playlistJson.getString("pic");
        String description = playlistJson.getString("desc");

        if (!playlistInfo.hasCoverImgUrl()) playlistInfo.setCoverImgUrl(coverImgUrl);
        SdkTasks.loadImage(() -> playlistInfo.setCoverImg(SdkUtil.getImageFromUrl(coverImgUrl)));
        playlistInfo.setDescription(description);
        if (!playlistInfo.hasTag()) playlistInfo.setTag(SdkUtil.parseTag(playlistJson));
        if (!playlistInfo.hasTrackCount()) playlistInfo.setTrackCount(playlistJson.getIntValue("trackCount"));
    }

    /**
     * 根据歌单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInPlaylist(NetPlaylistInfo playlistInfo, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        String id = playlistInfo.getId();
        Map<String, Object> params = new TreeMap<>();
        params.put("id", id);
        params.put("pageNo", page);
        params.put("pageSize", limit);
        String playlistInfoBody = SdkCommon.qiRequest(PLAYLIST_DETAIL_QI_API, params)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONObject data = playlistInfoJson.getJSONObject("data");
        total = data.getIntValue("trackCount");
        JSONArray songArray = data.getJSONArray("trackList");
        for (int i = 0, len = songArray.size(); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String songId = songJson.getString("TSID");
            String name = songJson.getString("title");
            ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
            String artist = songJsonCredits.names;
            String artistId = songJsonCredits.ids;
            String albumName = songJson.getString("albumTitle");
            String albumId = songJson.getString("albumAssetCode");
            Double duration = songJson.getDouble("duration");
            int qualityType = AudioQuality.UNKNOWN;
            String allRate = songJson.getJSONArray("allRate").toString();
            if (allRate.contains("3000")) qualityType = AudioQuality.SQ;
            else if (allRate.contains("320")) qualityType = AudioQuality.HQ;
            else if (allRate.contains("128")) qualityType = AudioQuality.LQ;
            String albumThumbUrl = TrackCover.first(songJson, "pic", "albumPic");

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.QI);
            musicInfo.setId(songId);
            musicInfo.setName(name);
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
