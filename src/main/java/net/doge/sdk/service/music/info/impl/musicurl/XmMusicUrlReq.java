package net.doge.sdk.service.music.info.impl.musicurl;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;

import java.util.HashMap;
import java.util.Map;

public class XmMusicUrlReq {
    private static final class Holder {
        static final XmMusicUrlReq INSTANCE = new XmMusicUrlReq();
    }

    private XmMusicUrlReq() {
    }

    public static XmMusicUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲 URL 获取 API (喜马拉雅)
    private final String SONG_URL_XM_API = "https://www.ximalaya.com/revision/play/v1/audio";

    /**
     * 根据歌曲 id 获取歌曲地址
     */
    public String fetchMusicUrl(NetMusicInfo musicInfo) {
        String id = musicInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        params.put("ptype", 1);
        String playUrlBody = HttpRequest.get(SONG_URL_XM_API)
                .queryParams(params)
                .executeAsStrIfSuccessful();
        if (playUrlBody == null || !playUrlBody.trim().startsWith("{")) return "";
        JSONObject urlJson = JSONObject.parseObject(playUrlBody);
        JSONObject data = urlJson.getJSONObject("data");
        String url = data == null ? null : data.getString("src");
        return url == null ? "" : url;
    }
}
