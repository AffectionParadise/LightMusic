package net.doge.sdk.service.radio.tag.impl;

import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;
import net.doge.util.core.text.RegexUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class DbHotRadioTagReq {
    private static final class Holder {
        static final DbHotRadioTagReq INSTANCE = new DbHotRadioTagReq();
    }

    private DbHotRadioTagReq() {
    }

    public static DbHotRadioTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 电台标签 API (豆瓣)
    private final String RADIO_TAG_DB_API = "https://movie.douban.com/chart";
    // 游戏电台标签 API (豆瓣)
    private final String GAME_RADIO_TAG_DB_API = "https://www.douban.com/game/explore";

    /**
     * 分类电台标签
     *
     * @return
     */
    public void initRadioTag(TagTable.Builder entries) {
        String radioTagBody = HttpRequest.get(RADIO_TAG_DB_API)
                .executeAsStr();
        Document doc = Jsoup.parse(radioTagBody);
        Elements tags = doc.select(".types span a");
        for (int i = 0, len = tags.size(); i < len; i++) {
            Element tag = tags.get(i);

            String name = tag.text();
            String id = RegexUtil.getGroup1("type=(\\d+)", tag.attr("href"));

            entries.put(name, TagModule.CAT_RADIO_DB, id);
        }
    }

    /**
     * 分类游戏电台标签
     *
     * @return
     */
    public void initGameRadioTag(TagTable.Builder entries) {
        String radioTagBody = HttpRequest.get(GAME_RADIO_TAG_DB_API)
                .executeAsStr();
        Document doc = Jsoup.parse(radioTagBody);
        Elements fieldset = doc.select("form.filters fieldset");
        Elements tags = fieldset.first().select("label:not(.is-active)");
        for (int i = 0, len = tags.size(); i < len; i++) {
            Element tag = tags.get(i);

            String name = tag.text();
            String id = tag.getElementsByTag("input").attr("value");

            entries.put(name, TagModule.CAT_GAME_RADIO_DB, id + " ");
        }
        tags = fieldset.last().select("label:not(.is-active)");
        for (int i = 0, len = tags.size(); i < len; i++) {
            Element tag = tags.get(i);

            String name = tag.text();
            String id = tag.getElementsByTag("input").attr("value");

            entries.put(name, TagModule.CAT_GAME_RADIO_DB, " " + id);
        }
    }
}
