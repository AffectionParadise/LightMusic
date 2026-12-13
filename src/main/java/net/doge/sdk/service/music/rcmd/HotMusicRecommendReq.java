package net.doge.sdk.service.music.rcmd;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagTable;
import net.doge.sdk.common.concurrent.MultiCommonResultCallableExecutor;
import net.doge.sdk.service.music.rcmd.impl.hotmusic.*;

public class HotMusicRecommendReq {
    private static final class Holder {
        static final HotMusicRecommendReq INSTANCE = new HotMusicRecommendReq();
    }

    private HotMusicRecommendReq() {
    }

    public static HotMusicRecommendReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 获取飙升歌曲
     */
    public CommonResult<NetMusicInfo> getHotMusicRecommend(int src, String tag, int page, int limit) {
        MultiCommonResultCallableExecutor<NetMusicInfo> executor = new MultiCommonResultCallableExecutor<>();
        boolean defaultTag = TagTable.isDefault(tag);
        if (defaultTag) {
            if (src == NetResourceSource.NC || src == NetResourceSource.ALL) {
                NcHotMusicRecommendReq ncHotMusicRecommendReq = NcHotMusicRecommendReq.getInstance();
                executor.submit(() -> ncHotMusicRecommendReq.getUpMusic(page, limit));
                executor.submit(() -> ncHotMusicRecommendReq.getHotMusic(page, limit));
            }
            if (src == NetResourceSource.KG || src == NetResourceSource.ALL) {
                KgHotMusicRecommendReq kgHotMusicRecommendReq = KgHotMusicRecommendReq.getInstance();
                executor.submit(() -> kgHotMusicRecommendReq.getCardSong(tag, page, limit));
                executor.submit(() -> kgHotMusicRecommendReq.getUpMusic(page, limit));
                executor.submit(() -> kgHotMusicRecommendReq.getTop500(page, limit));
            }
            if (src == NetResourceSource.QQ || src == NetResourceSource.ALL) {
                QqHotMusicRecommendReq qqHotMusicRecommendReq = QqHotMusicRecommendReq.getInstance();
                executor.submit(() -> qqHotMusicRecommendReq.getPopularMusic(page, limit));
                executor.submit(() -> qqHotMusicRecommendReq.getHotMusic(page, limit));
            }
            if (src == NetResourceSource.KW || src == NetResourceSource.ALL) {
                KwHotMusicRecommendReq kwHotMusicRecommendReq = KwHotMusicRecommendReq.getInstance();
                executor.submit(() -> kwHotMusicRecommendReq.getUpMusic(page, limit));
                executor.submit(() -> kwHotMusicRecommendReq.getHotMusic(page, limit));
            }
            if (src == NetResourceSource.MG || src == NetResourceSource.ALL) {
                executor.submit(() -> MgHotMusicRecommendReq.getInstance().getHotMusic(page, limit));
            }
            if (src == NetResourceSource.HF || src == NetResourceSource.ALL) {
                executor.submit(() -> HfHotMusicRecommendReq.getInstance().getHotMusic(tag, page, limit));
            }
            if (src == NetResourceSource.GG || src == NetResourceSource.ALL) {
                executor.submit(() -> GgHotMusicRecommendReq.getInstance().getHotMusic(tag, page, limit));
            }
            if (src == NetResourceSource.FS || src == NetResourceSource.ALL) {
                FsHotMusicRecommendReq fsHotMusicRecommendReq = FsHotMusicRecommendReq.getInstance();
                executor.submit(() -> fsHotMusicRecommendReq.getSpreadYcSong(page, limit));
                executor.submit(() -> fsHotMusicRecommendReq.getShareYcSong(page, limit));
                executor.submit(() -> fsHotMusicRecommendReq.getSpreadFcSong(page, limit));
                executor.submit(() -> fsHotMusicRecommendReq.getShareFcSong(page, limit));
                executor.submit(() -> fsHotMusicRecommendReq.getHotBzSong(page, limit));
                executor.submit(() -> fsHotMusicRecommendReq.getRankBzSong(page, limit));
            }
            if (src == NetResourceSource.FA || src == NetResourceSource.ALL) {
                executor.submit(() -> FaHotMusicRecommendReq.getInstance().getHotMusic(page, limit));
            }
        } else {
            if (src == NetResourceSource.NC || src == NetResourceSource.ALL)
                executor.submit(() -> NcHotMusicRecommendReq.getInstance().getStyleHotSong(tag, page, limit));
            if (src == NetResourceSource.KG || src == NetResourceSource.ALL) {
                KgHotMusicRecommendReq kgHotMusicRecommendReq = KgHotMusicRecommendReq.getInstance();
                executor.submit(() -> kgHotMusicRecommendReq.getCardSong(tag, page, limit));
                executor.submit(() -> kgHotMusicRecommendReq.getThemeSong(tag, page, limit));
                executor.submit(() -> kgHotMusicRecommendReq.getFmSong(tag, page, limit));
                executor.submit(() -> kgHotMusicRecommendReq.getIpSong(tag, page, limit));
            }
            if (src == NetResourceSource.HF || src == NetResourceSource.ALL)
                executor.submit(() -> HfHotMusicRecommendReq.getInstance().getHotMusic(tag, page, limit));
            if (src == NetResourceSource.GG || src == NetResourceSource.ALL)
                executor.submit(() -> GgHotMusicRecommendReq.getInstance().getHotMusic(tag, page, limit));
        }
        return executor.getResult();
    }
}
