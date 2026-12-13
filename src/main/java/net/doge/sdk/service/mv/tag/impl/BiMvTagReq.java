package net.doge.sdk.service.mv.tag.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;

public class BiMvTagReq {
    private static final class Holder {
        static final BiMvTagReq INSTANCE = new BiMvTagReq();
    }

    private BiMvTagReq() {
    }

    public static BiMvTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 每周必看视频标签 API (酷狗)
    private final String POP_SERIES_TAG_BI_API = "https://api.bilibili.com/x/web-interface/popular/series/list";

    /**
     * 每周必看视频标签
     *
     * @return
     */
    public void initPopSeriesVideoTag(TagTable.Builder entries) {
        String mvTagBody = HttpRequest.get(POP_SERIES_TAG_BI_API)
                .executeAsStr();
        JSONObject mvTagJson = JSONObject.parseObject(mvTagBody);
        JSONObject data = mvTagJson.getJSONObject("data");
        JSONArray tags = data.getJSONArray("list");
        for (int i = 0, len = tags.size(); i < len; i++) {
            JSONObject tagJson = tags.getJSONObject(i);

            String name = tagJson.getString("subject");
            String id = tagJson.getString("number");

            entries.put(name, TagModule.POP_SERIES_VIDEO_BI, id);
        }
    }
}
