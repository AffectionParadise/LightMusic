package net.doge.sdk.service.mv.search.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.infra.http.HttpResponse;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.LangUtil;
import net.doge.util.media.DurationUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HkMvSearchReq {
    private static final class Holder {
        static final HkMvSearchReq INSTANCE = new HkMvSearchReq();
    }

    private HkMvSearchReq() {
    }

    public static HkMvSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 关键词搜索 MV API (好看)
    private final String SEARCH_MV_HK_API = "https://haokan.baidu.com/haokan/ui-search/pc/search/video";

    /**
     * 根据关键词获取 MV
     */
    public CommonResult<NetMvInfo> searchMvs(String keyword, int page, int limit) {
        List<NetMvInfo> r = new ArrayList<>();
        int t;

        Map<String, Object> params = new HashMap<>();
        params.put("query", keyword);
        params.put("pn", page);
        params.put("rn", limit);
        params.put("type", "video");
        HttpResponse resp = HttpRequest.get(SEARCH_MV_HK_API)
                .queryParams(params)
                .cookie(SdkCommon.HK_COOKIE)
                .execute();
        String mvInfoBody = resp.body();
        JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
        JSONObject data = mvInfoJson == null ? null : mvInfoJson.getJSONObject("data");
        if (data == null) return CommonResult.create();
        t = page * limit;
        if (data.getIntValue("has_more") == 1) t++;
        JSONArray mvArray = data.getJSONArray("list");
        if (mvArray == null) return CommonResult.create();
        for (int i = 0, len = mvArray.size(); i < len; i++) {
            JSONObject mvJson = mvArray.getJSONObject(i);

            String mvId = mvJson.getString("vid");
            String mvName = mvJson.getString("title");
            String artistName = mvJson.getString("author");
            String creatorId = mvJson.getString("author_id");
            Long playCount = LangUtil.parseNumber(mvJson.getString("read_num").replaceFirst("次播放", ""));
            Double duration = DurationUtil.toSeconds(mvJson.getString("duration"));
            String pubTime = mvJson.getString("publishTimeText");
            String coverImgUrl = mvJson.getString("cover_src");

            NetMvInfo mvInfo = new NetMvInfo();
            mvInfo.setSource(NetResourceSource.HK);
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
