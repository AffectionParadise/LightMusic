package net.doge.sdk.service.playlist.tag.impl.hotplaylisttag;

import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class FsHotPlaylistTagReq {
    private static final class Holder {
        static final FsHotPlaylistTagReq INSTANCE = new FsHotPlaylistTagReq();
    }

    private FsHotPlaylistTagReq() {
    }

    public static FsHotPlaylistTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌单标签 API (5sing)
    private final String PLAYLIST_TAG_FS_API = "http://5sing.kugou.com/gd/gdList";

    /**
     * 歌单标签
     *
     * @return
     */
    public void initHotPlaylistTag(TagTable.Builder entries) {
        String playlistTagBody = HttpRequest.get(PLAYLIST_TAG_FS_API)
                .executeAsStr();
        Document doc = Jsoup.parse(playlistTagBody);
        Elements tags = doc.select("ul.flx li a");
        for (int i = 0, len = tags.size(); i < len; i++) {
            Element tag = tags.get(i);

            String name = tag.text();
            String id = tag.text();

            entries.put(name, TagModule.HOT_PLAYLIST_FS, id);
        }
    }
}
