package net.doge.sdk.service.mv.info.impl.mvurl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMvInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.playback.VideoQuality;

import java.util.HashMap;
import java.util.Map;

public class YyMvUrlReq {
    private static final class Holder {
        static final YyMvUrlReq INSTANCE = new YyMvUrlReq();
    }

    private YyMvUrlReq() {
    }

    public static YyMvUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    // MV 视频链接获取 API (音悦台)
    private final String MV_URL_YY_API = "https://video-api.yinyuetai.com/video/get";

    /**
     * 根据 MV id 获取 MV 视频链接
     */
    public String fetchMvUrl(NetMvInfo mvInfo, boolean forDownload) {
        return fetchMvUrl(mvInfo, VideoQuality.request(forDownload).quality);
    }

    public String fetchMvUrl(NetMvInfo mvInfo, int requestedQuality) {
        String id = mvInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        String mvBody = HttpRequest.get(MV_URL_YY_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(mvBody).getJSONObject("data");
        JSONArray urlArray = data.getJSONObject("fullClip").getJSONArray("urls");
        int quality = requestedQuality;
        for (int i = 0, s = urlArray.size(); i < s; i++) {
            JSONObject urlJson = urlArray.getJSONObject(i);
            int streamType = urlJson.getIntValue("streamType");
            if (quality >= VideoQuality.FHD && streamType <= 1
                    || quality < VideoQuality.FHD && streamType > 1)
                return urlJson.getString("url");
        }
        return "";
    }
}
