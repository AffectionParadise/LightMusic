package net.doge.sdk.service.rank.fetch.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.sdk.util.SdkUtil;
import net.doge.infra.http.HttpRequest;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KgRankFetchReq {
    private static final class Holder {
        static final KgRankFetchReq INSTANCE = new KgRankFetchReq();
    }

    private KgRankFetchReq() {
    }

    public static KgRankFetchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 获取榜单 API (酷狗)
    private final String GET_RANK_KG_API = "http://mobilecdnbj.kugou.com/api/v3/rank/list";

    /**
     * 获取所有榜单
     */
    public CommonResult<NetRankInfo> getRanks() {
        List<NetRankInfo> r = new ArrayList<>();
        int t = 0;

        Map<String, Object> params = new HashMap<>();
        params.put("apiver", 6);
        params.put("area_code", 1);
        String rankInfoBody = HttpRequest.get(GET_RANK_KG_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject rankInfoJson = JSONObject.parseObject(rankInfoBody);
        JSONArray rankArray = rankInfoJson.getJSONObject("data").getJSONArray("info");
        for (int i = 0, len = rankArray.size(); i < len; i++) {
            JSONObject rankJson = rankArray.getJSONObject(i);

            String rankId = rankJson.getString("rankid");
            String rankName = rankJson.getString("rankname");
            String coverImgUrl = rankJson.getString("banner_9").replace("/{size}", "");
            String description = rankJson.getString("intro");
            String updateFre = rankJson.getString("update_frequency");
            Long playCount = rankJson.getLong("play_times");

            NetRankInfo rankInfo = new NetRankInfo();
            rankInfo.setSource(NetResourceSource.KG);
            rankInfo.setId(rankId);
            rankInfo.setName(rankName);
            rankInfo.setCoverImgUrl(coverImgUrl);
            rankInfo.setDescription(description);
            rankInfo.setUpdateFre(updateFre);
            rankInfo.setPlayCount(playCount);
            SdkTasks.loadImage(rankInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgUrl);
                rankInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(rankInfo);
        }
        return new CommonResult<>(r, t);
    }
}
