package net.doge.sdk.service.playlist.search;

import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.common.concurrent.MultiCommonResultCallableExecutor;
import net.doge.sdk.service.playlist.search.impl.*;

public class PlaylistSearchReq {
    private static final class Holder {
        static final PlaylistSearchReq INSTANCE = new PlaylistSearchReq();
    }

    private PlaylistSearchReq() {
    }

    public static PlaylistSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据关键词获取歌单
     */
    public CommonResult<NetPlaylistInfo> searchPlaylists(int src, String keyword, int page, int limit) {
        MultiCommonResultCallableExecutor<NetPlaylistInfo> executor = MultiCommonResultCallableExecutor.search(src == NetResourceSource.ALL);
        if (src == NetResourceSource.NC || src == NetResourceSource.ALL)
            executor.submit(() -> NcPlaylistSearchReq.getInstance().searchPlaylists(keyword, page, limit));
        if (src == NetResourceSource.KG || src == NetResourceSource.ALL)
            executor.submit(() -> KgPlaylistSearchReq.getInstance().searchPlaylists(keyword, page, limit));
        if (src == NetResourceSource.QQ || src == NetResourceSource.ALL)
            executor.submit(() -> QqPlaylistSearchReq.getInstance().searchPlaylists(keyword, page, limit));
        if (src == NetResourceSource.KW || src == NetResourceSource.ALL)
            executor.submit(() -> KwPlaylistSearchReq.getInstance().searchPlaylists(keyword, page, limit));
        if (src == NetResourceSource.MG || src == NetResourceSource.ALL)
            executor.submit(() -> MgPlaylistSearchReq.getInstance().searchPlaylists(keyword, page, limit));
        if (src == NetResourceSource.FS || src == NetResourceSource.ALL)
            executor.submit(() -> FsPlaylistSearchReq.getInstance().searchPlaylists(keyword, page, limit));
        if (src == NetResourceSource.QS || src == NetResourceSource.ALL)
            executor.submit(() -> QsPlaylistSearchReq.getInstance().searchPlaylists(keyword, page, limit));
        return executor.getResult();
    }
}
