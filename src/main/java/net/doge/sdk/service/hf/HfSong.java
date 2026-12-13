package net.doge.sdk.service.hf;

import com.alibaba.fastjson2.JSONException;
import com.alibaba.fastjson2.JSONObject;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 只从歌曲播放器、歌手卡片和歌词区提取信息，忽略简介、下载提示和推荐内容。
public final class HfSong {
    private static final Pattern AUDIO = Pattern.compile("(?s)\\baudio\\s*:\\s*\\[\\s*(\\{[^{}]*})");
    public final String name;
    public final String artist;
    public final String artistId;
    public final String albumThumbUrl;
    public final String url;

    public HfSong(Document doc) {
        Element player = doc.selectFirst(".abc-splayer-player");
        JSONObject legacy = player == null ? legacyAudio(doc) : new JSONObject();
        Element author = doc.selectFirst(".m-3.text-center h5 a[href]");
        name = player == null ? legacy.getString("name") : player.attr("data-name");
        String credit = player == null ? legacy.getString("artist") : player.attr("data-artist");
        artist = StringUtil.isEmpty(credit) && author != null ? author.text() : credit;
        artistId = author != null && author.text().equals(artist)
                ? RegexUtil.getGroup1("user-(\\d+)\\.htm", author.attr("href")) : HfCatalog.singers(doc).get(artist);
        String cover = HfCatalog.cover(doc.selectFirst(".abc-splayer-player__cover-img"));
        albumThumbUrl = cover != null ? cover : TrackCover.embedded(legacy, HfPages.BASE);
        Element audio = doc.selectFirst(".abc-splayer-player audio[src], .abc-splayer-player audio source[src]");
        url = audio == null || audio.attr("src").trim().isEmpty() ? legacy.getString("url") : audio.absUrl("src");
    }

    // 旧论坛的播放器采用未加引号的字段名，不执行页面脚本。
    private static JSONObject legacyAudio(Document doc) {
        for (Element script : doc.select("script:not([src])")) {
            Matcher match = AUDIO.matcher(script.data());
            while (match.find()) {
                try {
                    return JSONObject.parseObject(match.group(1).replaceAll("([,{]\\s*)(\\w+)\\s*:", "$1\"$2\":"));
                } catch (JSONException ignored) {
                    // 非音频配置，继续检查其他播放器。
                }
            }
        }
        return new JSONObject();
    }

    // 页面歌词作为无时间轴或原平台歌词不可用时的后备，保留换行并解码 HTML 实体。
    public static String lyrics(Document doc) {
        Element body = doc.selectFirst(".abc-thread-content, .message[isfirst=1]");
        if (body == null) return "";
        Element title = body.selectFirst("h5:matchesOwn(^\\s*歌词\\s*$)");
        StringBuilder text = new StringBuilder();
        for (Element p = title == null ? body.selectFirst("p:not(.text-center)") : title.nextElementSibling();
             p != null && (p.is("p") || p.is("br")); p = p.nextElementSibling()) {
            String line = p.wholeText().trim();
            if (!line.isEmpty()) text.append(line).append('\n');
        }
        return text.toString().trim();
    }
}
