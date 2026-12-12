package net.doge.sdk.common.concurrent;

import java.util.concurrent.Executors;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

// 平台请求的提交、超时与取消由 RequestBatch 统一管理。
public class MultiRunnableExecutor {
    private final RequestBatch<Void> batch;

    public MultiRunnableExecutor() {
        batch = new RequestBatch<>();
    }

    public MultiRunnableExecutor(Executor executor, long timeout, TimeUnit unit) {
        batch = new RequestBatch<>(executor, timeout, unit);
    }

    public void submit(Runnable task) {
        batch.submit(Executors.callable(task, null));
    }

    public void await() {
        batch.await();
    }
}
