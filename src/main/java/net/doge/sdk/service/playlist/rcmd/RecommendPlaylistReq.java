package net.doge.sdk.service.playlist.rcmd;

import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagTable;
import net.doge.sdk.common.concurrent.MultiCommonResultCallableExecutor;
import net.doge.sdk.service.playlist.rcmd.impl.recommendplaylist.*;

public class RecommendPlaylistReq {
    private static final class Holder {
        static final RecommendPlaylistReq INSTANCE = new RecommendPlaylistReq();
    }

    private RecommendPlaylistReq() {
    }

    public static RecommendPlaylistReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 获取推荐歌单
     */
    public CommonResult<NetPlaylistInfo> getRecommendPlaylists(int src, String tag, int page, int limit) {
        MultiCommonResultCallableExecutor<NetPlaylistInfo> executor = new MultiCommonResultCallableExecutor<>();
        boolean defaultTag = TagTable.isDefault(tag);
        if (src == NetResourceSource.NC || src == NetResourceSource.ALL) {
            NcRecommendPlaylistReq ncRecommendPlaylistReq = NcRecommendPlaylistReq.getInstance();
            if (defaultTag) {
                executor.submit(() -> ncRecommendPlaylistReq.getDiscoverPlaylists(page, limit));
                executor.submit(() -> ncRecommendPlaylistReq.getRecommendPlaylists(page, limit));
            } else executor.submit(() -> ncRecommendPlaylistReq.getStylePlaylists(tag, page, limit));
        }
        if (src == NetResourceSource.KG || src == NetResourceSource.ALL) {
            KgRecommendPlaylistReq kgRecommendPlaylistReq = KgRecommendPlaylistReq.getInstance();
            if (defaultTag) {
                executor.submit(() -> kgRecommendPlaylistReq.getRecommendPlaylists(page));
                executor.submit(() -> kgRecommendPlaylistReq.getTopPlaylists(page, limit));
                executor.submit(() -> kgRecommendPlaylistReq.getSoundEffectPlaylists(page, limit));
            }
            executor.submit(() -> kgRecommendPlaylistReq.getRecommendTagPlaylists(tag, page, limit));
            executor.submit(() -> kgRecommendPlaylistReq.getNewTagPlaylists(tag, page, limit));
        }
        if (src == NetResourceSource.QQ || src == NetResourceSource.ALL) {
            QqRecommendPlaylistReq qqRecommendPlaylistReq = QqRecommendPlaylistReq.getInstance();
            if (defaultTag) executor.submit(() -> qqRecommendPlaylistReq.getRecommendPlaylistsQqDaily(page, limit));
//            executor.submit(() -> qqRecommendPlaylistReq.getRecommendPlaylists(page, limit));
            executor.submit(() -> qqRecommendPlaylistReq.getNewPlaylists(tag, page, limit));
        }
        if (src == NetResourceSource.KW || src == NetResourceSource.ALL) {
            KwRecommendPlaylistReq kwRecommendPlaylistReq = KwRecommendPlaylistReq.getInstance();
            if (defaultTag) {
                executor.submit(() -> kwRecommendPlaylistReq.getRecommendPlaylists(page, limit));
                executor.submit(() -> kwRecommendPlaylistReq.getNewPlaylists(page, limit));
            }
        }
        if (src == NetResourceSource.MG || src == NetResourceSource.ALL) {
            MgRecommendPlaylistReq mgRecommendPlaylistReq = MgRecommendPlaylistReq.getInstance();
            if (defaultTag) {
                executor.submit(() -> mgRecommendPlaylistReq.getSquarePlaylists(limit));
                executor.submit(() -> mgRecommendPlaylistReq.getIndexRecPlaylists(page, limit));
                executor.submit(() -> mgRecommendPlaylistReq.getRecNewPlaylists(page, limit));
//                executor.submit(() -> mgRecommendPlaylistReq.getRecommendPlaylists(page));
//                executor.submit(() -> mgRecommendPlaylistReq.getNewPlaylists(page));
            }
        }
        if (src == NetResourceSource.QI || src == NetResourceSource.ALL) {
            if (defaultTag) executor.submit(() -> QiRecommendPlaylistReq.getInstance().getRecPlaylists(page, limit));
        }
        if (src == NetResourceSource.ME || src == NetResourceSource.ALL) {
            MeRecommendPlaylistReq meRecommendPlaylistReq = MeRecommendPlaylistReq.getInstance();
            if (defaultTag) executor.submit(() -> meRecommendPlaylistReq.getRecPlaylists(page, limit));
            executor.submit(() -> meRecommendPlaylistReq.getNewPlaylists(tag, page, limit));
        }
        if (src == NetResourceSource.FS || src == NetResourceSource.ALL) {
            executor.submit(() -> FsRecommendPlaylistReq.getInstance().getNewPlaylists(tag, page, limit));
        }
        if (src == NetResourceSource.BI || src == NetResourceSource.ALL) {
            BiRecommendPlaylistReq biRecommendPlaylistReq = BiRecommendPlaylistReq.getInstance();
            if (defaultTag) {
                executor.submit(() -> biRecommendPlaylistReq.getRecPlaylists(page, limit));
                executor.submit(() -> biRecommendPlaylistReq.getHotPlaylists(page, limit));
                executor.submit(() -> biRecommendPlaylistReq.getAllPlaylists(page, limit));
            }
        }
        if (src == NetResourceSource.QS || src == NetResourceSource.ALL) {
            QsRecommendPlaylistReq qsRecommendPlaylistReq = QsRecommendPlaylistReq.getInstance();
            if (defaultTag) {
                executor.submit(() -> qsRecommendPlaylistReq.getRecPlaylists(page, limit));
                executor.submit(() -> qsRecommendPlaylistReq.getDiscoverPlaylists(page, limit));
            }
        }
        return executor.getResult();
    }
}
