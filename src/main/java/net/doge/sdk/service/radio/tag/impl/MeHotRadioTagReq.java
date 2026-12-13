package net.doge.sdk.service.radio.tag.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;
import net.doge.util.core.json.JsonUtil;

public class MeHotRadioTagReq {
    private static final class Holder {
        static final MeHotRadioTagReq INSTANCE = new MeHotRadioTagReq();
    }

    private MeHotRadioTagReq() {
    }

    public static MeHotRadioTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 广播剧标签 API (猫耳)
    private final String RADIO_TAG_ME_API = "https://www.missevan.com/dramaapi/tag";

    /**
     * 广播剧标签
     *
     * @return
     */
    public void initRadioTag(TagTable.Builder entries) {
        String radioTagBody = HttpRequest.get(RADIO_TAG_ME_API)
                .executeAsStr();
        JSONObject radioTagJson = JSONObject.parseObject(radioTagBody);
        JSONObject tags = radioTagJson.getJSONObject("info");
        final String[] cats = {"integrity", "age", "tags"};
        for (int i = 0, len = cats.length; i < len; i++) {
            JSONArray tagArray = tags.getJSONArray(cats[i]);
            if (JsonUtil.isEmpty(tagArray)) continue;
            for (int j = 0, s = tagArray.size(); j < s; j++) {
                JSONObject tagJson = tagArray.getJSONObject(j);

                String name = tagJson.getString("name");
                String id = tagJson.getString("id");

                if (i == 0) id = String.format("%s 0 0", id);
                else if (i == 1) id = String.format("0 %s 0", id);
                else id = String.format("0 0 %s", id);
                entries.put(name, TagModule.CAT_RADIO_ME, id);
            }
        }
    }
}
