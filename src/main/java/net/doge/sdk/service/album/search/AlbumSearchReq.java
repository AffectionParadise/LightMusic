package net.doge.sdk.service.album.search;

import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.common.concurrent.MultiCommonResultCallableExecutor;
import net.doge.sdk.service.album.search.impl.*;

public class AlbumSearchReq {
    private static final class Holder {
        static final AlbumSearchReq INSTANCE = new AlbumSearchReq();
    }

    private AlbumSearchReq() {
    }

    public static AlbumSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据关键词获取专辑
     */
    public CommonResult<NetAlbumInfo> searchAlbums(int src, String keyword, int page, int limit) {
        MultiCommonResultCallableExecutor<NetAlbumInfo> executor = MultiCommonResultCallableExecutor.search(src == NetResourceSource.ALL);
        if (src == NetResourceSource.NC || src == NetResourceSource.ALL)
            executor.submit(() -> NcAlbumSearchReq.getInstance().searchAlbums(keyword, page, limit));
        if (src == NetResourceSource.KG || src == NetResourceSource.ALL)
            executor.submit(() -> KgAlbumSearchReq.getInstance().searchAlbums(keyword, page, limit));
        if (src == NetResourceSource.QQ || src == NetResourceSource.ALL)
            executor.submit(() -> QqAlbumSearchReq.getInstance().searchAlbums(keyword, page, limit));
        if (src == NetResourceSource.KW || src == NetResourceSource.ALL)
            executor.submit(() -> KwAlbumSearchReq.getInstance().searchAlbums(keyword, page, limit));
        if (src == NetResourceSource.MG || src == NetResourceSource.ALL)
            executor.submit(() -> MgAlbumSearchReq.getInstance().searchAlbums(keyword, page, limit));
        if (src == NetResourceSource.QI || src == NetResourceSource.ALL)
            executor.submit(() -> QiAlbumSearchReq.getInstance().searchAlbums(keyword, page, limit));
        if (src == NetResourceSource.DB || src == NetResourceSource.ALL)
            executor.submit(() -> DbAlbumSearchReq.getInstance().searchAlbums(keyword, page, limit));
        if (src == NetResourceSource.DT || src == NetResourceSource.ALL) {
            DtAlbumSearchReq dtAlbumSearchReq = DtAlbumSearchReq.getInstance();
            executor.submit(() -> dtAlbumSearchReq.searchAlbums(keyword, page, limit));
            executor.submit(() -> dtAlbumSearchReq.searchAlbums2(keyword, page, limit));
        }
        if (src == NetResourceSource.QS || src == NetResourceSource.ALL)
            executor.submit(() -> QsAlbumSearchReq.getInstance().searchAlbums(keyword, page, limit));
        return executor.getResult();
    }
}
