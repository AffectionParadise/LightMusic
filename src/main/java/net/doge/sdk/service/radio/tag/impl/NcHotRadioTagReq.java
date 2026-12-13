package net.doge.sdk.service.radio.tag.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.constant.Method;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;

import java.util.Map;

public class NcHotRadioTagReq {
    private static final class Holder {
        static final NcHotRadioTagReq INSTANCE = new NcHotRadioTagReq();
    }

    private NcHotRadioTagReq() {
    }

    public static NcHotRadioTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 分类热门电台标签 API (网易云)
    private final String HOT_RADIO_TAG_NC_API = "https://music.163.com/weapi/djradio/home/category/recommend";
    // 分类推荐电台标签 API (网易云)
    private final String RECOMMEND_RADIO_TAG_NC_API = "https://music.163.com/weapi/djradio/category/get";

    /**
     * 分类热门电台标签
     *
     * @return
     */
    public void initHotRadioTag(TagTable.Builder entries) {
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String radioTagBody = SdkCommon.ncRequest(Method.POST, HOT_RADIO_TAG_NC_API, "{}", options)
                .executeAsStr();
        JSONObject radioTagJson = JSONObject.parseObject(radioTagBody);
        JSONArray tags = radioTagJson.getJSONArray("data");
        for (int i = 0, len = tags.size(); i < len; i++) {
            JSONObject tagJson = tags.getJSONObject(i);

            String name = tagJson.getString("categoryName");
            String id = tagJson.getString("categoryId");

            entries.put(name, TagModule.CAT_HOT_RADIO_NC, id);
        }
    }

    /**
     * 分类推荐电台标签
     *
     * @return
     */
    public void initRecRadioTag(TagTable.Builder entries) {
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String radioTagBody = SdkCommon.ncRequest(Method.POST, RECOMMEND_RADIO_TAG_NC_API, "{}", options)
                .executeAsStr();
        JSONObject radioTagJson = JSONObject.parseObject(radioTagBody);
        JSONArray tags = radioTagJson.getJSONArray("categories");
        for (int i = 0, len = tags.size(); i < len; i++) {
            JSONObject tagJson = tags.getJSONObject(i);

            String name = tagJson.getString("name");
            String id = tagJson.getString("id");

            entries.put(name, TagModule.CAT_REC_RADIO_NC, id);
        }
    }
}
