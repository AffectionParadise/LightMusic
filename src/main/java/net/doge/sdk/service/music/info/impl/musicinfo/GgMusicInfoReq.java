package net.doge.sdk.service.music.info.impl.musicinfo;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;


public class GgMusicInfoReq {
    private static final class Holder {
        static final GgMusicInfoReq INSTANCE = new GgMusicInfoReq();
    }

    private GgMusicInfoReq() {
    }

    public static GgMusicInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲信息 API (咕咕咕音乐)
    private final String SONG_DETAIL_GG_API = "http://www.gggmusic.com/thread-%s.htm";

    /**
     * 补充 NetMusicInfo 歌曲信息(包括 时长、专辑名称、封面图片、歌词)
     */
    public void fillMusicInfo(NetMusicInfo musicInfo) {
        String id = musicInfo.getId();
        String songBody = HttpRequest.get(String.format(SONG_DETAIL_GG_API, id))
                .executeAsStr();
        Document doc = Jsoup.parse(songBody);
        String dataStr = RegexUtil.getGroup1("(?:audio|music): \\[.*?(\\{.*?\\}).*?\\]", doc.html());
        if (StringUtil.notEmpty(dataStr)) {
            dataStr = dataStr.replaceFirst("base64_decode\\(\"(.*?)\"\\)", "\"\"");
            // json 字段带引号
            dataStr = dataStr.replaceAll(" (\\w+):", "'$1':");
        }
        JSONObject data = StringUtil.notEmpty(dataStr) ? JSONObject.parseObject(dataStr) : new JSONObject();

        Elements a = doc.select(".m-3.text-center h5 a");

        if (!musicInfo.hasArtist()) {
            String artist = a.text();
            musicInfo.setArtist(artist);
        }
        if (!musicInfo.hasArtistId()) {
            String artistId = RegexUtil.getGroup1("user-(\\d+)\\.htm", a.attr("href"));
            musicInfo.setArtistId(artistId);
        }
        String albumThumbUrl = TrackCover.embedded(data, "http://www.gggmusic.com/");
        TrackCover.load(musicInfo, albumThumbUrl, TrackCover.original(albumThumbUrl));
    }

    /**
     * 为 NetMusicInfo 填充歌词字符串（包括原文、翻译、罗马音），没有的部分填充 ""
     */
    public void fillLyric(NetMusicInfo musicInfo) {
        if (musicInfo.isLyricIntegrated()) return;
        String id = musicInfo.getId();
        String songBody = HttpRequest.get(String.format(SONG_DETAIL_GG_API, id))
                .executeAsStr();
        Document doc = Jsoup.parse(songBody);
        Elements ps = doc.select(".message.break-all p");
        StringBuilder sb = new StringBuilder();
        for (Element p : ps) {
            String lyric = p.text().trim();
            if (StringUtil.isEmpty(lyric)) continue;
            sb.append(lyric);
            sb.append('\n');
        }
        String lyrics = sb.toString();
        musicInfo.setLyric(lyrics);
        musicInfo.setTrans("");
        musicInfo.setRoma("");
    }
}
