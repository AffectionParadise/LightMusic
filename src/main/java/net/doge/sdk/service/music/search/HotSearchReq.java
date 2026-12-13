package net.doge.sdk.service.music.search;

import net.doge.sdk.common.concurrent.MultiListCallableExecutor;
import net.doge.sdk.service.music.search.impl.hotsearch.*;

import java.util.Set;

public class HotSearchReq {
    private static final class Holder {
        static final HotSearchReq INSTANCE = new HotSearchReq();
    }

    private HotSearchReq() {
    }

    public static HotSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 获取热搜
     *
     * @return
     */
    public Set<String> getHotSearch() {
        MultiListCallableExecutor<String> executor = new MultiListCallableExecutor<>();
        executor.submit(() -> NcHotSearchReq.getInstance().getHotSearch());
        executor.submit(() -> KgHotSearchReq.getInstance().getHotSearch());
        executor.submit(() -> KgHotSearchReq.getInstance().getDefaultSearch());
        executor.submit(() -> QqHotSearchReq.getInstance().getHotSearch());
        executor.submit(() -> KwHotSearchReq.getInstance().getHotSearch());
        executor.submit(() -> KwHotSearchReq.getInstance().getHotSearchWeb());
        executor.submit(() -> MgHotSearchReq.getInstance().getHotSearch());
//        executor.submit(() -> FsHotSearchReq.getInstance().getHotSearch());
        return executor.getResultAsSet();
    }
}
