package net.doge.sdk.service.artist.search;

import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.common.concurrent.MultiCommonResultCallableExecutor;
import net.doge.sdk.service.artist.search.impl.*;

public class ArtistSearchReq {
    private static final class Holder {
        static final ArtistSearchReq INSTANCE = new ArtistSearchReq();
    }

    private ArtistSearchReq() {
    }

    public static ArtistSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据关键词获取歌手
     */
    public CommonResult<NetArtistInfo> searchArtists(int src, String keyword, int page, int limit) {
        MultiCommonResultCallableExecutor<NetArtistInfo> executor = MultiCommonResultCallableExecutor.search(src == NetResourceSource.ALL);
        if (src == NetResourceSource.NC || src == NetResourceSource.ALL)
            executor.submit(() -> NcArtistSearchReq.getInstance().searchArtists(keyword, page, limit));
        if (src == NetResourceSource.KG || src == NetResourceSource.ALL)
            executor.submit(() -> KgArtistSearchReq.getInstance().searchArtists(keyword, page, limit));
        if (src == NetResourceSource.QQ || src == NetResourceSource.ALL)
            executor.submit(() -> QqArtistSearchReq.getInstance().searchArtists(keyword, page, limit));
        if (src == NetResourceSource.KW || src == NetResourceSource.ALL)
            executor.submit(() -> KwArtistSearchReq.getInstance().searchArtists(keyword, page, limit));
        if (src == NetResourceSource.MG || src == NetResourceSource.ALL)
            executor.submit(() -> MgArtistSearchReq.getInstance().searchArtists(keyword, page, limit));
        if (src == NetResourceSource.QI || src == NetResourceSource.ALL)
            executor.submit(() -> QiArtistSearchReq.getInstance().searchArtists(keyword, page, limit));
        if (src == NetResourceSource.ME || src == NetResourceSource.ALL)
            executor.submit(() -> MeArtistSearchReq.getInstance().searchArtists(keyword, page, limit));
        if (src == NetResourceSource.DB || src == NetResourceSource.ALL)
            executor.submit(() -> DbArtistSearchReq.getInstance().searchArtists(keyword, page));
        if (src == NetResourceSource.QS || src == NetResourceSource.ALL)
            executor.submit(() -> QsArtistSearchReq.getInstance().searchArtists(keyword, page, limit));
        return executor.getResult();
    }
}
