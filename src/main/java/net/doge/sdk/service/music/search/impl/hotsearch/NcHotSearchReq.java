package net.doge.sdk.service.music.search.impl.hotsearch;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.infra.http.constant.Method;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class NcHotSearchReq {
    private static final class Holder {
        static final NcHotSearchReq INSTANCE = new NcHotSearchReq();
    }

    private NcHotSearchReq() {
    }

    public static NcHotSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 热搜 API (网易云)
    private final String HOT_SEARCH_NC_API = "https://music.163.com/api/search/chart/detail";

    /**
     * 获取热搜
     *
     * @return
     */
    public List<String> getHotSearch() {
        List<String> r = new ArrayList<>();

        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.eapi("/api/search/chart/detail");
        String hotSearchBody = SdkCommon.ncRequest(Method.POST, HOT_SEARCH_NC_API, "{\"id\":\"HOT_SEARCH_SONG#@#\"}", options)
                .executeAsStr();
        JSONObject hotSearchJson = JSONObject.parseObject(hotSearchBody);
        JSONObject data = hotSearchJson.getJSONObject("data");
        JSONArray hotSearchArray = data.getJSONArray("itemList");
        for (int i = 0, len = hotSearchArray.size(); i < len; i++) {
            JSONObject keywordJson = hotSearchArray.getJSONObject(i);
            r.add(keywordJson.getString("searchWord"));
        }
        return r;
    }
}
