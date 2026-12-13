package net.doge.sdk.service.mv.rcmd;

import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagTable;
import net.doge.sdk.common.concurrent.MultiCommonResultCallableExecutor;
import net.doge.sdk.service.mv.rcmd.impl.*;

public class RecommendMvReq {
    private static final class Holder {
        static final RecommendMvReq INSTANCE = new RecommendMvReq();
    }

    private RecommendMvReq() {
    }

    public static RecommendMvReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 获取推荐 MV
     */
    public CommonResult<NetMvInfo> getRecommendMvs(int src, String tag, int page, int limit) {
        MultiCommonResultCallableExecutor<NetMvInfo> executor = new MultiCommonResultCallableExecutor<>();
        boolean defaultTag = TagTable.isDefault(tag);
        if (src == NetResourceSource.NC || src == NetResourceSource.ALL) {
            NcRecommendMvReq ncRecommendMvReq = NcRecommendMvReq.getInstance();
            if (defaultTag) executor.submit(() -> ncRecommendMvReq.getRecommendMv(page, limit));
            executor.submit(() -> ncRecommendMvReq.getMvRank(tag, page, limit));
            executor.submit(() -> ncRecommendMvReq.getNewMv(tag, page, limit));
            executor.submit(() -> ncRecommendMvReq.getAllMv(tag, page, limit));
            if (defaultTag) executor.submit(() -> ncRecommendMvReq.getExclusiveMv(page, limit));
        }
        if (src == NetResourceSource.KG || src == NetResourceSource.ALL) {
            KgRecommendMvReq kgRecommendMvReq = KgRecommendMvReq.getInstance();
            executor.submit(() -> kgRecommendMvReq.getRecommendMv(tag, page, limit));
            executor.submit(() -> kgRecommendMvReq.getIpMv(tag, page, limit));
        }
        if (src == NetResourceSource.QQ || src == NetResourceSource.ALL) {
            QqRecommendMvReq qqRecommendMvReq = QqRecommendMvReq.getInstance();
            executor.submit(() -> qqRecommendMvReq.getRecommendMv(tag, page, limit));
            executor.submit(() -> qqRecommendMvReq.getNewMv(tag, page, limit));
        }
        if (src == NetResourceSource.KW || src == NetResourceSource.ALL) {
            executor.submit(() -> KwRecommendMvReq.getInstance().getRecommendMv(tag, page, limit));
        }
        if (src == NetResourceSource.QI || src == NetResourceSource.ALL) {
            if (defaultTag) executor.submit(() -> QiRecommendMvReq.getInstance().getRecommendMv(page, limit));
        }
        if (src == NetResourceSource.FS || src == NetResourceSource.ALL) {
            if (defaultTag) {
                FsRecommendMvReq fsRecommendMvReq = FsRecommendMvReq.getInstance();
                executor.submit(() -> fsRecommendMvReq.getRecommendMv(page, limit));
                executor.submit(() -> fsRecommendMvReq.getHotMv(page, limit));
                executor.submit(() -> fsRecommendMvReq.getNewMv(page, limit));
            }
        }
        if (src == NetResourceSource.HK || src == NetResourceSource.ALL) {
            HkRecommendMvReq hkRecommendMvReq = HkRecommendMvReq.getInstance();
            if (defaultTag) executor.submit(() -> hkRecommendMvReq.getGuessVideo(page, limit));
            if (defaultTag) executor.submit(() -> hkRecommendMvReq.getTopVideo(page, limit));
            executor.submit(() -> hkRecommendMvReq.getRecommendVideo(tag, limit));
        }
        if (src == NetResourceSource.BI || src == NetResourceSource.ALL) {
            BiRecommendMvReq biRecommendMvReq = BiRecommendMvReq.getInstance();
            if (defaultTag) {
                executor.submit(() -> biRecommendMvReq.getIndexRecVideo(page, limit));
                executor.submit(() -> biRecommendMvReq.getHotVideo(page, limit));
                executor.submit(() -> biRecommendMvReq.getPopPreciousVideo(page, limit));
            }
            executor.submit(() -> biRecommendMvReq.getCatRankVideo(tag, page, limit));
            executor.submit(() -> biRecommendMvReq.getCatNewVideo(tag, page, limit));
            executor.submit(() -> biRecommendMvReq.getPopSeriesVideo(tag, page, limit));
        }
        if (src == NetResourceSource.FA || src == NetResourceSource.ALL) {
            FaRecommendMvReq faRecommendMvReq = FaRecommendMvReq.getInstance();
            executor.submit(() -> faRecommendMvReq.getVideo(tag, page, limit));
            executor.submit(() -> faRecommendMvReq.getLive(tag, page, limit));
        }
        if (src == NetResourceSource.LZ || src == NetResourceSource.ALL) {
            executor.submit(() -> LzRecommendMvReq.getInstance().getVideo(tag, page, limit));
        }
        return executor.getResult();
    }
}
