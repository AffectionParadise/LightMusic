//package net.doge.sdk.service.music.info.impl.musicurl.track.qq;
//
//import com.alibaba.fastjson2.JSONObject;
//import net.doge.constant.core.media.AudioQuality;
//import net.doge.util.core.text.StringUtil;
//import net.doge.util.core.http.HttpRequest;
//import net.doge.util.core.http.constant.Header;
//import net.doge.util.core.json.JsonUtil;
//import net.doge.util.core.log.LogUtil;
//
//import java.util.HashMap;
//import java.util.Map;
//
//public class LiuyunidcTrackReq {
//    private static LiuyunidcTrackReq instance;
//
//    private LiuyunidcTrackReq() {
//        initMap();
//    }
//
//    public static LiuyunidcTrackReq getInstance() {
//        if (instance == null) instance = new LiuyunidcTrackReq();
//        return instance;
//    }
//
//    // 歌曲 URL 获取 API (QQ)
//    // 参考 https://github.com/CharlesPikachu/musicdl/blob/master/musicdl/modules/sources/qq.py
//    private final String SONG_URL_QQ_API = "http://api.liuyunidc.cn/baimusic/musicurl.php?source=tx&musicId=%s&quality=%s&card=BAI-153B4JE4I40HSG40H1FP";
//
//    private Map<String, String> qualityMap = new HashMap<>();
//
//    private void initMap() {
//        // 标准品质
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.STANDARD], "128k");
//        // HQ
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.HIGH], "320k");
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.SUPER], "320k");
//        // 无损
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.LOSSLESS], "flac");
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.HI_RES], "atmos");
//        // 至臻全景声
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.ATMOSPHERE], "atmos_plus");
//        // 至臻母带
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.MASTER], "master");
//    }
//
//    /**
//     * 获取 QQ 音乐歌曲链接
//     *
//     * @param mid     歌曲 mid
//     * @param quality 品质
//     * @return
//     */
//    public String getTrackUrl(String mid, String quality) {
//        try {
//            String songBody = HttpRequest.get(String.format(SONG_URL_QQ_API, mid, qualityMap.get(quality)))
//                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/148.0.0.0 Safari/537.36")
//                    .host("api.liuyunidc.cn")
//                    .header("accept", "*/*")
//                    .header("accept-encoding", "gzip, deflate")
//                    .header("accept-language", "zh-CN,zh;q=0.9,en-US;q=0.8,en;q=0.7")
//                    .referer("http://api.liuyunidc.cn/baimusic/")
//                    .executeAsStr();
//            JSONObject data = JSONObject.parseObject(songBody).getJSONObject("data");
//            if (JsonUtil.isEmpty(data)) return "";
//            String trackUrl = data.getString("music");
//            if (StringUtil.isEmpty(trackUrl)) return "";
//            return trackUrl;
//        } catch (Exception e) {
//            LogUtil.error(e);
//            return "";
//        }
//    }
//
//    public static void main(String[] args) {
//        LiuyunidcTrackReq trackReq = getInstance();
//        System.out.println(trackReq.getTrackUrl("001CnSwn2xF1ee", AudioQuality.KEYS[AudioQuality.STANDARD]));
//        System.out.println(trackReq.getTrackUrl("001CnSwn2xF1ee", AudioQuality.KEYS[AudioQuality.HIGH]));
//        System.out.println(trackReq.getTrackUrl("0039MnYb0qxYhV", AudioQuality.KEYS[AudioQuality.LOSSLESS]));
//    }
//}
