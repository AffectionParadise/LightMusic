package net.doge.sdk.service.radio.tag.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;
import net.doge.util.core.json.JsonUtil;

import java.util.HashMap;
import java.util.Map;

public class MgHotRadioTagReq {
    private static final class Holder {
        static final MgHotRadioTagReq INSTANCE = new MgHotRadioTagReq();
    }

    private MgHotRadioTagReq() {
    }

    public static MgHotRadioTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 分类电台标签 API (咪咕)
    private final String HOT_RADIO_TAG_MG_API = "https://app.c.nf.migu.cn/pc/bmw/page-data/music-radio/v1.0";

    /**
     * 分类电台标签
     *
     * @return
     */
    public void initHotRadioTag(TagTable.Builder entries) {
        Map<String, Object> params = new HashMap<>();
        params.put("templateVersion", 1);
        String radioTagBody = HttpRequest.get(HOT_RADIO_TAG_MG_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject radioTagJson = JSONObject.parseObject(radioTagBody);
        JSONObject data = radioTagJson.getJSONObject("data");
        JSONArray contents = data.getJSONArray("contents");
        JSONArray subContents = JsonUtil.findObject(contents, "title", "分类电台").getJSONArray("contents");
        for (int i = 0, len = subContents.size(); i < len; i++) {
            JSONObject tagJson = subContents.getJSONObject(i);
            if (!tagJson.containsKey("columnId")) continue;
            JSONObject tag = tagJson.getJSONArray("contents").getJSONObject(0);

            String name = tag.getString("txt");
            String id = tag.getString("txt2");

            entries.put(name, TagModule.CAT_RADIO_MG, id);
        }
    }
}
