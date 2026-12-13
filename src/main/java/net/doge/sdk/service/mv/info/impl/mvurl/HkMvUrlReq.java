package net.doge.sdk.service.mv.info.impl.mvurl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMvInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.playback.VideoQuality;
import net.doge.util.core.collection.ArrayUtil;

import java.util.HashMap;
import java.util.Map;

public class HkMvUrlReq {
    private static final class Holder {
        static final HkMvUrlReq INSTANCE = new HkMvUrlReq();
    }

    private HkMvUrlReq() {
    }

    public static HkMvUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    // MV 视频链接获取 API (好看)
    private final String MV_URL_HK_API = "https://haokan.baidu.com/v";

    /**
     * 根据 MV id 获取 MV 视频链接
     */
    public String fetchMvUrl(NetMvInfo mvInfo, boolean forDownload) {
        return fetchMvUrl(mvInfo, VideoQuality.request(forDownload).quality);
    }

    public String fetchMvUrl(NetMvInfo mvInfo, int requestedQuality) {
        String id = mvInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("vid", id);
        params.put("_format", "json");
        String mvBody = HttpRequest.get(MV_URL_HK_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(mvBody).getJSONObject("data");
        JSONArray urlArray = data.getJSONObject("apiData").getJSONObject("curVideoMeta").getJSONArray("clarityUrl");
        String quality;
        String[] qs = {"1080p", "sc", "hd", "sd"};
        switch (requestedQuality) {
            case VideoQuality.UHD:
            case VideoQuality.FHD:
                quality = "1080p";
                break;
            case VideoQuality.HD:
                quality = "sc";
                break;
            case VideoQuality.SD:
                quality = "hd";
                break;
            default:
                quality = "sd";
                break;
        }
        for (int i = urlArray.size() - 1; i >= 0; i--) {
            JSONObject urlJson = urlArray.getJSONObject(i);
            if (ArrayUtil.indexOf(qs, quality) > ArrayUtil.indexOf(qs, urlJson.getString("key"))) continue;
            return urlJson.getString("url");
        }
        return "";
    }
}
