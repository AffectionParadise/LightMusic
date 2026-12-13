package net.doge.sdk.service.mv.tag.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.provider.kg.KgReqOptEnum;
import net.doge.sdk.provider.kg.KgReqOptsBuilder;
import net.doge.util.core.text.RegexUtil;

import java.util.HashMap;
import java.util.Map;

public class KgMvTagReq {
    private static final class Holder {
        static final KgMvTagReq INSTANCE = new KgMvTagReq();
    }

    private KgMvTagReq() {
    }

    public static KgMvTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // MV 标签 API (酷狗)
    private final String MV_TAG_KG_API = "http://mobileservice.kugou.com/api/v5/video/recommend_channel";
    // 编辑精选标签 API (酷狗)
    private final String IP_TAG_KG_API = "/v1/zone/index";

    /**
     * MV 标签
     *
     * @return
     */
    public void initMvTag(TagTable.Builder entries) {
        Map<String, Object> params = new HashMap<>();
        params.put("version", 9108);
        params.put("type", 2);
        String mvTagBody = HttpRequest.get(MV_TAG_KG_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject mvTagJson = JSONObject.parseObject(mvTagBody);
        JSONArray tags = mvTagJson.getJSONObject("data").getJSONArray("list");
        for (int i = 0, len = tags.size(); i < len; i++) {
            JSONObject tagJson = tags.getJSONObject(i);

            String name = tagJson.getString("name");
            String id = tagJson.getString("channel_id");

            entries.put(name, TagModule.RECOMMEND_MV_KG, id);
        }
    }

    /**
     * 编辑精选标签
     *
     * @return
     */
    public void initIpTag(TagTable.Builder entries) {
        Map<KgReqOptEnum, Object> options = KgReqOptsBuilder.androidGet(IP_TAG_KG_API);
        String tagBody = SdkCommon.kgRequest(null, null, options)
                .header("x-router", "yuekucategory.kugou.com")
                .executeAsStr();
        JSONArray tags = JSONObject.parseObject(tagBody).getJSONObject("data").getJSONArray("list");
        for (int i = 0, len = tags.size(); i < len; i++) {
            JSONObject tag = tags.getJSONObject(i);

            String id = RegexUtil.getGroup1("ip_id%3D(\\d+)", tag.getString("special_link"));
            String name = tag.getString("name");

            entries.put(name, TagModule.IP_MV_KG, id);
        }
    }
}
