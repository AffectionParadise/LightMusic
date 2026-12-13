package net.doge.sdk.service.mv.info.impl.mvurl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMvInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.playback.VideoQuality;
import net.doge.util.core.collection.ArrayUtil;

import java.util.HashMap;
import java.util.Map;

public class FsMvUrlReq {
    private static final class Holder {
        static final FsMvUrlReq INSTANCE = new FsMvUrlReq();
    }

    private FsMvUrlReq() {
    }

    public static FsMvUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    // MV 视频链接获取 API (5sing)
    private final String MV_URL_FS_API = "http://service.5sing.kugou.com/mv/play";

    /**
     * 根据 MV id 获取 MV 视频链接
     */
    public String fetchMvUrl(NetMvInfo mvInfo, boolean forDownload) {
        return fetchMvUrl(mvInfo, VideoQuality.request(forDownload).quality);
    }

    public String fetchMvUrl(NetMvInfo mvInfo, int requestedQuality) {
        String id = mvInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("mvId", id);
        String mvBody = HttpRequest.get(MV_URL_FS_API)
                .queryParams(params)
                .executeAsStr();
        JSONArray urlArray = JSONObject.parseObject(mvBody).getJSONArray("data");
        String quality;
        String[] qs = {"超清", "高清", "标清"};
        switch (requestedQuality) {
            case VideoQuality.UHD:
            case VideoQuality.FHD:
            case VideoQuality.HD:
                quality = "超清";
                break;
            case VideoQuality.SD:
                quality = "高清";
                break;
            default:
                quality = "标清";
                break;
        }
        for (int i = 0, s = urlArray.size(); i < s; i++) {
            JSONObject urlJson = urlArray.getJSONObject(i);
            if (ArrayUtil.indexOf(qs, quality) > ArrayUtil.indexOf(qs, urlJson.getString("title"))) continue;
            return urlJson.getString("url");
        }
        return "";
    }
}
