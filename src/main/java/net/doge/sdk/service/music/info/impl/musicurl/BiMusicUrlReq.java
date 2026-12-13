package net.doge.sdk.service.music.info.impl.musicurl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;

import java.util.HashMap;
import java.util.Map;

public class BiMusicUrlReq {
    private static final class Holder {
        static final BiMusicUrlReq INSTANCE = new BiMusicUrlReq();
    }

    private BiMusicUrlReq() {
    }

    public static BiMusicUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲 URL 获取 API (哔哩哔哩)
    private final String SONG_URL_BI_API = "https://www.bilibili.com/audio/music-service-c/web/url";

    /**
     * 根据歌曲 id 获取歌曲地址
     */
    public String fetchMusicUrl(NetMusicInfo musicInfo) {
        String id = musicInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("sid", id);
        String playUrlBody = HttpRequest.get(SONG_URL_BI_API)
                .queryParams(params)
                .cookie(SdkCommon.BI_COOKIE)
                .executeAsStrIfSuccessful();
        if (playUrlBody == null || !playUrlBody.trim().startsWith("{")) return "";
        JSONObject urlJson = JSONObject.parseObject(playUrlBody);
        JSONObject data = urlJson.getJSONObject("data");
        JSONArray cdns = data == null ? null : data.getJSONArray("cdns");
        if (cdns != null) for (Object cdn : cdns) {
            if (cdn instanceof String && ((String) cdn).matches("https?://.+")) return (String) cdn;
        }
        return "";
    }
}
