package net.doge.sdk.service.music.search.impl.searchsuggestion;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.infra.http.HttpResponse;
import net.doge.sdk.common.SdkCommon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MgSearchSuggestionReq {
    private static final class Holder {
        static final MgSearchSuggestionReq INSTANCE = new MgSearchSuggestionReq();
    }

    private MgSearchSuggestionReq() {
    }

    public static MgSearchSuggestionReq getInstance() {
        return Holder.INSTANCE;
    }

    // 搜索建议 API (咪咕)
    private final String SEARCH_SUGGESTION_MG_API = "https://app.u.nf.migu.cn/pc/resource/content/tone_search_suggest/v1.0";

    /**
     * 获取搜索建议
     *
     * @return
     */
    public List<String> getSearchSuggestion(String keyword) {
        List<String> r = new ArrayList<>();

        Map<String, Object> params = new HashMap<>();
        params.put("text", keyword);
        HttpResponse resp = SdkCommon.kwRequest(SEARCH_SUGGESTION_MG_API)
                .queryParams(params)
                .execute();
        if (resp.isSuccessful()) {
            JSONObject searchSuggestionJson = JSONObject.parseObject(resp.body());
            JSONArray data = searchSuggestionJson.getJSONObject("data").getJSONArray("songList");
            for (int i = 0, len = data.size(); i < len; i++) {
                r.add(data.getJSONObject(i).getString("songName"));
            }
        }
        return r;
    }
}
