package net.doge.sdk.service.rank.fetch.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class QiRankFetchReq {
    private static final class Holder {
        static final QiRankFetchReq INSTANCE = new QiRankFetchReq();
    }

    private QiRankFetchReq() {
    }

    public static QiRankFetchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 获取榜单 API (千千)
    private final String GET_RANK_QI_API = "https://music.91q.com/v1/bd/category";

    /**
     * 获取所有榜单
     */
    public CommonResult<NetRankInfo> getRanks() {
        List<NetRankInfo> r = new ArrayList<>();
        int t = 0;

        String rankInfoBody = SdkCommon.qiRequest(GET_RANK_QI_API, null)
                .executeAsStr();
        JSONObject rankInfoJson = JSONObject.parseObject(rankInfoBody);
        JSONArray rankArray = rankInfoJson.getJSONArray("data");
        for (int i = 0, len = rankArray.size(); i < len; i++) {
            JSONObject rankJson = rankArray.getJSONObject(i);

            String rankId = rankJson.getString("bdid");
            String rankName = rankJson.getString("title");
            String coverImgUrl = rankJson.getString("pic");

            NetRankInfo rankInfo = new NetRankInfo();
            rankInfo.setSource(NetResourceSource.QI);
            rankInfo.setId(rankId);
            rankInfo.setName(rankName);
            rankInfo.setCoverImgUrl(coverImgUrl);
            rankInfo.setDescription("");
            SdkTasks.loadImage(rankInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgUrl);
                rankInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(rankInfo);
        }
        return new CommonResult<>(r, t);
    }
}
