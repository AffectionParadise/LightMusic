package net.doge.sdk.service.rank.fetch.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.time.TimeUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class MeRankFetchReq {
    private static final class Holder {
        static final MeRankFetchReq INSTANCE = new MeRankFetchReq();
    }

    private MeRankFetchReq() {
    }

    public static MeRankFetchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 获取榜单 API (猫耳)
    private final String GET_RANK_ME_API = "https://www.missevan.com/mobileWeb/albumList";

    /**
     * 获取所有榜单
     */
    public CommonResult<NetRankInfo> getRanks() {
        List<NetRankInfo> r = new ArrayList<>();
        int t = 0;

        String rankInfoBody = HttpRequest.get(GET_RANK_ME_API)
                .executeAsStr();
        JSONObject rankInfoJson = JSONObject.parseObject(rankInfoBody);
        JSONArray rankArray = rankInfoJson.getJSONArray("info");
        for (int i = 0, len = rankArray.size(); i < len; i++) {
            JSONObject rankJson = rankArray.getJSONObject(i).getJSONObject("album");

            String rankId = rankJson.getString("id");
            String rankName = rankJson.getString("title");
            String coverImgUrl = rankJson.getString("front_cover");
            String updateTime = TimeUtil.msToDate(rankJson.getLong("last_update_time") * 1000);
            Long playCount = rankJson.getLong("view_count");

            NetRankInfo rankInfo = new NetRankInfo();
            rankInfo.setSource(NetResourceSource.ME);
            rankInfo.setId(rankId);
            rankInfo.setName(rankName);
            rankInfo.setCoverImgUrl(coverImgUrl);
            rankInfo.setUpdateTime(updateTime);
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
