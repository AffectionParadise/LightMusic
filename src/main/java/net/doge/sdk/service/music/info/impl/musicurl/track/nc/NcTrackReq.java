package net.doge.sdk.service.music.info.impl.musicurl.track.nc;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.constant.core.media.AudioQuality;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.opt.nc.NcReqOptEnum;
import net.doge.sdk.common.opt.nc.NcReqOptsBuilder;
import net.doge.util.core.StringUtil;
import net.doge.util.core.http.constant.Method;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.core.log.LogUtil;

import java.util.HashMap;
import java.util.Map;

public class NcTrackReq {
    private static NcTrackReq instance;

    private NcTrackReq() {
        initMap();
    }

    public static NcTrackReq getInstance() {
        if (instance == null) instance = new NcTrackReq();
        return instance;
    }

    // 歌曲 URL 获取 API (网易云)
    // https://github.com/CharlesPikachu/musicdl/blob/master/musicdl/modules/sources/netease.py
    private final String SONG_URL_NC_API = "https://interface.music.163.com/eapi/song/enhance/player/url/v1";

    private final Map<String, String> qualityMap = new HashMap<>();

    private void initMap() {
        // standard => 标准, exhigh => 极高, lossless => 无损, hires => Hi-Res, jyeffect => 高清环绕声, sky => 沉浸环绕声, jymaster => 超清母带
        qualityMap.put(AudioQuality.KEYS[AudioQuality.STANDARD], "standard");
        qualityMap.put(AudioQuality.KEYS[AudioQuality.HIGH], "exhigh");
        qualityMap.put(AudioQuality.KEYS[AudioQuality.LOSSLESS], "lossless");
        qualityMap.put(AudioQuality.KEYS[AudioQuality.HI_RES], "hires");
        qualityMap.put("jyeffect", "jyeffect");
        qualityMap.put(AudioQuality.KEYS[AudioQuality.ATMOSPHERE], "sky");
        qualityMap.put(AudioQuality.KEYS[AudioQuality.MASTER], "jymaster");
    }

    /**
     * 获取网易云音乐歌曲链接
     *
     * @param id      歌曲 id
     * @param quality 品质
     * @return
     */
    public String getTrackUrl(String id, String quality) {
        try {
            Map<NcReqOptEnum, String> options = NcReqOptsBuilder.eapi("/api/song/enhance/player/url/v1");
            String songBody = SdkCommon.ncRequest(Method.POST, SONG_URL_NC_API,
                            String.format("{\"ids\":\"['%s']\",\"level\":\"%s\",\"encodeType\":\"flac\",\"immerseType\":\"c51\"}", id, qualityMap.get(quality)), options)
                    .executeAsStr();
            JSONArray data = JSONObject.parseObject(songBody).getJSONArray("data");
            if (JsonUtil.isEmpty(data)) return "";
            JSONObject urlJson = data.getJSONObject(0);
            // 排除试听部分，直接换源
            if (JsonUtil.isEmpty(urlJson.getJSONObject("freeTrialInfo"))) {
                String url = urlJson.getString("url");
                if (StringUtil.notEmpty(url)) return url;
            }
            return "";
        } catch (Exception e) {
            LogUtil.error(e);
            return "";
        }
    }

//    public static void main(String[] args) {
//        NcTrackReq trackReq = getInstance();
//        System.out.println(trackReq.getTrackUrl("2600493765", AudioQuality.KEYS[AudioQuality.STANDARD]));
//        System.out.println(trackReq.getTrackUrl("2600493765", AudioQuality.KEYS[AudioQuality.HIGH]));
//        System.out.println(trackReq.getTrackUrl("2600493765", AudioQuality.KEYS[AudioQuality.LOSSLESS]));
//    }
}
