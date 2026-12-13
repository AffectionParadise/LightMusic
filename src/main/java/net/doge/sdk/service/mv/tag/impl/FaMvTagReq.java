package net.doge.sdk.service.mv.tag.impl;

import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class FaMvTagReq {
    private static final class Holder {
        static final FaMvTagReq INSTANCE = new FaMvTagReq();
    }

    private FaMvTagReq() {
    }

    public static FaMvTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 视频标签 API (发姐)
    private final String VIDEO_TAG_FA_API = "https://www.chatcyf.com/video/";
    // 直播标签 API (发姐)
    private final String LIVE_TAG_FA_API = "https://www.chatcyf.com/teaparty/";

    /**
     * 视频标签
     *
     * @return
     */
    public void initVideoTag(TagTable.Builder entries) {
        String mvTagBody = HttpRequest.get(VIDEO_TAG_FA_API)
                .executeAsStr();
        Document doc = Jsoup.parse(mvTagBody);
        Elements tags = doc.select(".filter-item .filter a");
        for (int i = 0, len = tags.size(); i < len; i++) {
            Element a = tags.get(i);

            String id = RegexUtil.getGroup1("video/(.*?)/", a.attr("href"));
            if (StringUtil.isEmpty(id)) continue;
            String name = a.text();

            entries.put(name, TagModule.VIDEO_FA, id + " ");
        }
    }

    /**
     * 直播标签
     *
     * @return
     */
    public void initLiveTag(TagTable.Builder entries) {
        String mvTagBody = HttpRequest.get(LIVE_TAG_FA_API)
                .executeAsStr();
        Document doc = Jsoup.parse(mvTagBody);
        Elements tags = doc.select(".filter-item .filter a");
        for (int i = 0, len = tags.size(); i < len; i++) {
            Element a = tags.get(i);

            String id = RegexUtil.getGroup1("teaparty/(.*?)/", a.attr("href"));
            if (StringUtil.isEmpty(id)) continue;
            String name = a.text();

            entries.put(name, TagModule.VIDEO_FA, " " + id);
        }
    }
}
