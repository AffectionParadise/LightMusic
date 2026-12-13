package net.doge.sdk.service.rank.fetch;

import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.common.concurrent.MultiCommonResultCallableExecutor;
import net.doge.sdk.service.rank.fetch.impl.*;

public class RankFetchReq {
    private static final class Holder {
        static final RankFetchReq INSTANCE = new RankFetchReq();
    }

    private RankFetchReq() {
    }

    public static RankFetchReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 获取所有榜单
     */
    public CommonResult<NetRankInfo> getRanks(int src) {
        MultiCommonResultCallableExecutor<NetRankInfo> executor = new MultiCommonResultCallableExecutor<>();
        if (src == NetResourceSource.NC || src == NetResourceSource.ALL)
            executor.submit(() -> NcRankFetchReq.getInstance().getRanks());
        if (src == NetResourceSource.KG || src == NetResourceSource.ALL)
            executor.submit(() -> KgRankFetchReq.getInstance().getRanks());
        if (src == NetResourceSource.QQ || src == NetResourceSource.ALL) {
            QqRankFetchReq qqRankFetchReq = QqRankFetchReq.getInstance();
            executor.submit(() -> qqRankFetchReq.getRanks());
            executor.submit(() -> qqRankFetchReq.getRanksV2());
        }
        if (src == NetResourceSource.KW || src == NetResourceSource.ALL) {
            KwRankFetchReq kwRankFetchReq = KwRankFetchReq.getInstance();
            executor.submit(() -> kwRankFetchReq.getRanks());
            executor.submit(() -> kwRankFetchReq.getRanksV2());
//            executor.submit(()-> kwRankFetchReq.getRecRanks());
        }
        if (src == NetResourceSource.MG || src == NetResourceSource.ALL) {
            MgRankFetchReq mgRankFetchReq = MgRankFetchReq.getInstance();
            executor.submit(() -> mgRankFetchReq.getRanks());
            executor.submit(() -> mgRankFetchReq.getRanksV2());
        }
        if (src == NetResourceSource.QI || src == NetResourceSource.ALL)
            executor.submit(() -> QiRankFetchReq.getInstance().getRanks());
        if (src == NetResourceSource.ME || src == NetResourceSource.ALL)
            executor.submit(() -> MeRankFetchReq.getInstance().getRanks());
        if (src == NetResourceSource.QS || src == NetResourceSource.ALL)
            executor.submit(() -> QsRankFetchReq.getInstance().getRanks());
        return executor.getResult();
    }
}
