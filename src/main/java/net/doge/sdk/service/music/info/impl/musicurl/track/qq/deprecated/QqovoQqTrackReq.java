//package net.doge.sdk.service.music.info.impl.musicurl.track.qq;
//
//import com.alibaba.fastjson2.JSONObject;
//import net.doge.constant.core.media.AudioQuality;
//import net.doge.util.core.RandomUtil;
//import net.doge.util.core.text.StringUtil;
//import net.doge.util.core.crypto.CryptoUtil;
//import net.doge.util.core.http.HttpRequest;
//import net.doge.util.core.http.constant.Header;
//import net.doge.util.core.http.constant.Method;
//import net.doge.util.core.log.LogUtil;
//import net.doge.util.core.net.UrlUtil;
//
//import java.net.URI;
//import java.net.URISyntaxException;
//import java.util.HashMap;
//import java.util.Map;
//
//public class QqovoQqTrackReq {
//    private static QqovoQqTrackReq instance;
//
//    private QqovoQqTrackReq() {
//        initMap();
//    }
//
//    public static QqovoQqTrackReq getInstance() {
//        if (instance == null) instance = new QqovoQqTrackReq();
//        return instance;
//    }
//
//    // 歌曲 URL 获取 API (QQ)
//    // https://github.com/CharlesPikachu/musicdl/blob/master/musicdl/modules/sources/qq.py
//    private final String AUTH_API = "https://qqovo.top/api/session/bootstrap";
//    private final String SONG_URL_QQ_API = "https://qqovo.top/api/meting?server=tencent&type=url&id=%s&quality=%s";
//
//    private Map<String, String> qualityMap = new HashMap<>();
//
//    private void initMap() {
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.STANDARD], "standard");
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.HIGH], "exhigh");
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.SUPER], "exhigh");
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.LOSSLESS], "lossless");
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.HI_RES], "hires");
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.ATMOSPHERE], "master");
//        qualityMap.put(AudioQuality.KEYS[AudioQuality.MASTER], "master");
//    }
//
//    // 构造 Header
//    private Map<String, String> buildHeaders(String url, String apiSignKey, Map<String, String> baseHeaders) {
//        try {
//            URI uri = new URI(url);
//            String path = uri.getPath();
//            String query = uri.getQuery();
//
//            String sortedQuery = UrlUtil.sortQuery(query);
//            String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
//            String nonce = RandomUtil.randomUuid();
//
//            String payload = String.join("\n", Method.GET.toString(), path, sortedQuery, "", timestamp, nonce);
//            String signature = CryptoUtil.hmacSha256Base64Url(payload, apiSignKey);
//
//            Map<String, String> headers = new HashMap<>(baseHeaders);
//            headers.put("X-OM-Ts", timestamp);
//            headers.put("X-OM-Nonce", nonce);
//            headers.put("X-OM-Sign", signature);
//
//            return headers;
//        } catch (URISyntaxException e) {
//            LogUtil.error(e);
//            return null;
//        }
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
//            // 获取 apikey
//            Map<String, String> baseHeaders = new HashMap<>();
//            baseHeaders.put(Header.REFERER, "https://qqovo.top/room/4SVWQK");
//            String deviceId = RandomUtil.randomUuid();
//            HttpRequest authRequest = HttpRequest.post(AUTH_API)
//                    .headers(baseHeaders)
//                    .jsonBody(String.format("{\"deviceId\":\"%s\"}", deviceId))
//                    .session();
//            String authBody = authRequest.executeAsStr();
//            JSONObject authJson = JSONObject.parseObject(authBody);
//            String apiSignKey = authJson.getString("apiSignKey");
//            // 获取 url
//            String url = String.format(SONG_URL_QQ_API, mid, qualityMap.get(quality));
//            String songBody = HttpRequest.get(url)
//                    .client(authRequest.client())
//                    .headers(buildHeaders(url, apiSignKey, baseHeaders))
//                    .executeAsStr();
//            JSONObject urlJson = JSONObject.parseObject(songBody);
//            String trackUrl = urlJson.getString("url");
//            // 此 url 未知原因无法播放
//            if (StringUtil.isEmpty(trackUrl)) return "";
//            return trackUrl;
//        } catch (Exception e) {
//            LogUtil.error(e);
//            return "";
//        }
//    }
//
//    public static void main(String[] args) {
//        QqovoQqTrackReq trackReq = getInstance();
//        System.out.println(trackReq.getTrackUrl("001CnSwn2xF1ee", AudioQuality.KEYS[AudioQuality.STANDARD]));
//        System.out.println(trackReq.getTrackUrl("001CnSwn2xF1ee", AudioQuality.KEYS[AudioQuality.HIGH]));
//        System.out.println(trackReq.getTrackUrl("001CnSwn2xF1ee", AudioQuality.KEYS[AudioQuality.SUPER]));
//        System.out.println(trackReq.getTrackUrl("0039MnYb0qxYhV", AudioQuality.KEYS[AudioQuality.LOSSLESS]));
//        System.out.println(trackReq.getTrackUrl("0039MnYb0qxYhV", AudioQuality.KEYS[AudioQuality.HI_RES]));
//    }
//}
