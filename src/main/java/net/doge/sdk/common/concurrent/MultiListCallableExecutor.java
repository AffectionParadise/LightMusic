package net.doge.sdk.common.concurrent;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

// 平台请求的提交、超时与取消由 RequestBatch 统一管理。
public class MultiListCallableExecutor<T> {
    private final RequestBatch<List<T>> batch;

    public MultiListCallableExecutor() {
        batch = new RequestBatch<>();
    }

    public MultiListCallableExecutor(Executor executor, long timeout, TimeUnit unit) {
        batch = new RequestBatch<>(executor, timeout, unit);
    }

    public void submit(Callable<List<T>> task) {
        batch.submit(task);
    }

    // 用提交顺序决定去重后的首个位置。
    public Set<T> getResultAsSet() {
        Set<T> result = new LinkedHashSet<>();
        for (List<T> page : batch.await()) if (page != null) result.addAll(page);
        return result;
    }
}
