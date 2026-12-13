package net.doge.sdk.service.artist.tag.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.provider.kg.KgReqOptEnum;
import net.doge.sdk.provider.kg.KgReqOptsBuilder;
import net.doge.util.core.text.RegexUtil;

import java.util.Map;

public class KgArtistTagReq {
    private static final class Holder {
        static final KgArtistTagReq INSTANCE = new KgArtistTagReq();
    }

    private KgArtistTagReq() {
    }

    public static KgArtistTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 编辑精选标签 API (酷狗)
    private final String IP_TAG_KG_API = "/v1/zone/index";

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

            entries.put(name, TagModule.IP_ARTIST_KG, id);
        }
    }
}
