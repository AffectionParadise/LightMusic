package net.doge.sdk.service.mv.tag.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.core.text.StringUtil;

import java.util.HashMap;
import java.util.Map;

public class LzMvTagReq {
    private static final class Holder {
        static final LzMvTagReq INSTANCE = new LzMvTagReq();
    }

    private LzMvTagReq() {
    }

    public static LzMvTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 视频标签 API (李志)
    private final String VIDEO_TAG_LZ_API = "https://www.lizhinb.com/api/v1/videos";

    /**
     * 视频标签
     */
    public void initVideoTag(TagTable.Builder entries) {
        Map<String, Object> params = new HashMap<>();
        params.put("page", 1);
        String mvTagBody = HttpRequest.get(VIDEO_TAG_LZ_API)
                .queryParams(params)
                .executeAsStrIfSuccessful();
        if (mvTagBody == null || !JsonUtil.isValidObject(mvTagBody)) return;
        JSONObject mvTagJson = JSONObject.parseObject(mvTagBody);
        JSONArray tags = mvTagJson.getJSONArray("categories");
        if (JsonUtil.isEmpty(tags)) return;
        for (int i = 0, len = tags.size(); i < len; i++) {
            String name = tags.getString(i);
            if (StringUtil.isEmpty(name) || "全部".equals(name)) continue;

            entries.put(name, TagModule.VIDEO_LZ, name);
        }
    }
}
