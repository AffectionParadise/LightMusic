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
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.media.DurationUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MgPlaylistInfoReq {
    private static final class Holder {
        static final MgPlaylistInfoReq INSTANCE = new MgPlaylistInfoReq();
    }

    private MgPlaylistInfoReq() {
    }

    public static MgPlaylistInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌单信息 API (咪咕)
    private final String PLAYLIST_DETAIL_MG_API = "https://app.c.nf.migu.cn/MIGUM2.0/v1.0/content/resourceinfo.do";
    // 歌单歌曲 API (咪咕)
    private final String PLAYLIST_SONGS_MG_API = "https://app.c.nf.migu.cn/MIGUM2.0/v1.0/user/queryMusicListSongs.do";

    /**
     * 根据歌单 id 获取歌单
     */
    public CommonResult<NetPlaylistInfo> getPlaylistInfo(String id) {
        List<NetPlaylistInfo> res = new ArrayList<>();
        Integer t = 1;

        String playlistInfoBody = buildPlaylistDetailRequest(id)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONArray resource = playlistInfoJson.getJSONArray("resource");
        if (JsonUtil.notEmpty(resource)) {
            JSONObject playlistJson = resource.getJSONObject(0);

            String playlistId = playlistJson.getString("musicListId");
            String name = playlistJson.getString("title");
            String creator = playlistJson.getString("ownerName");
            String creatorId = playlistJson.getString("ownerId");
            Long playCount = playlistJson.getJSONObject("opNumItem").getLong("playNum");
            Integer trackCount = playlistJson.getIntValue("musicNum");
            String coverImgThumbUrl = playlistJson.getJSONObject("imgItem").getString("img");

            NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
            playlistInfo.setSource(NetResourceSource.MG);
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
        String playlistInfoBody = buildPlaylistDetailRequest(id)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONObject data = playlistInfoJson.getJSONArray("resource").getJSONObject(0);

        String coverImgUrl = data.getJSONObject("imgItem").getString("img");
        String summary = data.getString("summary");
        String description = StringUtil.isEmpty(summary) ? "" : summary;

        if (!playlistInfo.hasCoverImgUrl()) playlistInfo.setCoverImgUrl(coverImgUrl);
        SdkTasks.loadImage(() -> playlistInfo.setCoverImg(SdkUtil.getImageFromUrl(coverImgUrl)));
        playlistInfo.setDescription(description);
        if (!playlistInfo.hasTag()) playlistInfo.setTag(SdkUtil.parseTag(data));
    }

    /**
     * 根据歌单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInPlaylist(NetPlaylistInfo playlistInfo, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        String id = playlistInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("musicListId", id);
        params.put("pageNo", page);
        params.put("pageSize", limit);
        String playlistInfoBody = HttpRequest.get(PLAYLIST_SONGS_MG_API)
                .queryParams(params)
                .referer("https://m.music.migu.cn/")
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONArray songArray = playlistInfoJson.getJSONArray("list");
        total = playlistInfoJson.getIntValue("totalCount");
        for (int i = 0, len = songArray.size(); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String songId = songJson.getString("copyrightId");
            String name = songJson.getString("songName");
            ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
            String artist = songJsonCredits.names;
            String artistId = songJsonCredits.ids;
            String albumName = songJson.getString("album");
            String albumId = songJson.getString("albumId");
            Double duration = DurationUtil.toSeconds(songJson.getString("length"));
            // 咪咕音乐没有 mv 时，该字段不存在！
            String mvId = songJson.getString("mvId");
            int qualityType = AudioQuality.UNKNOWN;
            JSONArray newRateFormats = songJson.getJSONArray("newRateFormats");
            for (int k = newRateFormats.size() - 1; k >= 0; k--) {
                String formatType = newRateFormats.getJSONObject(k).getString("formatType");
                if ("ZQ".equals(formatType)) qualityType = AudioQuality.HR;
                else if ("SQ".equals(formatType)) qualityType = AudioQuality.SQ;
                else if ("HQ".equals(formatType)) qualityType = AudioQuality.HQ;
                else if ("PQ".equals(formatType)) qualityType = AudioQuality.MQ;
                if (qualityType != AudioQuality.UNKNOWN) break;
            }
            String albumThumbUrl = TrackCover.migu(songJson);

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.MG);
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

    private HttpRequest buildPlaylistDetailRequest(String id) {
        Map<String, Object> params = new HashMap<>();
        params.put("needSimple", "00");
        params.put("resourceType", 2021);
        params.put("resourceId", id);
        return HttpRequest.get(PLAYLIST_DETAIL_MG_API)
                .queryParams(params);
    }
}
