package net.doge.sdk.service.mv.rcmd.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class QiRecommendMvReq {
    private static final class Holder {
        static final QiRecommendMvReq INSTANCE = new QiRecommendMvReq();
    }

    private QiRecommendMvReq() {
    }

    public static QiRecommendMvReq getInstance() {
        return Holder.INSTANCE;
    }

    // 推荐 MV API (千千)
    private final String RECOMMEND_MV_QI_API = "https://music.91q.com/v1/video/list";

    /**
     * 推荐 MV
     */
    public CommonResult<NetMvInfo> getRecommendMv(int page, int limit) {
        List<NetMvInfo> r = new ArrayList<>();
        int t;

        Map<String, Object> params = new TreeMap<>();
        params.put("pageNo", page);
        params.put("pageSize", limit);
        String mvInfoBody = SdkCommon.qiRequest(RECOMMEND_MV_QI_API, params)
                .executeAsStr();
        JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
        JSONObject data = mvInfoJson.getJSONObject("data");
        t = data.getIntValue("total");
        JSONArray mvArray = data.getJSONArray("result");
        for (int i = 0, len = mvArray.size(); i < len; i++) {
            JSONObject mvJson = mvArray.getJSONObject(i);

            String mvId = mvJson.getString("assetCode");
            String mvName = mvJson.getString("title").trim();
            ArtistCredits mvJsonCredits = SdkUtil.parseArtists(mvJson);
            String artistName = mvJsonCredits.names;
            String creatorId = mvJsonCredits.ids;
            Long playCount = mvJson.getLong("playnum");
            String coverImgUrl = mvJson.getString("pic");
            Double duration = mvJson.getDouble("duration") / 1000;
            String pubTime = mvJson.getString("originalReleaseDate").split("T")[0];

            NetMvInfo mvInfo = new NetMvInfo();
            mvInfo.setSource(NetResourceSource.QI);
            mvInfo.setId(mvId);
            mvInfo.setName(mvName);
            mvInfo.setArtist(artistName);
            mvInfo.setCreatorId(creatorId);
            mvInfo.setPlayCount(playCount);
            mvInfo.setDuration(duration);
            mvInfo.setPubTime(pubTime);
            mvInfo.setCoverImgUrl(coverImgUrl);
            SdkTasks.loadImage(mvInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractMvCover(coverImgUrl);
                mvInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(mvInfo);
        }
        return new CommonResult<>(r, t);
    }
}
