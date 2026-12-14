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
import net.doge.sdk.provider.kg.KgReqOptEnum;
import net.doge.sdk.provider.kg.KgReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.StringUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KgRecommendMvReq {
    private static final class Holder {
        static final KgRecommendMvReq INSTANCE = new KgRecommendMvReq();
    }

    private KgRecommendMvReq() {
    }

    public static KgRecommendMvReq getInstance() {
        return Holder.INSTANCE;
    }

    // 推荐 MV API (酷狗)
    private final String RECOMMEND_MV_KG_API = "http://mobilecdnbj.kugou.com/api/v5/video/list";
    // 编辑精选 MV API (酷狗)
    private final String IP_MV_KG_API = "/openapi/v1/ip/videos";

    /**
     * 推荐 MV
     */
    public CommonResult<NetMvInfo> getRecommendMv(String tag, int page, int limit) {
        List<NetMvInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.MV.find(tag);

        String param = entry.value(TagModule.RECOMMEND_MV_KG);
        if (StringUtil.notEmpty(param)) {
            Map<String, Object> params = new HashMap<>();
            params.put("sort", 4);
            params.put("id", param);
            params.put("page", page);
            params.put("pagesize", limit);
            String mvInfoBody = HttpRequest.get(RECOMMEND_MV_KG_API)
                    .queryParams(params)
                    .executeAsStr();
            JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
            JSONObject data = mvInfoJson.getJSONObject("data");
            t = data.getIntValue("total");
            JSONArray mvArray = data.getJSONArray("info");
            for (int i = 0, len = mvArray.size(); i < len; i++) {
                JSONObject mvJson = mvArray.getJSONObject(i);

                String mvId = mvJson.getString("mvhash");
                String mvName = mvJson.getString("videoname");
                ArtistCredits credits = SdkUtil.parseArtists(mvJson);
                String artistName = credits.names;
                String creatorId = credits.ids;
                Long playCount = mvJson.getLong("playcount");
                Double duration = mvJson.getDouble("duration") / 1000;
                String pubTime = mvJson.getString("publish").split(" ")[0];
                String coverImgUrl = mvJson.getString("img").replace("/{size}", "");

                NetMvInfo mvInfo = new NetMvInfo();
                mvInfo.setSource(NetResourceSource.KG);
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
     * 编辑精选 MV
     */
    public CommonResult<NetMvInfo> getIpMv(String tag, int page, int limit) {
        List<NetMvInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.MV.find(tag);

        String param = entry.value(TagModule.IP_MV_KG);
        if (StringUtil.notEmpty(param)) {
            Map<KgReqOptEnum, Object> options = KgReqOptsBuilder.androidPost(IP_MV_KG_API);
            String dat = String.format("{\"is_publish\":1,\"ip_id\":\"%s\",\"sort\":3,\"page\":%s,\"pagesize\":%s,\"query\":1}", param, page, limit);
            String mvInfoBody = SdkCommon.kgRequest(null, dat, options)
                    .executeAsStr();
            JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
            t = mvInfoJson.getIntValue("total");
            JSONArray mvArray = mvInfoJson.getJSONArray("data");
            for (int i = 0, len = mvArray.size(); i < len; i++) {
                JSONObject mvJson = mvArray.getJSONObject(i);
                JSONObject base = mvJson.getJSONObject("base");
                JSONObject h264 = mvJson.getJSONObject("h264");
                JSONObject extra = mvJson.getJSONObject("extra");

                String mvId = h264.getString("sd_hash");
                String mvName = base.getString("mv_name");
                ArtistCredits credits = SdkUtil.parseArtists(mvJson).supplement(SdkUtil.parseArtists(base));
                String artistName = credits.names;
                String creatorId = credits.ids;
                Long playCount = extra.getLong("hit");
                Double duration = base.getDouble("duration") / 1000;
                String pubTime = base.getString("publish_time").split(" ")[0];
                String coverImgUrl = base.getString("hdpic").replace("/{size}", "");

                NetMvInfo mvInfo = new NetMvInfo();
                mvInfo.setSource(NetResourceSource.KG);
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
}
