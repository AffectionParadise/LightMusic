package net.doge.sdk.service.music.info.impl.musicurl;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.infra.http.HttpUtil;
import net.doge.playback.AudioQuality;
import net.doge.util.core.crypto.CryptoUtil;
import net.doge.util.core.net.UrlUtil;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

public class GgMusicUrlReq {
    private static final class Holder {
        static final GgMusicUrlReq INSTANCE = new GgMusicUrlReq();
    }

    private GgMusicUrlReq() {
    }

    public static GgMusicUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲信息 API (咕咕咕音乐)
    private final String SONG_DETAIL_GG_API = "http://www.gggmusic.com/thread-%s.htm";

    /**
     * 根据歌曲 id 获取歌曲地址
     */
    public String fetchMusicUrl(NetMusicInfo musicInfo) {
        return fetchMusicUrl(musicInfo, AudioQuality.preferredPlaybackQuality());
    }

    // 保留旧页面直链，兼容站点改版后的嵌入播放器。
    public String fetchMusicUrl(NetMusicInfo musicInfo, int quality) {
        String id = musicInfo.getId();
        String songBody = HttpRequest.get(String.format(SONG_DETAIL_GG_API, id))
                .executeAsStr();
        Document doc = Jsoup.parse(songBody);
        String dataStr = RegexUtil.getGroup1("(?:audio|music): \\[.*?(\\{.*?\\}).*?\\]", doc.html());
        if (StringUtil.notEmpty(dataStr)) {
            String base64Pattern = "base64_decode\\(\"(.*?)\"\\)";
            String base64Str = RegexUtil.getGroup1(base64Pattern, dataStr);
            if (StringUtil.notEmpty(base64Str))
                dataStr = dataStr.replaceFirst(base64Pattern, String.format("\"%s\"", CryptoUtil.base64DecodeStr(base64Str)));

            // json 字段带引号
            JSONObject data = JSONObject.parseObject(dataStr.replaceAll(" (\\w+):", "'$1':"));
            String url = UrlUtil.encodeBlank(data.getString("url"));
            if (url.startsWith("http")) return url;
            else {
                // 获取重定向之后的 url
                String startUrl = "http://www.gggmusic.com" + url;
                String newUrl = HttpUtil.getRedirectUrl(startUrl);
                return StringUtil.isEmpty(newUrl) ? startUrl : newUrl;
            }
        }
        return EmbeddedTrack.url(doc, quality);
    }
}
