package net.doge.sdk.service.mv.info.impl.mvurl;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMvInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.playback.VideoQuality;
import net.doge.util.core.json.JsonUtil;

import java.util.HashMap;
import java.util.Map;

public class KgMvUrlReq {
    private static final class Holder {
        static final KgMvUrlReq INSTANCE = new KgMvUrlReq();
    }

    private KgMvUrlReq() {
    }

    public static KgMvUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    // MV 视频链接获取 API (酷狗)
    private final String MV_URL_KG_API = "http://m.kugou.com/app/i/mv.php";
    //    private final String MV_URL_KG_API = "/v2/interface/index";

    /**
     * 根据 MV id 获取 MV 视频链接
     */
    public String fetchMvUrl(NetMvInfo mvInfo, boolean forDownload) {
        return fetchMvUrl(mvInfo, VideoQuality.request(forDownload).quality);
    }

    public String fetchMvUrl(NetMvInfo mvInfo, int requestedQuality) {
        String id = mvInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("cmd", 100);
        params.put("hash", id);
        params.put("ismp3", 1);
        params.put("ext", "mp4");
        String mvBody = HttpRequest.get(MV_URL_KG_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(mvBody).getJSONObject("mvdata");
        // 高画质优先
        int quality = requestedQuality;
        JSONObject mvJson = quality >= VideoQuality.FHD ? data.getJSONObject("rq") : null;
        if (JsonUtil.isEmpty(mvJson))
            mvJson = quality >= VideoQuality.HD ? data.getJSONObject("sq") : null;
        if (JsonUtil.isEmpty(mvJson))
            mvJson = quality >= VideoQuality.SD ? data.getJSONObject("hd") : null;
        if (JsonUtil.isEmpty(mvJson))
            mvJson = quality >= VideoQuality.SD ? data.getJSONObject("sd") : null;
        if (JsonUtil.isEmpty(mvJson)) mvJson = data.getJSONObject("le");
        return mvJson.getString("downurl");

        // 部分参数缺失，继续使用旧接口
//            Map<KugouReqOptEnum, Object> options = KugouReqOptsBuilder.androidGetWithKey(MV_URL_KG_API);
//            Map<String, Object> params = new TreeMap<>();
//            params.put("backupdomain", 1);
//            params.put("cmd", 123);
//            params.put("ext", "mp4");
//            params.put("ismp3", 0);
//            params.put("hash", id);
//            params.put("pid", 1);
//            params.put("type", 1);
//            String mvBody = SdkCommon.kgRequest(params, null, options)
//                    .header("x-router", "trackermv.kugou.com")
//                    .executeAsync()
//                    .body();
//            JSONObject data = JSONObject.parseObject(mvBody).getJSONObject("data").getJSONObject(id.toLowerCase());
//            return data.getString("downurl");
    }
}
