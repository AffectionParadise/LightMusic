package net.doge.sdk.service.mv.rcmd.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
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
import net.doge.util.core.text.LangUtil;
import net.doge.util.core.time.TimeUtil;
import net.doge.util.media.DurationUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HkRecommendMvReq {
    private static final class Holder {
        static final HkRecommendMvReq INSTANCE = new HkRecommendMvReq();
    }

    private HkRecommendMvReq() {
    }

    public static HkRecommendMvReq getInstance() {
        return Holder.INSTANCE;
    }

    // 猜你喜欢视频 API (好看)
    private final String GUESS_VIDEO_HK_API = "https://haokan.baidu.com/videoui/api/Getvideolandfeed";
    // 榜单视频 API (好看)
    private final String TOP_VIDEO_HK_API
            = "https://haokan.baidu.com/videoui/page/pc/toplist";
    // 推荐视频 API (好看)
    private final String RECOMMEND_VIDEO_HK_API = "https://haokan.baidu.com/web/video/feed";

    /**
     * 猜你喜欢视频
     */
    public CommonResult<NetMvInfo> getGuessVideo(int page, int limit) {
        List<NetMvInfo> r = new ArrayList<>();
        int t;

        Map<String, Object> params = new HashMap<>();
        params.put("time", System.currentTimeMillis());
        String mvInfoBody = HttpRequest.get(GUESS_VIDEO_HK_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
        JSONObject data = mvInfoJson.getJSONObject("data");
        JSONArray mvArray = data.getJSONArray("apiData");
        t = mvArray.size();
        for (int i = (page - 1) * limit, len = Math.min(mvArray.size(), page * limit); i < len; i++) {
            JSONObject mvJson = mvArray.getJSONObject(i);

            String mvId = mvJson.getString("id");
            String mvName = mvJson.getString("title");
            String artistName = mvJson.getString("author");
//                String creatorId = mvJson.getString("author_id");
            Long playCount = LangUtil.parseNumber(mvJson.getString("fmplaycnt"));
            String coverImgUrl = "https:" + mvJson.getString("poster");
            Double duration = DurationUtil.toSeconds(mvJson.getString("time_length"));
            String pubTime = TimeUtil.msToDate(mvJson.getLong("publish_time") * 1000);

            NetMvInfo mvInfo = new NetMvInfo();
            mvInfo.setSource(NetResourceSource.HK);
            mvInfo.setId(mvId);
            mvInfo.setName(mvName);
            mvInfo.setArtist(artistName);
//                mvInfo.setCreatorId(creatorId);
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

    /**
     * 榜单视频
     */
    public CommonResult<NetMvInfo> getTopVideo(int page, int limit) {
        List<NetMvInfo> r = new ArrayList<>();
        int t;

        Map<String, Object> params = new HashMap<>();
        params.put("type", "hotvideo");
        params.put("sfrom", "haokan_web_banner");
        params.put("page", page);
        params.put("pageSize", limit);
        params.put("_format", "json");
        String mvInfoBody = HttpRequest.get(TOP_VIDEO_HK_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
        JSONObject data = mvInfoJson.getJSONObject("apiData").getJSONObject("response");
        t = data.getIntValue("total_page") * limit;
        JSONArray mvArray = data.getJSONArray("video");
        for (int i = 0, len = mvArray.size(); i < len; i++) {
            JSONObject mvJson = mvArray.getJSONObject(i);

            String mvId = mvJson.getString("vid");
            String mvName = mvJson.getString("title");
            String artistName = mvJson.getString("author");
            String creatorId = mvJson.getString("third_id");
            Long playCount = mvJson.getLong("hot");
            String coverImgUrl = mvJson.getString("poster");
            Double duration = mvJson.getDouble("duration");
            String pubTime = mvJson.getString("publish_time").replaceAll("[发布时间：日]", "").replaceAll("年|月", "-");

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

    /**
     * 分类推荐视频
     */
    public CommonResult<NetMvInfo> getRecommendVideo(String tag, int limit) {
        List<NetMvInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.MV.find(tag);

        String param = entry.value(TagModule.RECOMMEND_VIDEO_HK);
        if (StringUtil.notEmpty(param)) {
            Map<String, Object> params = new HashMap<>();
            params.put("tab", param);
            params.put("act", "pcFeed");
            params.put("pd", "pc");
            params.put("num", limit);
            params.put("shuaxin_id", "1661766211525");
            String mvInfoBody = HttpRequest.get(RECOMMEND_VIDEO_HK_API)
                    .queryParams(params)
                    .cookie(SdkCommon.HK_COOKIE)
                    .executeAsStr();
            JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
            JSONObject data = mvInfoJson.getJSONObject("data").getJSONObject("response");
            JSONArray mvArray = data.getJSONArray("videos");
            t = limit;
            for (int i = 0, len = mvArray.size(); i < len; i++) {
                JSONObject mvJson = mvArray.getJSONObject(i);

                String mvId = mvJson.getString("id");
                String mvName = mvJson.getString("title");
                String artistName = mvJson.getString("source_name");
                String creatorId = mvJson.getString("third_id");
                Long playCount = mvJson.getLong("playcnt");
                String coverImgUrl = mvJson.getString("poster_pc");
                Double duration = DurationUtil.toSeconds(mvJson.getString("duration"));
                String pubTime = mvJson.getString("publish_time").replaceAll("[年月]", "-").replace("日", "");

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
        }
        return new CommonResult<>(r, t);
    }
}