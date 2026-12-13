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

public class QqPlaylistInfoReq {
    private static final class Holder {
        static final QqPlaylistInfoReq INSTANCE = new QqPlaylistInfoReq();
    }

    private QqPlaylistInfoReq() {
    }

    public static QqPlaylistInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌单信息 API (QQ)
    private final String PLAYLIST_DETAIL_QQ_API = "https://c.y.qq.com/qzone/fcg-bin/fcg_ucc_getcdinfo_byids_cp.fcg";

    /**
     * 根据歌单 id 获取歌单
     */
    public CommonResult<NetPlaylistInfo> getPlaylistInfo(String id) {
        List<NetPlaylistInfo> res = new ArrayList<>();
        Integer t = 1;

        String playlistInfoBody = buildPlaylistDetailRequest(id)
                .referer("https://y.qq.com/n/yqq/playlist")
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONArray cdlist = playlistInfoJson.getJSONArray("cdlist");
        if (JsonUtil.notEmpty(cdlist)) {
            JSONObject playlistJson = cdlist.getJSONObject(0);
            String playlistId = playlistJson.getString("disstid");
            String name = playlistJson.getString("dissname");
            String creator = playlistJson.getString("nickname");
            Long playCount = playlistJson.getLong("visitnum");
            Integer trackCount = playlistJson.getIntValue("songnum");
            String coverImgThumbUrl = playlistJson.getString("logo");

            NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
            playlistInfo.setSource(NetResourceSource.QQ);
            playlistInfo.setId(playlistId);
            playlistInfo.setName(name);
            playlistInfo.setCreator(creator);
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
        String playlistInfoBody = buildPlaylistDetailRequest(id)
                .referer("https://y.qq.com/n/yqq/playlist")
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONArray cdlist = playlistInfoJson.getJSONArray("cdlist");
        if (JsonUtil.isEmpty(cdlist)) return;
        JSONObject data = cdlist.getJSONObject(0);

        String coverImgUrl = data.getString("logo");
        String description = data.getString("desc").replace("<br>", "\n");

        if (!playlistInfo.hasCoverImgUrl()) playlistInfo.setCoverImgUrl(coverImgUrl);
        SdkTasks.loadImage(() -> playlistInfo.setCoverImg(SdkUtil.getImageFromUrl(coverImgUrl)));
        playlistInfo.setDescription(description);
        if (!playlistInfo.hasTag()) playlistInfo.setTag(SdkUtil.parseTag(data));
        if (!playlistInfo.hasTrackCount()) playlistInfo.setTrackCount(data.getIntValue("songnum"));
    }

    /**
     * 根据歌单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInPlaylist(NetPlaylistInfo playlistInfo, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total = 0;

        String id = playlistInfo.getId();
        String playlistInfoBody = buildPlaylistDetailRequest(id)
                .referer("https://y.qq.com/n/yqq/playlist")
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONArray cdlist = playlistInfoJson.getJSONArray("cdlist");
        if (JsonUtil.notEmpty(cdlist)) {
            JSONObject data = cdlist.getJSONObject(0);
            total = data.getIntValue("songnum");
            JSONArray songArray = data.getJSONArray("songlist");
            for (int i = (page - 1) * limit, len = Math.min(songArray.size(), page * limit); i < len; i++) {
                JSONObject songJson = songArray.getJSONObject(i);

                String songId = songJson.getString("songmid");
                String name = songJson.getString("songname");
                ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
                String artist = songJsonCredits.names;
                String artistId = songJsonCredits.ids;
                String albumName = songJson.getString("albumname");
                String albumId = songJson.getString("albummid");
                Double duration = songJson.getDouble("interval");
                String mvId = songJson.getString("vid");
                int qualityType = AudioQuality.UNKNOWN;
                if (songJson.getLong("size5_1") != 0) qualityType = AudioQuality.HR;
                else if (songJson.getLong("sizeflac") != 0) qualityType = AudioQuality.SQ;
                else if (songJson.getLong("size320") != 0) qualityType = AudioQuality.HQ;
                else if (songJson.getLong("size128") != 0) qualityType = AudioQuality.LQ;
                String albumThumbUrl = TrackCover.qq(songJson, albumId);

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.QQ);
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
        }

        return new CommonResult<>(res, total);
    }

    private HttpRequest buildPlaylistDetailRequest(String id) {
        Map<String, Object> params = new HashMap<>();
        params.put("type", 1);
        params.put("json", 1);
        params.put("utf8", 1);
        params.put("onlysong", 0);
        params.put("disstid", id);
        params.put("g_tk", 5381);
        params.put("loginUin", 0);
        params.put("hostUin", 0);
        params.put("format", "json");
        params.put("inCharset", "utf8");
        params.put("outCharset", "utf-8");
        params.put("notice", 0);
        params.put("platform", "yqq.json");
        params.put("needNewCode", 0);
        return HttpRequest.get(PLAYLIST_DETAIL_QQ_API)
                .queryParams(params);
    }
}
