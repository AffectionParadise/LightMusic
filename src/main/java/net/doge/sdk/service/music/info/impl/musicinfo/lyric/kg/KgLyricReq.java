package net.doge.sdk.service.music.info.impl.musicinfo.lyric.kg;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.lyrics.LyricPattern;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.crypto.CryptoUtil;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.media.DurationUtil;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class KgLyricReq {
    private static final class Holder {
        static final KgLyricReq INSTANCE = new KgLyricReq();
    }

    private KgLyricReq() {
    }

    public static KgLyricReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌词 API (酷狗)
    private final String SEARCH_LYRIC_KG_API = "http://lyrics.kugou.com/search";
    private final String LYRIC_KG_API = "http://lyrics.kugou.com/download";

    public void fillLyric(NetMusicInfo musicInfo) {
        String hash = musicInfo.getHash();
        String name = musicInfo.getName();
        double duration = musicInfo.getDuration();

        String lyricId, accessKey;

        // 搜索歌词
        Map<String, Object> params = new HashMap<>();
        params.put("ver", 1);
        params.put("man", "yes");
        params.put("client", "pc");
        params.put("keyword", name);
        params.put("hash", hash);
        params.put("timelength", duration);
        String lBody = HttpRequest.get(SEARCH_LYRIC_KG_API)
                .queryParams(params)
                .userAgent("KuGou2012-9020-ExpandSearchManager")
                .header("KG-RC", "1")
                .header("KG-THash", "expand_search_manager.cpp:852736169:451")
                .executeAsStr();
        // 部分响应体 json 格式有误，直接用正则表达式提取
        if (JsonUtil.isValidObject(lBody)) {
            JSONObject data = JSONObject.parseObject(lBody);
            JSONArray candidates = data.getJSONArray("candidates");
            if (JsonUtil.isEmpty(candidates)) return;
            JSONObject info = candidates.getJSONObject(0);
            lyricId = info.getString("id");
            accessKey = info.getString("accesskey");
        } else {
            lyricId = RegexUtil.getGroup1("\"id\":\"(\\d+)\"", lBody);
            accessKey = RegexUtil.getGroup1("\"accesskey\":\"([0-9A-Z]+)\"", lBody);
        }
        if (StringUtil.isEmpty(lyricId) || StringUtil.isEmpty(accessKey)) return;

        // 获取歌词
        Map<String, Object> lyricParams = new HashMap<>();
        lyricParams.put("ver", 1);
        lyricParams.put("client", "pc");
        lyricParams.put("id", lyricId);
        lyricParams.put("accesskey", accessKey);
        lyricParams.put("fmt", "krc");
        lyricParams.put("charset", "utf8");
        String lyricBody = HttpRequest.get(LYRIC_KG_API)
                .queryParams(lyricParams)
                .userAgent("KuGou2012-9020-ExpandSearchManager")
                .header("KG-RC", "1")
                .header("KG-THash", "expand_search_manager.cpp:852736169:451")
                .executeAsStr();
        JSONObject lyricData = JSONObject.parseObject(lyricBody);
        String content = lyricData.getString("content");
        if (StringUtil.isEmpty(content)) return;

        // 解密
        byte[] encKey = new byte[]{0x40, 0x47, 0x61, 0x77, 0x5e, 0x32, 0x74, 0x47, 0x51, 0x36, 0x31, 0x2d, (byte) 0xce, (byte) 0xd2, 0x6e, 0x69};
        byte[] contentBytes = CryptoUtil.base64Decode(content);
        contentBytes = Arrays.copyOfRange(contentBytes, 4, contentBytes.length);
        CryptoUtil.xorCipher(contentBytes, encKey);
        byte[] contentData = CryptoUtil.decompress(contentBytes);
        String result = new String(contentData, StandardCharsets.UTF_8);

        // 提取酷狗歌词
        String headExp = "^.*\\[id:\\$\\w+\\]\\n";
        result = result.replace("\r", "");
        if (RegexUtil.contains(headExp, result)) result = result.replaceFirst(headExp, "");
        String trans = RegexUtil.getGroup1("\\[language:([\\w=\\\\/+]+)\\]", result);

        // 处理翻译和罗马音
        if (StringUtil.notEmpty(trans)) {
            result = result.replaceFirst("\\[language:[\\w=\\\\/+]+\\]\\n", "");
            String transBody = CryptoUtil.base64DecodeStr(trans);
            JSONObject transJson = JSONObject.parseObject(transBody);
            JSONArray contentArray = transJson.getJSONArray("content");
            JSONArray transArray = null, romaArray = null;
            for (int i = 0, s = contentArray.size(); i < s; i++) {
                JSONObject json = contentArray.getJSONObject(i);
                JSONArray lyricContent = json.getJSONArray("lyricContent");
                if (json.getIntValue("type") == 1) transArray = lyricContent;
                else romaArray = lyricContent;
            }
            // 翻译
            if (JsonUtil.notEmpty(transArray)) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0, s = transArray.size(); i < s; i++) {
                    JSONArray array = transArray.getJSONArray(i);
                    sb.append(JsonUtil.joinString(array, ""));
                    sb.append("\n");
                }
                musicInfo.setTrans(sb.toString());
            }
            // 罗马音
            if (JsonUtil.notEmpty(romaArray)) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0, s = romaArray.size(); i < s; i++) {
                    JSONArray array = romaArray.getJSONArray(i);
                    sb.append(JsonUtil.joinString(array, "").trim());
                    sb.append("\n");
                }
                musicInfo.setRoma(StringUtil.shortenBlank(sb.toString()));
            }
        }

        // 处理逐字歌词
        String[] lsp = result.split("\\R");
        String lineTimeExp = "\\[(\\d+),\\d+\\]";
        StringBuilder sb = new StringBuilder();
        for (String l : lsp) {
            if (RegexUtil.contains(lineTimeExp, l)) {
                // 行起始时间
                String lineStartStr = RegexUtil.getGroup1(lineTimeExp, l);
                int lineStart = Integer.parseInt(lineStartStr);
                String lyricTime = DurationUtil.formatToLyricTime((double) lineStart / 1000);
                sb.append(lyricTime);
                sb.append(l.replaceFirst(lineTimeExp, "").replaceAll("<-?(\\d+),(\\d+),\\d+>", LyricPattern.PAIR_REP));
            } else sb.append(l);
            sb.append("\n");
        }
        musicInfo.setLyric(sb.toString());
    }
}
