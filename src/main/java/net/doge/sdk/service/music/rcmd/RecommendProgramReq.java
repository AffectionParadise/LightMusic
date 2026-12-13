package net.doge.sdk.service.music.rcmd;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagTable;
import net.doge.sdk.common.concurrent.MultiCommonResultCallableExecutor;
import net.doge.sdk.service.music.rcmd.impl.program.MeRecommendProgramReq;
import net.doge.sdk.service.music.rcmd.impl.program.NcRecommendProgramReq;

public class RecommendProgramReq {
    private static final class Holder {
        static final RecommendProgramReq INSTANCE = new RecommendProgramReq();
    }

    private RecommendProgramReq() {
    }

    public static RecommendProgramReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 获取推荐节目
     */
    public CommonResult<NetMusicInfo> getRecommendPrograms(int src, String tag, int page, int limit) {
        MultiCommonResultCallableExecutor<NetMusicInfo> executor = new MultiCommonResultCallableExecutor<>();
        boolean defaultTag = TagTable.isDefault(tag);
        if (defaultTag) {
            if (src == NetResourceSource.NC || src == NetResourceSource.ALL) {
                NcRecommendProgramReq ncRecommendProgramReq = NcRecommendProgramReq.getInstance();
                executor.submit(() -> ncRecommendProgramReq.getRecommendPrograms(page, limit));
                executor.submit(() -> ncRecommendProgramReq.getPersonalizedPrograms(page, limit));
                executor.submit(() -> ncRecommendProgramReq.get24HoursPrograms(page, limit));
                executor.submit(() -> ncRecommendProgramReq.getProgramsRank(page, limit));
            }
            if (src == NetResourceSource.ME || src == NetResourceSource.ALL) {
                executor.submit(() -> MeRecommendProgramReq.getInstance().getRecPrograms(page, limit));
            }
        } else {
            if (src == NetResourceSource.ME || src == NetResourceSource.ALL) {
                MeRecommendProgramReq meRecommendProgramReq = MeRecommendProgramReq.getInstance();
                executor.submit(() -> meRecommendProgramReq.getExpPrograms(tag, page, limit));
                executor.submit(() -> meRecommendProgramReq.getIndexCatPrograms(tag, page, limit));
                executor.submit(() -> meRecommendProgramReq.getIndexCatNewPrograms(tag, page, limit));
                executor.submit(() -> meRecommendProgramReq.getIndexCatProgramsRank(tag, page, limit));
            }
        }
        return executor.getResult();
    }
}
