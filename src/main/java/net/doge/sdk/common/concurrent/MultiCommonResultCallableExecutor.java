package net.doge.sdk.common.concurrent;

import net.doge.catalog.query.CommonResult;
import net.doge.util.core.collection.ListUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

// 平台请求的提交、超时与取消由 RequestBatch 统一管理。
public class MultiCommonResultCallableExecutor<T> {
    private final RequestBatch<CommonResult<T>> batch;

    // 多平台搜索限时汇总，保留已经返回的结果，单个平台允许更长的网络等待。
    public static <T> MultiCommonResultCallableExecutor<T> search(boolean allSources) {
        return new MultiCommonResultCallableExecutor<>(SdkTasks::request, allSources ? 6 : 12, TimeUnit.SECONDS);
    }

    public MultiCommonResultCallableExecutor() {
        batch = new RequestBatch<>();
    }

    public MultiCommonResultCallableExecutor(Executor executor, long timeout, TimeUnit unit) {
        batch = new RequestBatch<>(executor, timeout, unit);
    }

    public void submit(Callable<CommonResult<T>> task) {
        batch.submit(task);
    }

    // 单平台保留游标。多平台逐行交错去重，页数仍取平台总数最大值。
    public CommonResult<T> getResult() {
        List<CommonResult<T>> results = batch.await();
        List<List<T>> pages = new ArrayList<>();
        Integer total = null;
        for (CommonResult<T> result : results) {
            if (result == null) continue;
            pages.add(result.data);
            if (result.hasTotal()) total = total == null ? result.total : Math.max(total, result.total);
        }
        if (pages.isEmpty() && !batch.failures().isEmpty())
            throw new CompletionException(batch.failures().get(0));
        if (pages.isEmpty()) return CommonResult.create();
        String cursor = results.size() == 1 ? results.get(0).cursor : "";
        return new CommonResult<>(ListUtil.joinAll(pages), total, cursor);
    }
}
