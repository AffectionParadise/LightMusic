package net.doge.sdk.service.music.search;

import net.doge.sdk.common.concurrent.MultiListCallableExecutor;
import net.doge.sdk.service.music.search.impl.searchsuggestion.*;
import net.doge.util.core.text.StringUtil;

import java.util.LinkedHashSet;
import java.util.Set;

public class SearchSuggestionReq {
    private static final class Holder {
        static final SearchSuggestionReq INSTANCE = new SearchSuggestionReq();
    }

    private SearchSuggestionReq() {
    }

    public static SearchSuggestionReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 获取搜索建议
     *
     * @return
     */
    public Set<String> getSearchSuggestion(String keyword) {
        // 关键词为空时直接跳出
        if (StringUtil.isEmpty(keyword.trim())) return new LinkedHashSet<>();
        MultiListCallableExecutor<String> executor = new MultiListCallableExecutor<>();
        executor.submit(() -> NcSearchSuggestionReq.getInstance().getSimpleSearchSuggestion(keyword));
        executor.submit(() -> NcSearchSuggestionReq.getInstance().getSearchSuggestion(keyword));
        executor.submit(() -> KgSearchSuggestionReq.getInstance().getSearchSuggestion(keyword));
        executor.submit(() -> KgSearchSuggestionReq.getInstance().getSearchSuggestionV2(keyword));
        executor.submit(() -> QqSearchSuggestionReq.getInstance().getSearchSuggestion(keyword));
        executor.submit(() -> KwSearchSuggestionReq.getInstance().getSearchSuggestion(keyword));
        executor.submit(() -> MgSearchSuggestionReq.getInstance().getSearchSuggestion(keyword));
        executor.submit(() -> QiSearchSuggestionReq.getInstance().getSearchSuggestion(keyword));
        executor.submit(() -> QsSearchSuggestionReq.getInstance().getSearchSuggestion(keyword));
        return executor.getResultAsSet();
    }
}
