package net.doge.sdk.service.mv.rcmd.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.time.TimeUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class QqRecommendMvReq {
    private static final class Holder {
        static final QqRecommendMvReq INSTANCE = new QqRecommendMvReq();
    }

    private QqRecommendMvReq() {
    }

    public static QqRecommendMvReq getInstance() {
        return Holder.INSTANCE;
    }

    // 最新 MV API (QQ)
    private final String NEW_MV_QQ_API = "https://c.y.qq.com/mv/fcgi-bin/getmv_by_tag";

    /**
     * 推荐 MV
     */
    public CommonResult<NetMvInfo> getRecommendMv(String tag, int page, int limit) {
        List<NetMvInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.MV.find(tag);

        String param = entry.value(TagModule.RECOMMEND_MV_QQ);
        if (StringUtil.notEmpty(param)) {
            String mvInfoBody = HttpRequest.post(SdkCommon.MAIN_QQ_API)
                    .jsonBody(String.format("{\"comm\":{\"ct\":24},\"mv_list\":{\"module\":\"MvService.MvInfoProServer\"," +
                            "\"method\":\"GetAllocMvInfo\",\"param\":{\"area_id\":%s,\"version_id\":%s,\"start\":%s,\"size\":%s," +
                            "\"order\":1}}}", param, entry.value(TagModule.RECOMMEND_MV_QQ_2), (page - 1) * limit, limit))
                    .executeAsStr();
            JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
            JSONObject data = mvInfoJson.getJSONObject("mv_list").getJSONObject("data");
            t = data.getIntValue("total");
            JSONArray mvArray = data.getJSONArray("list");
            for (int i = 0, len = mvArray.size(); i < len; i++) {
                JSONObject mvJson = mvArray.getJSONObject(i);

                String mvId = mvJson.getString("vid");
                String mvName = mvJson.getString("title").trim();
                ArtistCredits mvJsonCredits = SdkUtil.parseArtists(mvJson);
                String artistName = mvJsonCredits.names;
                String creatorId = mvJsonCredits.ids;
                Long playCount = mvJson.getLong("playcnt");
                Double duration = mvJson.getDouble("duration");
                String pubTime = TimeUtil.msToDate(mvJson.getLong("pubdate") * 1000);
                String coverImgUrl = mvJson.getString("picurl");

                NetMvInfo mvInfo = new NetMvInfo();
                mvInfo.setSource(NetResourceSource.QQ);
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
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 最新 MV (程序分页)
     */
    public CommonResult<NetMvInfo> getNewMv(String tag, int page, int limit) {
        List<NetMvInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.MV.find(tag);

        String param = entry.value(TagModule.NEW_MV_QQ);
        if (StringUtil.notEmpty(param)) {
            Map<String, Object> params = new HashMap<>();
            params.put("cmd", "shoubo");
            params.put("format", "json");
            params.put("lan", param);
            String mvInfoBody = HttpRequest.get(NEW_MV_QQ_API)
                    .queryParams(params)
                    .executeAsStr();
            JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
            JSONArray mvArray = mvInfoJson.getJSONObject("data").getJSONArray("mvlist");
            t = mvArray.size();
            for (int i = (page - 1) * limit, len = Math.min(mvArray.size(), page * limit); i < len; i++) {
                JSONObject mvJson = mvArray.getJSONObject(i);

                String mvId = mvJson.getString("vid");
                String mvName = mvJson.getString("mvtitle").trim();
                ArtistCredits mvJsonCredits = SdkUtil.parseArtists(mvJson);
                String artistName = mvJsonCredits.names;
                String creatorId = mvJsonCredits.ids;
                Long playCount = mvJson.getLong("listennum");
                String pubTime = mvJson.getString("pub_date");
                String coverImgUrl = mvJson.getString("picurl");

                NetMvInfo mvInfo = new NetMvInfo();
                mvInfo.setSource(NetResourceSource.QQ);
                mvInfo.setId(mvId);
                mvInfo.setName(mvName);
                mvInfo.setArtist(artistName);
                mvInfo.setCreatorId(creatorId);
                mvInfo.setPlayCount(playCount);
                mvInfo.setPubTime(pubTime);
                mvInfo.setCoverImgUrl(coverImgUrl);
                SdkTasks.loadImage(mvInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractMvCover(coverImgUrl);
                    mvInfo.setCoverImgThumb(coverImgThumb);
                });

                r.add(mvInfo);
            }
        }
        return new CommonResult<>(r, t);
    }
}
