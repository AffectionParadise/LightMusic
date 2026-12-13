package net.doge.sdk.service.music.info.impl.musicurl;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.infra.http.HttpUtil;
import net.doge.sdk.common.SdkCommon;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.net.UrlUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

public class HfMusicUrlReq {
    private static final class Holder {
        static final HfMusicUrlReq INSTANCE = new HfMusicUrlReq();
    }

    private HfMusicUrlReq() {
    }

    public static HfMusicUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲信息 API (音乐磁场)
    private final String SONG_DETAIL_HF_API = "https://www.hifiti.net/thread-%s.htm";

    /**
     * 根据歌曲 id 获取歌曲地址
     */
    public String fetchMusicUrl(NetMusicInfo musicInfo) {
        String id = musicInfo.getId();
        String songBody = HttpRequest.get(String.format(SONG_DETAIL_HF_API, id))
                .cookie(SdkCommon.HF_COOKIE)
                .executeAsStr();
        Document doc = Jsoup.parse(songBody);
        String dataStr = RegexUtil.getGroup1("audio:\\[.*?(\\{.*?\\}).*?\\]", doc.html());
        if (StringUtil.notEmpty(dataStr)) {
            // json 字段带引号
            JSONObject data = JSONObject.parseObject(dataStr.replaceAll("(\\w+):'(.*?)'", "'$1':'$2'"));
            String url = UrlUtil.encodeBlank(data.getString("url"));
            if (url.startsWith("http")) return url;
            return HttpUtil.getRedirectUrl("https://www.hifiti.net/" + url);
        }
        return "";
    }
}
