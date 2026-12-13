package net.doge.sdk.service.music.tag.impl.newsongtag;

import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;
import net.doge.util.core.text.RegexUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class FsNewSongTagReq {
    private static final class Holder {
        static final FsNewSongTagReq INSTANCE = new FsNewSongTagReq();
    }

    private FsNewSongTagReq() {
    }

    public static FsNewSongTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲标签 API (5sing)
    private final String SONG_TAG_API_FS = "http://5sing.kugou.com/yc/list";

    /**
     * 歌曲标签
     *
     * @return
     */
    public void initNewSongTag(TagTable.Builder entries) {
        String tagBody = HttpRequest.get(SONG_TAG_API_FS)
                .executeAsStr();
        Document doc = Jsoup.parse(tagBody);
        Elements dds = doc.select("dl.song_sort dd");
        // 语种
        Elements tags = dds.first().select("a");
        for (int i = 0, len = tags.size(); i < len; i++) {
            Element a = tags.get(i);

            String name = a.text();
            if ("全部".equals(name)) continue;
            String id = RegexUtil.getGroup1("&l=(.*)", a.attr("href"));

            entries.put(name, TagModule.RECOMMEND_NEW_SONG_FS, " " + id);
        }
        // 曲风
        tags = dds.last().select("a");
        for (int i = 0, len = tags.size(); i < len; i++) {
            Element a = tags.get(i);

            String name = a.text();
            if ("全部".equals(name)) continue;
            String id = RegexUtil.getGroup1("s=(.*?)&l=", a.attr("href"));

            entries.put(name, TagModule.RECOMMEND_NEW_SONG_FS, id + " ");
        }
    }
}
