package net.doge.sdk.service.music.search.impl.musicsearch;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.service.music.GgPage;
import net.doge.util.core.net.UrlUtil;
import org.jsoup.Jsoup;

public class GgMusicSearchReq {
    private static final class Holder {
        static final GgMusicSearchReq INSTANCE = new GgMusicSearchReq();
    }

    private GgMusicSearchReq() {
    }

    public static GgMusicSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 关键词搜索歌曲 API (咕咕咕音乐)
    private final String SEARCH_MUSIC_GG_API = GgPage.ROOT + "search-%s.htm";

    // 搜索页一次返回至多一组匹配，前端按用户的每页数量分页。
    public CommonResult<NetMusicInfo> searchMusic(String keyword, int page, int limit) {
        if (keyword == null || keyword.isBlank()) return CommonResult.create();
        String encodedKeyword = UrlUtil.encodeAll(keyword.trim()).replace("-", "%2D").replace("%", "_");
        String body = HttpRequest.get(String.format(SEARCH_MUSIC_GG_API, encodedKeyword))
                .executeAsStr();
        return GgPage.songs(Jsoup.parse(body, GgPage.ROOT), page, limit);
    }
}
