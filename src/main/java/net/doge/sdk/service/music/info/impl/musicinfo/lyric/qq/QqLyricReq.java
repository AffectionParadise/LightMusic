package net.doge.sdk.service.music.info.impl.musicinfo.lyric.qq;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.lyrics.LyricPattern;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.service.music.info.impl.musicinfo.lyric.qq.decoder.QrcDecoder;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.collection.ArrayUtil;
import net.doge.util.core.crypto.CryptoUtil;
import net.doge.util.core.text.HtmlUtil;
import net.doge.util.media.DurationUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.parser.Parser;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class QqLyricReq {
    private static final class Holder {
        static final QqLyricReq INSTANCE = new QqLyricReq();
    }

    private QqLyricReq() {
    }

    public static QqLyricReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌词 API (QQ)
    private final String LYRIC_QQ_API = "https://c.y.qq.com/qqmusic/fcgi-bin/lyric_download.fcg";
    private final String LYRIC_QQ_API_2 = "https://c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg";
//    private final String SEARCH_QRC_QQ_API = "https://c.y.qq.com/lyric/fcgi-bin/fcg_search_pc_lrc.fcg?SONGNAME=%s&SINGERNAME=%s&TYPE=2&RANGE_MIN=1&RANGE_MAX=20";

    public void fillLyric(NetMusicInfo musicInfo) {
        String mid = musicInfo.getId();
//        String name = musicInfo.getName();
//        String artist = musicInfo.getArtist();

//        String lyricBody = HttpRequest.get(String.format(LYRIC_QQ_API, id))
//                .referer("https://y.qq.com/portal/player.html")
//                .executeAsync()
//                .body();
//        JSONObject lyricJson = JSONObject.parseObject(lyricBody);
//        String lyric = lyricJson.getString("lyric");
//        String trans = lyricJson.getString("trans");
//        musicInfo.setLyric(StringUtil.removeHTMLLabel(CryptoUtil.base64Decode(lyric)));
//        musicInfo.setTrans(StringUtil.removeHTMLLabel(CryptoUtil.base64Decode(trans)));

//        // 搜索 qrc
//        String lyricSearchBody = HttpRequest.get(String.format(SEARCH_QRC_QQ_API, StringUtil.urlEncodeAll(name), StringUtil.urlEncodeAll(artist)))
//                .executeAsync()
//                .body();
//        Document doc = Jsoup.parse(lyricSearchBody);
//        Elements songInfos = doc.select("songinfo");
//        // 没有 qrc 用 lrc 代替
//        if (songInfos.isEmpty()) {
//            String lyricBody = HttpRequest.get(String.format(LYRIC_QQ_API, id))
//                    .referer("https://y.qq.com/portal/player.html")
//                    .executeAsync()
//                    .body();
//            JSONObject lyricJson = JSONObject.parseObject(lyricBody);
//            String lyric = lyricJson.getString("lyric");
//            String trans = lyricJson.getString("trans");
//            musicInfo.setLyric(StringUtil.removeHTMLLabel(CryptoUtil.base64Decode(lyric)));
//            musicInfo.setTrans(StringUtil.removeHTMLLabel(CryptoUtil.base64Decode(trans)));
//            return;
//        }
        //        Element songInfo = songInfos.get(0);
//        String songId = songInfo.attr("id");
//        String lyricBody = HttpRequest.post(SdkCommon.QQ_MAIN_API)
//                .body(String.format("{\"comm\":{\"ct\":\"19\",\"cv\":\"1859\",\"uin\":\"0\"},\"req\":{\"method\":\"GetPlayLyricInfo\"," +
//                        "\"module\":\"music.musichallSong.PlayLyricInfo\",\"param\":{\"format\":\"json\",\"crypt\":1,\"ct\":19," +
//                        "\"cv\":1873,\"interval\":0,\"lrc_t\":0,\"qrc\":1,\"qrc_t\":0,\"roma\":1,\"roma_t\":0,\"songID\":%s," +
//                        "\"trans\":1,\"trans_t\":0,\"type\":-1}}}", songId))
//                .referer("https://y.qq.com")
//                .executeAsync()
//                .body();
//        JSONObject data = JSONObject.parseObject(lyricBody).getJSONObject("req").getJSONObject("data");
//        String qrcStr = QrcParser.getInstance().parse(data.getString("lyric"));

        // 先根据 mid 获取 id
        String musicInfoBody = HttpRequest.post(SdkCommon.MAIN_QQ_API)
                .jsonBody(String.format("{\"songinfo\":{\"method\":\"get_song_detail_yqq\",\"module\":\"music.pf_song_detail_svr\",\"param\":{\"song_mid\":\"%s\"}}}", mid))
                .executeAsStr();
        JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
        String id = musicInfoJson.getJSONObject("songinfo").getJSONObject("data").getJSONObject("track_info").getString("id");
        // 获取歌词
        Map<String, Object> params = new HashMap<>();
        params.put("version", 15);
        params.put("miniversion", 82);
        params.put("lrctype", 4);
        params.put("musicid", id);
        String lyricBody = HttpRequest.get(LYRIC_QQ_API)
                .queryParams(params)
                .executeAsStr();
        lyricBody = lyricBody.replaceAll("<!--|-->", "");
        // 此处用 XMLParser 解析，否则 CDATA 无法获取！
        Document doc = Jsoup.parse(lyricBody, Parser.xmlParser());
        String lyricHex = doc.select("content").text();
        // 翻译是明文不需要解密
        String transText = doc.select("contentts").text();
        String romaHex = doc.select("contentroma").text();
        QrcDecoder qrcDecoder = QrcDecoder.getInstance();
        String qrcXml = qrcDecoder.decode(lyricHex);
        // 没有 qrc (lyric 密文存在但无法解密出明文) 用 lrc 代替
        if (StringUtil.isEmpty(qrcXml) && StringUtil.notEmpty(lyricHex)) {
            Map<String, Object> lyric2Params = new HashMap<>();
            lyric2Params.put("songmid", mid);
            lyric2Params.put("g_tk", 5381);
            lyric2Params.put("loginUin", 0);
            lyric2Params.put("hostUin", 0);
            lyric2Params.put("format", "json");
            lyric2Params.put("inCharset", "utf8");
            lyric2Params.put("outCharset", "utf-8¬ice=0");
            lyric2Params.put("platform", "yqq");
            lyric2Params.put("needNewCode", 0);
            lyricBody = HttpRequest.get(LYRIC_QQ_API_2)
                    .queryParams(lyric2Params)
                    .referer("https://y.qq.com/portal/player.html")
                    .executeAsStr();
            JSONObject lyricJson = JSONObject.parseObject(lyricBody);
            String lyric = lyricJson.getString("lyric");
            String trans = lyricJson.getString("trans");
            musicInfo.setLyric(HtmlUtil.strip(CryptoUtil.base64DecodeStr(lyric)));
            musicInfo.setTrans(HtmlUtil.strip(CryptoUtil.base64DecodeStr(trans)));
            musicInfo.setRoma("");
        }
        // qrc
        else {
            String lyric = parseQrcXml(qrcXml);
            musicInfo.setLyric(lyric);
            // 翻译
            musicInfo.setTrans(transText);
            // 罗马音
            if (StringUtil.notEmpty(romaHex)) {
                String romaXml = qrcDecoder.decode(romaHex);
                String roma = parseQrcXml(romaXml);
                musicInfo.setRoma(roma);
            }
        }
    }

    // 从 qrc 的 xml 格式中解析歌词
    private String parseQrcXml(String xmlStr) {
        // 用 Jsoup 有时解析错误，使用正则匹配取代
        String lyric = RegexUtil.getGroup1("LyricContent=\"(.*)\"", xmlStr);
//        Document doc = Jsoup.parse(xmlStr);
//        String lyric = doc.select("Lyric_1").attr("LyricContent");
        String[] lsp = lyric.split("\\R");
        StringBuilder sb = new StringBuilder();
        for (String l : lsp) {
            if (RegexUtil.contains("\\[\\d+,\\d+\\]", l)) {
                // 行起始时间
                String lineStartStr = RegexUtil.getGroup1("\\[(\\d+),\\d+\\]", l);
                int lineStart = Integer.parseInt(lineStartStr);
                String lyricTime = DurationUtil.formatToLyricTime((double) lineStart / 1000);
                sb.append(lyricTime);

                List<String> wordStartList = RegexUtil.findAllGroup1("\\((\\d+),\\d+\\)", l);
                List<String> wordDurationList = RegexUtil.findAllGroup1("\\(\\d+,(\\d+)\\)", l);
                // qrc 逐字时间轴在后
                String[] sp = ArrayUtil.removeLastEmpty(l.replaceFirst("\\[\\d+,\\d+\\]", "").split("\\(\\d+,\\d+\\)", -1));
                for (int i = 0, s = wordStartList.size(); i < s; i++) {
                    String wordStart = wordStartList.get(i);
                    int wsi = Integer.parseInt(wordStart);
                    sb.append(String.format(LyricPattern.PAIR_FMT, wsi - lineStart, wordDurationList.get(i)));
                    sb.append(sp[i]);
                }
            } else sb.append(l);
            sb.append("\n");
        }
        return sb.toString();
    }
}
