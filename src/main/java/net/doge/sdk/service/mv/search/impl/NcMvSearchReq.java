package net.doge.sdk.service.mv.search.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.catalog.model.MvInfoType;
import net.doge.catalog.model.NetMvInfo;
import net.doge.sdk.common.SdkCommon;
import net.doge.catalog.query.CommonResult;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;
import net.doge.infra.http.constant.Method;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class NcMvSearchReq {
    private static final class Holder {
        static final NcMvSearchReq INSTANCE = new NcMvSearchReq();
    }

    private NcMvSearchReq() {
    }

    public static NcMvSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 关键词搜索 MV / 视频 API (网易云)
    private final String CLOUD_SEARCH_NC_API = "https://interface.music.163.com/eapi/cloudsearch/pc";

    /**
     * 根据关键词获取 MV
     */
    public CommonResult<NetMvInfo> searchMvs(String keyword, int page, int limit) {
        List<NetMvInfo> r = new ArrayList<>();
        int t = 0;

        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.eapi("/api/cloudsearch/pc");
        String mvInfoBody = SdkCommon.ncRequest(Method.POST, CLOUD_SEARCH_NC_API,
                        String.format("{\"s\":\"%s\",\"type\":1004,\"offset\":%s,\"limit\":%s,\"total\":true}", keyword, (page - 1) * limit, limit), options)
                .executeAsStr();
        JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
        JSONObject result = mvInfoJson.getJSONObject("result");
        if (JsonUtil.notEmpty(result)) {
            t = result.getIntValue("mvCount");
            JSONArray mvArray = result.getJSONArray("mvs");
            if (mvArray == null) return CommonResult.create();
            for (int i = 0, len = mvArray.size(); i < len; i++) {
                JSONObject mvJson = mvArray.getJSONObject(i);

                String mvId = mvJson.getString("id");
                String mvName = mvJson.getString("name").trim();
                ArtistCredits mvJsonCredits = SdkUtil.parseArtists(mvJson);
                String artistName = mvJsonCredits.names;
                String creatorId = mvJsonCredits.ids;
                Long playCount = mvJson.getLong("playCount");
                Double duration = mvJson.getDouble("duration") / 1000;
                String coverImgUrl = mvJson.getString("cover");

                NetMvInfo mvInfo = new NetMvInfo();
                mvInfo.setId(mvId);
                mvInfo.setName(mvName);
                mvInfo.setArtist(artistName);
                mvInfo.setCreatorId(creatorId);
                mvInfo.setPlayCount(playCount);
                mvInfo.setDuration(duration);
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
     * 根据关键词获取视频
     */
    public CommonResult<NetMvInfo> searchVideos(String keyword, int page, int limit) {
        List<NetMvInfo> r = new ArrayList<>();
        int t = 0;

        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.eapi("/api/cloudsearch/pc");
        String mvInfoBody = SdkCommon.ncRequest(Method.POST, CLOUD_SEARCH_NC_API,
                        String.format("{\"s\":\"%s\",\"type\":1014,\"offset\":%s,\"limit\":%s,\"total\":true}", keyword, (page - 1) * limit, limit), options)
                .executeAsStr();
        JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
        JSONObject result = mvInfoJson.getJSONObject("result");
        if (JsonUtil.notEmpty(result)) {
            t = result.getIntValue("videoCount");
            JSONArray mvArray = result.getJSONArray("videos");
            if (mvArray == null) return CommonResult.create();
            for (int i = 0, len = mvArray.size(); i < len; i++) {
                JSONObject mvJson = mvArray.getJSONObject(i);

                Integer type = mvJson.getIntValue("type");
                String mvId = mvJson.getString("vid");
                String mvName = mvJson.getString("title");
                ArtistCredits mvJsonCredits = SdkUtil.parseArtists(mvJson);
                String creator = mvJsonCredits.names;
                String creatorId = mvJsonCredits.ids;
                Long playCount = mvJson.getLong("playTime");
                Double duration = mvJson.getDouble("durationms") / 1000;
                String coverImgUrl = mvJson.getString("coverUrl");

                NetMvInfo mvInfo = new NetMvInfo();
                // 网易云视频和 MV 分开了
                mvInfo.setType(type == 1 ? MvInfoType.VIDEO : MvInfoType.MV);
                mvInfo.setId(mvId);
                mvInfo.setName(mvName);
                mvInfo.setArtist(creator);
                mvInfo.setCreatorId(creatorId);
                mvInfo.setPlayCount(playCount);
                mvInfo.setDuration(duration);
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
