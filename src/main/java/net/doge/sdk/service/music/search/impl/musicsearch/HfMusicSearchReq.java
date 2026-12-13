package net.doge.sdk.service.music.search.impl.musicsearch;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.SourceSupported;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.service.hf.HfCatalog;
import net.doge.sdk.service.hf.HfPages;
import net.doge.util.core.text.StringUtil;

import java.util.HashMap;
import java.util.Map;

public class HfMusicSearchReq {
    private static final class Holder {
        static final HfMusicSearchReq INSTANCE = new HfMusicSearchReq();
    }

    private HfMusicSearchReq() {
    }

    public static HfMusicSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 搜索首页使用查询参数，后续页面将关键词和页码作为独立路径段编码。
    private final String SEARCH_MUSIC_HF_API = HfPages.BASE + "search";

    public CommonResult<NetMusicInfo> searchMusic(String keyword, int page, int limit) {
        if (StringUtil.isEmpty(keyword) || keyword.trim().isEmpty()) return CommonResult.create();
        int size = SourceSupported.HF_SONG_PAGE_SIZE;
        return HfCatalog.page(page, Math.min(limit, size), size, number -> {
            Map<String, Object> params = new HashMap<>();
            HttpRequest request = HttpRequest.get(SEARCH_MUSIC_HF_API);
            if (number == 1) params.put("keyword", keyword);
            else request.pathSegment(keyword).pathSegment(Integer.toString(number));
            return HfPages.get(request.queryParams(params).timeout(5, 10, 5));
        });
    }
}
