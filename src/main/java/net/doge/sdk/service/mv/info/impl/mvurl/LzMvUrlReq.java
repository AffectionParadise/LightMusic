package net.doge.sdk.service.mv.info.impl.mvurl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMvInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.infra.http.HttpResponse;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.core.text.StringUtil;

import java.util.HashMap;
import java.util.Map;

public class LzMvUrlReq {
    private static final class Holder {
        static final LzMvUrlReq INSTANCE = new LzMvUrlReq();
    }

    private LzMvUrlReq() {
    }

    public static LzMvUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    // 视频详情 API (李志)
    private final String VIDEO_DETAIL_LZ_API = "https://www.lizhinb.com/api/v1/videos";
    // 播放会话 API (李志)
    private final String VIDEO_SESSION_LZ_API = "https://www.lizhinb.com/api/v1/music/session";
    // 视频链接获取 API (李志)
    private final String VIDEO_URL_LZ_API = "https://www.lizhinb.com/api/v1/video/play";

    /**
     * 根据 MV id 获取 MV 视频链接
     */
    public String fetchMvUrl(NetMvInfo mvInfo) {
        String id = mvInfo.getId();
        if (StringUtil.isEmpty(id)) return "";
        String mvInfoBody = HttpRequest.get(VIDEO_DETAIL_LZ_API)
                .pathSegment(id)
                .executeAsStrIfSuccessful();
        if (mvInfoBody == null || !JsonUtil.isValidObject(mvInfoBody)) return "";
        JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
        JSONArray episodes = mvInfoJson.getJSONArray("episodes");
        if (JsonUtil.isEmpty(episodes)) return "";

        // 推荐列表以合集为单位，与站点默认选择一致，播放首集的免费线路。
        JSONObject episode = episodes.getJSONObject(0);
        if (episode == null) return "";
        long episodeId = episode.getLongValue("id");
        JSONArray lines = episode.getJSONArray("lines");
        if (episodeId <= 0 || lines == null || !lines.contains("free")) return "";

        String cookie, csrf;
        try (HttpResponse response = HttpRequest.get(VIDEO_SESSION_LZ_API).execute()) {
            if (!response.isSuccessful()) return "";
            cookie = response.cookiesFor(VIDEO_URL_LZ_API);
            String sessionBody = response.body();
            if (sessionBody == null || !JsonUtil.isValidObject(sessionBody)) return "";
            csrf = JSONObject.parseObject(sessionBody).getString("csrf");
        }
        if (StringUtil.isEmpty(cookie) || StringUtil.isEmpty(csrf)) return "";

        Map<String, Object> params = new HashMap<>();
        params.put("episodeId", episodeId);
        params.put("line", "free");
        String mvUrlBody = HttpRequest.post(VIDEO_URL_LZ_API)
                .cookie(cookie)
                .header("X-CSRF-TOKEN", csrf)
                .header("Accept", "application/json")
                .jsonBody(JSON.toJSONString(params))
                .executeAsStrIfSuccessful();
        if (mvUrlBody == null || !JsonUtil.isValidObject(mvUrlBody)) return "";
        String playUrl = JSONObject.parseObject(mvUrlBody).getString("url");
        return playUrl != null && playUrl.startsWith("https://") ? playUrl : "";
    }
}
