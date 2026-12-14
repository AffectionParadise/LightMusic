package net.doge.sdk.service.playlist.rcmd.impl.recommendplaylist;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.service.playlist.info.impl.BiPlaylistInfoReq;
import net.doge.sdk.util.SdkUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BiRecommendPlaylistReq {
    private static final class Holder {
        static final BiRecommendPlaylistReq INSTANCE = new BiRecommendPlaylistReq();
    }

    private BiRecommendPlaylistReq() {
    }

    public static BiRecommendPlaylistReq getInstance() {
        return Holder.INSTANCE;
    }

    // 推荐歌单 API (哔哩哔哩)
    private final String NEW_PLAYLIST_BI_API = "https://www.bilibili.com/audio/music-service-c/web/menu/hit";
    // 热门歌单 API (哔哩哔哩)
    private final String HOT_PLAYLIST_BI_API = "https://www.bilibili.com/audio/music-service-c/web/menu/rank";
    // 全部歌单 API (哔哩哔哩)
    private final String ALL_PLAYLIST_BI_API = "https://www.bilibili.com/audio/music-service-c/web/home/list-rank";

    /**
     * 推荐歌单
     */
    public CommonResult<NetPlaylistInfo> getRecPlaylists(int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t;

        Map<String, Object> params = new HashMap<>();
        params.put("pn", page);
        params.put("ps", limit);
        String playlistInfoBody = HttpRequest.get(NEW_PLAYLIST_BI_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONObject data = playlistInfoJson.getJSONObject("data");
        t = data.getIntValue("totalSize");
        JSONArray playlistArray = data.getJSONArray("data");
        for (int i = 0, len = playlistArray.size(); i < len; i++) {
            JSONObject playlistJson = playlistArray.getJSONObject(i);
            JSONObject statistic = playlistJson.getJSONObject("statistic");

            String playlistId = statistic.getString("sid");
            String playlistName = playlistJson.getString("title");
            String creator = playlistJson.getString("uname");
            String creatorId = playlistJson.getString("uid");
            Integer trackCount = playlistJson.getIntValue("snum");
            Long playCount = statistic.getLong("play");
            String coverImgThumbUrl = playlistJson.getString("cover");

            NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
            playlistInfo.setSource(NetResourceSource.BI);
            playlistInfo.setId(playlistId);
            playlistInfo.setName(playlistName);
            playlistInfo.setCreator(creator);
            playlistInfo.setCreatorId(creatorId);
            playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            JSONArray audios = playlistJson.getJSONArray("audios");
            if (audios != null && !audios.isEmpty()) {
                playlistInfo.setTrackPreview(BiPlaylistInfoReq.tracks(audios));
                trackCount = Math.max(trackCount, audios.size());
            }
            playlistInfo.setTrackCount(trackCount);
            playlistInfo.setPlayCount(playCount);
            SdkTasks.loadImage(playlistInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                playlistInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(playlistInfo);
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 热门歌单
     */
    public CommonResult<NetPlaylistInfo> getHotPlaylists(int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t;

        Map<String, Object> params = new HashMap<>();
        params.put("pn", page);
        params.put("ps", limit);
        String playlistInfoBody = HttpRequest.get(HOT_PLAYLIST_BI_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONObject data = playlistInfoJson.getJSONObject("data");
        t = data.getIntValue("totalSize");
        JSONArray playlistArray = data.getJSONArray("data");
        for (int i = 0, len = playlistArray.size(); i < len; i++) {
            JSONObject playlistJson = playlistArray.getJSONObject(i);
            JSONObject statistic = playlistJson.getJSONObject("statistic");

            String playlistId = statistic.getString("sid");
            String playlistName = playlistJson.getString("title");
            String creator = playlistJson.getString("uname");
            String creatorId = playlistJson.getString("uid");
            Integer trackCount = playlistJson.getIntValue("snum");
            Long playCount = statistic.getLong("play");
            String coverImgThumbUrl = playlistJson.getString("cover");

            NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
            playlistInfo.setSource(NetResourceSource.BI);
            playlistInfo.setId(playlistId);
            playlistInfo.setName(playlistName);
            playlistInfo.setCreator(creator);
            playlistInfo.setCreatorId(creatorId);
            playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            JSONArray audios = playlistJson.getJSONArray("audios");
            if (audios != null && !audios.isEmpty()) {
                playlistInfo.setTrackPreview(BiPlaylistInfoReq.tracks(audios));
                trackCount = Math.max(trackCount, audios.size());
            }
            playlistInfo.setTrackCount(trackCount);
            playlistInfo.setPlayCount(playCount);
            SdkTasks.loadImage(playlistInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                playlistInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(playlistInfo);
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 全部歌单
     */
    public CommonResult<NetPlaylistInfo> getAllPlaylists(int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t;

        Map<String, Object> params = new HashMap<>();
        params.put("pn", page);
        params.put("ps", limit);
        String playlistInfoBody = HttpRequest.get(ALL_PLAYLIST_BI_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONObject data = playlistInfoJson.getJSONObject("data");
        t = data.getIntValue("totalSize");
        JSONArray playlistArray = data.getJSONArray("data");
        for (int i = 0, len = playlistArray.size(); i < len; i++) {
            JSONObject playlistJson = playlistArray.getJSONObject(i);
            JSONObject statistic = playlistJson.getJSONObject("statistic");

            String playlistId = statistic.getString("sid");
            String playlistName = playlistJson.getString("title");
            String creator = playlistJson.getString("uname");
            String creatorId = playlistJson.getString("uid");
            Integer trackCount = playlistJson.getIntValue("snum");
            Long playCount = statistic.getLong("play");
            String coverImgThumbUrl = playlistJson.getString("cover");

            NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
            playlistInfo.setSource(NetResourceSource.BI);
            playlistInfo.setId(playlistId);
            playlistInfo.setName(playlistName);
            playlistInfo.setCreator(creator);
            playlistInfo.setCreatorId(creatorId);
            playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            JSONArray audios = playlistJson.getJSONArray("audios");
            if (audios != null && !audios.isEmpty()) {
                playlistInfo.setTrackPreview(BiPlaylistInfoReq.tracks(audios));
                trackCount = Math.max(trackCount, audios.size());
            }
            playlistInfo.setTrackCount(trackCount);
            playlistInfo.setPlayCount(playCount);
            SdkTasks.loadImage(playlistInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                playlistInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(playlistInfo);
        }
        return new CommonResult<>(r, t);
    }
}
