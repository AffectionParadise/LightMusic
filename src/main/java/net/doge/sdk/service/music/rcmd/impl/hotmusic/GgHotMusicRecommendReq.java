package net.doge.sdk.service.music.rcmd.impl.hotmusic;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

public class GgHotMusicRecommendReq {
    private static final class Holder {
        static final GgHotMusicRecommendReq INSTANCE = new GgHotMusicRecommendReq();
    }

    private GgHotMusicRecommendReq() {
    }

    public static GgHotMusicRecommendReq getInstance() {
        return Holder.INSTANCE;
    }

    // 热歌 API (咕咕咕音乐)
    private final String HOT_MUSIC_GG_API = "http://www.gggmusic.com/%s-%s.htm";

    /**
     * 热门歌曲
     */
    public CommonResult<NetMusicInfo> getHotMusic(String tag, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.HOT_SONG.find(tag);

        String param = entry.value(TagModule.HOT_MUSIC_GG);
        if (StringUtil.notEmpty(param)) {
            String musicInfoBody = HttpRequest.get(String.format(HOT_MUSIC_GG_API, param, page))
                    .executeAsStr();
            Document doc = Jsoup.parse(musicInfoBody);
            Elements songs = doc.select(".media.thread.tap");
            Elements ap = doc.select("a.page-link");
            String ts = RegexUtil.getGroup1("(\\d+)", ap.isEmpty() ? "" : ap.get(ap.size() - 1).text());
            if (StringUtil.isEmpty(ts))
                ts = RegexUtil.getGroup1("(\\d+)", ap.isEmpty() ? "" : ap.get(ap.size() - 2).text());
            boolean hasTs = StringUtil.notEmpty(ts);
            if (hasTs) t = Integer.parseInt(ts) * limit;
            else t = songs.size();
            for (int i = hasTs ? 0 : (page - 1) * limit, len = hasTs ? songs.size() : Math.min(songs.size(), page * limit); i < len; i++) {
                Element song = songs.get(i);

                Elements a = song.select(".subject.break-all a");

                String songId = RegexUtil.getGroup1("thread-(.*?)\\.htm", a.attr("href"));
                String songName = a.text();

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.GG);
                musicInfo.setId(songId);
                musicInfo.setName(songName);

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }
}
