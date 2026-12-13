package net.doge.sdk.service.album.tag.impl;

import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class DbNewAlbumTagReq {
    private static final class Holder {
        static final DbNewAlbumTagReq INSTANCE = new DbNewAlbumTagReq();
    }

    private DbNewAlbumTagReq() {
    }

    public static DbNewAlbumTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 专辑标签 API (豆瓣)
    private final String ALBUM_TAG_DB_API = "https://music.douban.com/tag/";

    /**
     * 分类专辑标签
     */
    public void initAlbumTag(TagTable.Builder entries) {
        String albumTagBody = HttpRequest.get(ALBUM_TAG_DB_API)
                .executeAsStr();
        Document doc = Jsoup.parse(albumTagBody);
        Elements tags = doc.select("tbody tr td a");
        for (int i = 0, len = tags.size(); i < len; i++) {
            Element tag = tags.get(i);

            String name = tag.text();
            String id = tag.text();

            entries.put(name, TagModule.CAT_ALBUM_DB, id);
        }
    }
}
