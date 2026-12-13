package net.doge.sdk.service.mv.tag.impl;

import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class LzMvTagReq {
    private static final class Holder {
        static final LzMvTagReq INSTANCE = new LzMvTagReq();
    }

    private LzMvTagReq() {
    }

    public static LzMvTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 视频标签 API (李志)
    private final String VIDEO_TAG_LZ_API = "https://www.lizhinb.com/ssp/";

    /**
     * 视频标签
     *
     * @return
     */
    public void initVideoTag(TagTable.Builder entries) {
        String mvTagBody = HttpRequest.get(VIDEO_TAG_LZ_API)
                .executeAsStr();
        Document doc = Jsoup.parse(mvTagBody);
        Elements tags = doc.select(".nbvp-wall-filter-btn");
        for (int i = 0, len = tags.size(); i < len; i++) {
            Element tag = tags.get(i);

            String id = tag.attr("data-filter");
            String name = tag.text();

            if ("全部".equals(name)) continue;

            entries.put(name, TagModule.VIDEO_LZ, id);
        }
    }
}
