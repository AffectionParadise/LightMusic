package net.doge.sdk.service.playlist.info.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BiPlaylistInfoReq {
    private static final class Holder {
        static final BiPlaylistInfoReq INSTANCE = new BiPlaylistInfoReq();
    }

    private BiPlaylistInfoReq() {
    }

    public static BiPlaylistInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌单信息 API (哔哩哔哩)
    private final String PLAYLIST_DETAIL_BI_API = "https://www.bilibili.com/audio/music-service-c/web/menu/info";
    // 歌单歌曲 API (哔哩哔哩)
    private final String PLAYLIST_SONGS_BI_API = "https://www.bilibili.com/audio/music-service-c/web/song/of-menu";

    /**
     * 根据歌单 id 获取歌单
     */
    public CommonResult<NetPlaylistInfo> getPlaylistInfo(String id) {
        List<NetPlaylistInfo> res = new ArrayList<>();
        Integer t = 1;

        String playlistInfoBody = buildPlaylistDetailRequest(id)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONObject playlistJson = playlistInfoJson.getJSONObject("data");
        if (JsonUtil.notEmpty(playlistJson)) {
            JSONObject stat = playlistJson.getJSONObject("statistic");

            String playlistId = playlistJson.getString("menuId");
            String name = playlistJson.getString("title");
            String creator = playlistJson.getString("uname");
            String creatorId = playlistJson.getString("uid");
            Integer trackCount = playlistJson.getIntValue("snum", -1);
            Long playCount = stat.getLong("play");
            String coverImgThumbUrl = playlistJson.getString("cover");

            NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
            playlistInfo.setSource(NetResourceSource.BI);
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
        JSONObject data = playlistInfoJson.getJSONObject("data");

        String coverImgUrl = data.getString("cover");
        String description = data.getString("intro");

        if (!playlistInfo.hasCoverImgUrl()) playlistInfo.setCoverImgUrl(coverImgUrl);
        SdkTasks.loadImage(() -> playlistInfo.setCoverImg(SdkUtil.getImageFromUrl(coverImgUrl)));
        playlistInfo.setDescription(description);
        playlistInfo.setTag("");
    }

    /**
     * 根据歌单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInPlaylist(NetPlaylistInfo playlistInfo, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        String id = playlistInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("sid", id);
        params.put("pn", page);
        params.put("ps", limit);
        String playlistInfoBody = HttpRequest.get(PLAYLIST_SONGS_BI_API)
                .queryParams(params)
                .executeAsStrIfSuccessful();
        JSONObject response = playlistInfoBody != null && playlistInfoBody.trim().startsWith("{")
                ? JSONObject.parseObject(playlistInfoBody) : null;
        JSONObject data = response == null ? null : response.getJSONObject("data");
        JSONArray songs = data == null ? null : data.getJSONArray("data");
        if (songs == null || songs.isEmpty()) {
            List<NetMusicInfo> preview = playlistInfo.getTrackPreview();
            if (preview == null) return new CommonResult<>(res, 0);
            int start = Math.min(preview.size(), (page - 1) * limit);
            res.addAll(preview.subList(start, Math.min(start + limit, preview.size())));
            return new CommonResult<>(res, preview.size());
        }
        total = data.getIntValue("totalSize");
        return new CommonResult<>(tracks(songs), total);
    }

    // 详情和榜单的 audios 使用相同曲目结构，缺少的作者和封面在播放前补全。
    public static List<NetMusicInfo> tracks(JSONArray songArray) {
        List<NetMusicInfo> res = new ArrayList<>();
        for (int i = 0, len = songArray.size(); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String songId = songJson.getString("id");
            String name = songJson.getString("title");
            String artist = songJson.getString("uname");
            String artistId = songJson.getString("uid");
            double duration = songJson.getDoubleValue("duration");
            String albumThumbUrl = TrackCover.first(songJson, "cover", "pic");

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.BI);
            musicInfo.setId(songId);
            musicInfo.setName(name);
            musicInfo.setArtist(artist);
            musicInfo.setArtistId(artistId);
            musicInfo.setAlbumThumbUrl(albumThumbUrl);
            musicInfo.setDuration(duration);

            res.add(musicInfo);
        }

        return res;
    }

    private HttpRequest buildPlaylistDetailRequest(String id) {
        Map<String, Object> params = new HashMap<>();
        params.put("sid", id);
        return HttpRequest.get(PLAYLIST_DETAIL_BI_API)
                .queryParams(params);
    }
}
