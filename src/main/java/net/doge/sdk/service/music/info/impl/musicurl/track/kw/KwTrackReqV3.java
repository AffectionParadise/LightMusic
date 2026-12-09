package net.doge.sdk.service.music.info.impl.musicurl.track.kw;

import com.alibaba.fastjson2.JSONObject;
import net.doge.constant.core.media.AudioQuality;
import net.doge.util.core.http.HttpRequest;
import net.doge.util.core.json.JsonUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KwTrackReqV3 {
    private static KwTrackReqV3 instance;

    private KwTrackReqV3() {
        initMap();
        initBlacklist();
    }

    public static KwTrackReqV3 getInstance() {
        if (instance == null) instance = new KwTrackReqV3();
        return instance;
    }

    // 歌曲 URL 获取 API (酷我)
    // kwplayer_ar_6.0.0.9_B_jiakong_vh.apk
    // kwplayer_ar_6.4.1.1_B_jiakong_vh.apk
    private final String SONG_URL_KW_API = "https://mobi.kuwo.cn/mobi.s";

    private final Map<String, String> brMap = new HashMap<>();
    // url 黑名单，为排除某些试听音频
    private final List<String> subStrBlacklist = new ArrayList<>();

    private void initMap() {
        brMap.put(AudioQuality.KEYS[AudioQuality.STANDARD], "128kmp3");
        brMap.put(AudioQuality.KEYS[AudioQuality.HIGH], "320kmp3");
        brMap.put(AudioQuality.KEYS[AudioQuality.LOSSLESS], "2000kflac");
        // 返回的是加密音频
        brMap.put(AudioQuality.KEYS[AudioQuality.HI_RES], "4000kflac");
    }

    private void initBlacklist() {
        subStrBlacklist.add("/n2/73/84/3759149332.mp3");
    }

    /**
     * 获取酷我音乐歌曲链接
     *
     * @param mid     歌曲 id
     * @param quality 品质(128k 320k flac)
     * @return
     */
    public String getTrackUrl(String mid, String quality) {
        Map<String, Object> params = new HashMap<>();
        params.put("f", "web");
        params.put("source", "kwplayer_ar_5.0.0.0_B_jiakong_vh.apk");
        params.put("type", "convert_url_with_sign");
        params.put("rid", mid);
        params.put("br", brMap.get(quality));
        params.put("user", 0);
        String urlBody = HttpRequest.get(SONG_URL_KW_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject urlJson = JSONObject.parseObject(urlBody).getJSONObject("data");
        if (JsonUtil.isEmpty(urlJson)) return "";
        String trackUrl = urlJson.getString("url");
        // 排除黑名单音频 url
        for (String subStr : subStrBlacklist)
            if (trackUrl.contains(subStr)) return "";
        return trackUrl;
    }

//    public static void main(String[] args) {
//        System.out.println(getInstance().getTrackUrl("228908", AudioQuality.KEYS[AudioQuality.STANDARD]));
//        System.out.println(getInstance().getTrackUrl("228908", AudioQuality.KEYS[AudioQuality.HIGH]));
//        System.out.println(getInstance().getTrackUrl("228908", AudioQuality.KEYS[AudioQuality.LOSSLESS]));
//    }
}
