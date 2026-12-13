package net.doge.sdk.service.playlist.tag.impl.recplaylisttag;

import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class FsRecPlaylistTagReq {
    private static final class Holder {
        static final FsRecPlaylistTagReq INSTANCE = new FsRecPlaylistTagReq();
    }

    private FsRecPlaylistTagReq() {
    }

    public static FsRecPlaylistTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌单标签 API (5sing)
    private final String PLAYLIST_TAG_FS_API = "http://5sing.kugou.com/gd/gdList";

    /**
     * 推荐歌单标签
     *
     * @return
     */
    public void initRecPlaylistTag(TagTable.Builder entries) {
        String playlistTagBody = HttpRequest.get(PLAYLIST_TAG_FS_API)
                .executeAsStr();
        Document doc = Jsoup.parse(playlistTagBody);
        Elements tags = doc.select("ul.flx li a");
        for (int i = 0, len = tags.size(); i < len; i++) {
            Element tag = tags.get(i);

            String name = tag.text();
            String id = tag.text();

            entries.put(name, TagModule.NEW_PLAYLIST_FS, id);
        }
    }
}
