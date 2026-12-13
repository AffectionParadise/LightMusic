package net.doge.sdk.service.playlist.search.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.sdk.common.SdkCommon;
import net.doge.catalog.query.CommonResult;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class QsPlaylistSearchReq {
    private static final class Holder {
        static final QsPlaylistSearchReq INSTANCE = new QsPlaylistSearchReq();
    }

    private QsPlaylistSearchReq() {
    }

    public static QsPlaylistSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 搜索歌单 API (汽水)
    private final String SEARCH_PLAYLIST_QS_API = "https://api.qishui.com/luna/search/playlist";

    /**
     * 根据关键词获取歌单
     */
    public CommonResult<NetPlaylistInfo> searchPlaylists(String keyword, int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t = 0;

        // 每页固定 20 条
        int lim = Math.min(20, limit);
        Map<String, Object> params = new HashMap<>();
        params.put("q", keyword);
        params.put("cursor", (page - 1) * lim);
        params.put("count", lim);
        String playlistInfoBody = SdkCommon.qsRequest(SEARCH_PLAYLIST_QS_API, params)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONArray resultGroups = playlistInfoJson.getJSONArray("result_groups");
        if (JsonUtil.notEmpty(resultGroups)) {
            JSONObject result = resultGroups.getJSONObject(0);
            JSONArray playlistArray = result.getJSONArray("data");
            t = page * limit + (result.getBooleanValue("has_more") ? 1 : 0);
            for (int i = 0, len = playlistArray.size(); i < len; i++) {
                JSONObject playlistJson = playlistArray.getJSONObject(i).getJSONObject("entity").getJSONObject("playlist");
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
                SdkTasks.loadImage(playlistInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    playlistInfo.setCoverImgThumb(coverImgThumb);
                });
                r.add(playlistInfo);
            }
        }
        return new CommonResult<>(r, t);
    }
}
