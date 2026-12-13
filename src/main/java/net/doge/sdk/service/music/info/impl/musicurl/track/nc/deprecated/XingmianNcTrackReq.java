//package net.doge.sdk.service.music.info.impl.musicurl.track.nc;
//
//import com.alibaba.fastjson2.JSONObject;
//import net.doge.constant.core.media.AudioQuality;
//import net.doge.util.core.text.StringUtil;
//import net.doge.util.core.collection.ArrayUtil;
//import net.doge.util.core.crypto.CryptoUtil;
//import net.doge.util.core.http.HttpRequest;
//import net.doge.util.core.log.LogUtil;
//
//import java.util.HashMap;
//import java.util.Map;
//
//public class XingmianNcTrackReq {
//    private static XingmianNcTrackReq instance;
//
//    private XingmianNcTrackReq() {
//        initMap();
//    }
//
//    public static XingmianNcTrackReq getInstance() {
//        if (instance == null) instance = new XingmianNcTrackReq();
//        return instance;
//    }
//
//    // 歌曲 URL 获取 API (网易云)
//    private final String SONG_URL_NC_API = "https://1.xingmianapi1.ccwu.cc/API/netease.php?id=%s&quality=%s&apikey=%s";
//
//    private final String[] REQUEST_KEYS = {
//            "NjFkMzcyNDVlNTIwYmE1NzE1MmQxNzEyMTg5YmNjYWUyNTUwNjhiMzkxZDk3NDFkYTI3N2ExOGM3ZWQ2OTQyYQ==",
//            "ZjkwNjkzYjM2ODFjY2EwMDA4YjNmOTAxNTVjNWY4MDU3ZmM0YTQ4Zjk2MzgxNmFiNTMzZGQxNzViYzhiOTAxZQ=="
//    };
//
//    private Map<String, String> qualityMap = new HashMap<>();
//
//    private void initMap() {
//        // standard => 标准, exhigh => 极高, lossless => 无损, hires => Hi-Res, jyeffect => 高清环绕声, sky => 沉浸环绕声, jymaster => 超清母带
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.STANDARD], "低音质");
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.HIGH], "高音质");
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.LOSSLESS], "无损");
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.HI_RES], "Hi-Res");
//        qualityMap.put("jyeffect", "高清环绕声");
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.ATMOSPHERE], "沉浸环绕声");
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.MASTER], "超清母带");
//        qualityMap.put("dolby", "杜比全景声");
//    }
//
//    private String decodeRequestKey(String requestKey) {
//        return CryptoUtil.base64Decode(requestKey);
//    }
//
//    /**
//     * 获取网易云音乐歌曲链接
//     *
//     * @param id      歌曲 id
//     * @param quality 品质
//     * @return
//     */
//    public String getTrackUrl(String id, String quality) {
//        try {
//            String songBody = HttpRequest.get(String.format(SONG_URL_NC_API, id, qualityMap.get(quality), decodeRequestKey(ArrayUtil.randomChoose(REQUEST_KEYS))))
//                    .executeAsStr();
//            JSONObject data = JSONObject.parseObject(songBody);
//            String trackUrl = data.getString("song_file_url");
//            if (StringUtil.isEmpty(trackUrl)) return "";
//            return trackUrl;
//        } catch (Exception e) {
//            LogUtil.error(e);
//            return "";
//        }
//    }
//
//    public static void main(String[] args) {
//        XingmianNcTrackReq trackReq = getInstance();
//        System.out.println(trackReq.getTrackUrl("2600493765", AudioQuality.KEYS[AudioQuality.STANDARD]));
//        System.out.println(trackReq.getTrackUrl("2600493765", AudioQuality.KEYS[AudioQuality.HIGH]));
//        System.out.println(trackReq.getTrackUrl("2600493765", AudioQuality.KEYS[AudioQuality.LOSSLESS]));
//    }
//}
