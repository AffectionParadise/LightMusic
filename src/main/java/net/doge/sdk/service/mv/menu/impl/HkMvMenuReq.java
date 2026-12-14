package net.doge.sdk.service.mv.menu.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.sdk.util.SdkUtil;
import net.doge.infra.http.HttpRequest;
import net.doge.util.media.DurationUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HkMvMenuReq {
    private static final class Holder {
        static final HkMvMenuReq INSTANCE = new HkMvMenuReq();
    }

    private HkMvMenuReq() {
    }

    public static HkMvMenuReq getInstance() {
        return Holder.INSTANCE;
    }

    // 相似视频 API (好看)
    private final String SIMILAR_VIDEO_HK_API = "https://haokan.baidu.com/videoui/api/videorec";

    /**
     * 获取相似 MV (通过 MV)
     *
     * @return
     */
    public CommonResult<NetMvInfo> getSimilarMvs(NetMvInfo netMvInfo) {
        List<NetMvInfo> res = new ArrayList<>();
        int t;

        String id = netMvInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("title", netMvInfo.getName());
        params.put("vid", id);
        params.put("act", "pcRec");
        params.put("pd", "pc");
        String mvInfoBody = HttpRequest.get(SIMILAR_VIDEO_HK_API)
                .queryParams(params)
                .referer(String.format("https://haokan.baidu.com/v?vid=%s", id))
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(mvInfoBody).getJSONObject("data").getJSONObject("response");
        JSONArray mvArray = data.getJSONArray("videos");
        t = mvArray.size();
        for (int i = 0, len = mvArray.size(); i < len; i++) {
            JSONObject mvJson = mvArray.getJSONObject(i);

            String mvId = mvJson.getString("id");
            String mvName = mvJson.getString("title");
            String artistName = mvJson.getString("source_name");
            String creatorId = mvJson.getString("mthid");
            String coverImgUrl = mvJson.getString("poster");
            Long playCount = mvJson.getLong("playcnt");
            Double duration = DurationUtil.toSeconds(mvJson.getString("duration"));
            String pubTime = mvJson.getString("publish_time").replaceAll("[年月]", "-").replace("日", "");

            NetMvInfo mvInfo = new NetMvInfo();
            mvInfo.setSource(NetResourceSource.HK);
            mvInfo.setId(mvId);
            mvInfo.setName(mvName);
            mvInfo.setArtist(artistName);
            mvInfo.setCreatorId(creatorId);
            mvInfo.setCoverImgUrl(coverImgUrl);
            mvInfo.setPlayCount(playCount);
            mvInfo.setDuration(duration);
            mvInfo.setPubTime(pubTime);
            SdkTasks.loadImage(mvInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractMvCover(coverImgUrl);
                mvInfo.setCoverImgThumb(coverImgThumb);
            });

            res.add(mvInfo);
        }

        return new CommonResult<>(res, t);
    }
}
