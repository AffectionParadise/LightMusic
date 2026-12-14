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
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.core.text.StringUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LzRecommendMvReq {
    private static final class Holder {
        static final LzRecommendMvReq INSTANCE = new LzRecommendMvReq();
    }

    private LzRecommendMvReq() {
    }

    public static LzRecommendMvReq getInstance() {
        return Holder.INSTANCE;
    }

    // 视频 API (李志)
    private final String VIDEO_LZ_API = "https://www.lizhinb.com/api/v1/videos";
    // 视频接口固定每页 24 条，不支持 per_page。
    private static final int VIDEO_PAGE_SIZE = 24;

    /**
     * 视频
     */
    public CommonResult<NetMvInfo> getVideo(String tag, int page, int limit) {
        if (page < 1 || limit < 1) return CommonResult.create();
        TagTable.Entry entry = Tags.MV.find(tag);
        String category = entry.value(TagModule.VIDEO_LZ);
        if (StringUtil.isEmpty(category) && StringUtil.notEmpty(tag) && !TagTable.isDefault(tag))
            return CommonResult.create();

        List<NetMvInfo> r = new ArrayList<>();
        int t = 0;
        long offset = (long) (page - 1) * limit;
        long apiPage = offset / VIDEO_PAGE_SIZE + 1;
        int start = (int) (offset % VIDEO_PAGE_SIZE);

        Map<String, Object> params = new HashMap<>();
        params.put("category", category);
        while (r.size() < limit) {
            params.put("page", apiPage);
            String mvInfoBody = HttpRequest.get(VIDEO_LZ_API)
                    .queryParams(params)
                    .executeAsStrIfSuccessful();
            if (mvInfoBody == null || !JsonUtil.isValidObject(mvInfoBody)) break;
            JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
            t = mvInfoJson.getIntValue("total");
            JSONArray mvArray = mvInfoJson.getJSONArray("items");
            if (JsonUtil.isEmpty(mvArray)) break;
            for (int i = start, len = mvArray.size(); i < len && r.size() < limit; i++) {
                JSONObject mvJson = mvArray.getJSONObject(i);

                String id = mvJson.getString("slug");
                String name = mvJson.getString("title");
                String artist = "李志";
                String coverImgUrl = mvJson.getString("image");
                String pubTime = mvJson.getString("year");

                NetMvInfo mvInfo = new NetMvInfo();
                mvInfo.setSource(NetResourceSource.LZ);
                mvInfo.setId(id);
                mvInfo.setName(name);
                mvInfo.setArtist(artist);
                mvInfo.setCoverImgUrl(coverImgUrl);
                mvInfo.setPubTime(pubTime);
                if (StringUtil.notEmpty(coverImgUrl)) SdkTasks.loadImage(mvInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractMvCover(coverImgUrl);
                    mvInfo.setCoverImgThumb(coverImgThumb);
                });

                r.add(mvInfo);
            }
            if (apiPage >= mvInfoJson.getIntValue("pages")) break;
            apiPage++;
            start = 0;
        }
        return new CommonResult<>(r, t);
    }
}
