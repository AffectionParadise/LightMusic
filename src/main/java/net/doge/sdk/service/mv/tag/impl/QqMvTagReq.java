package net.doge.sdk.service.mv.tag.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;

public class QqMvTagReq {
    private static final class Holder {
        static final QqMvTagReq INSTANCE = new QqMvTagReq();
    }

    private QqMvTagReq() {
    }

    public static QqMvTagReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * MV 标签
     *
     * @return
     */
    public void initMvTag(TagTable.Builder entries) {
        String mvTagBody = HttpRequest.post(SdkCommon.MAIN_QQ_API)
                .jsonBody("{\"comm\":{\"ct\":24},\"mv_tag\":{\"module\":\"MvService.MvInfoProServer\",\"method\":\"GetAllocTag\",\"param\":{}}}")
                .executeAsStr();
        JSONObject mvTagJson = JSONObject.parseObject(mvTagBody);
        JSONArray tags = mvTagJson.getJSONObject("mv_tag").getJSONObject("data").getJSONArray("version");
        for (int i = 0, len = tags.size(); i < len; i++) {
            JSONObject tagJson = tags.getJSONObject(i);

            String name = tagJson.getString("name");
            if ("全部".equals(name)) continue;
            String id = tagJson.getString("id");

            entries.put(name, TagModule.RECOMMEND_MV_QQ, "15");
            entries.put(name, TagModule.RECOMMEND_MV_QQ_2, id);
        }
    }
}
