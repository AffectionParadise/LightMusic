package net.doge.ui.catalog;

import net.doge.catalog.search.SearchQueries;
import net.doge.infra.log.LogUtil;

import javax.swing.*;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.function.Supplier;

// 搜索建议与热搜独立管理请求代次，所有界面回调都回到事件线程。
public final class KeywordRequests {
    private final SearchQueries queries;
    private final ExecutorService executor;
    private final Supplier<String> keyword;
    private final Consumer<Set<String>> suggestions, popular;
    private final Consumer<RuntimeException> error;
    private final Timer delay = new Timer(150, e -> refreshSuggestions());
    private Future<?> suggestionTask, popularTask;
    private long suggestionRevision, popularRevision;

    public KeywordRequests(SearchQueries queries, ExecutorService executor, Supplier<String> keyword,
                           Consumer<Set<String>> suggestions, Consumer<Set<String>> popular,
                           Consumer<RuntimeException> error) {
        this.queries = queries;
        this.executor = executor;
        this.keyword = keyword;
        this.suggestions = suggestions;
        this.popular = popular;
        this.error = error;
        delay.setRepeats(false);
    }

    // 用户离开搜索页或修改内容时，使正在返回的旧结果失效。
    public void cancelSuggestions() {
        delay.stop();
        suggestionRevision++;
        if (suggestionTask != null) suggestionTask.cancel(false);
        suggestionTask = null;
    }

    // 连续输入只请求最后一个有效关键词。
    public void schedule() {
        cancelSuggestions();
        if (!keyword.get().isEmpty()) delay.restart();
    }

    public void refreshSuggestions() {
        cancelSuggestions();
        String input = keyword.get();
        if (input.isEmpty()) return;
        long ticket = suggestionRevision;
        suggestionTask = executor.submit(() -> {
            try {
                Set<String> values = queries.getSearchSuggestion(input);
                SwingUtilities.invokeLater(() -> {
                    if (ticket != suggestionRevision) return;
                    suggestionTask = null;
                    if (input.equals(keyword.get())) suggestions.accept(values);
                });
            } catch (RuntimeException failure) {
                LogUtil.error("获取歌曲搜索建议失败", failure);
            }
        });
    }

    public void cancelPopular() {
        popularRevision++;
        if (popularTask != null) popularTask.cancel(false);
        popularTask = null;
    }

    // 手动刷新不受自动加载开关限制，同一时刻仅发起一次。
    public void refreshPopular() {
        if (popularTask != null) return;
        long ticket = popularRevision;
        popularTask = executor.submit(() -> {
            try {
                Set<String> values = queries.getHotSearch();
                SwingUtilities.invokeLater(() -> {
                    if (ticket != popularRevision) return;
                    popularTask = null;
                    popular.accept(values);
                });
            } catch (RuntimeException failure) {
                SwingUtilities.invokeLater(() -> {
                    if (ticket != popularRevision) return;
                    popularTask = null;
                    error.accept(failure);
                });
            }
        });
    }
}
