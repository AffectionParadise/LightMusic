package net.doge.sdk.common.concurrent;

import net.doge.catalog.query.CommonResult;
import net.doge.util.core.PageUtil;

import java.util.*;
import java.util.concurrent.*;

// 使用可控的完成顺序验证分页、部分失败和嵌套请求，不访问线上平台。
public final class RequestBatchChecks {
    public static void main(String[] args) throws Exception {
        Deque<Runnable> queue = new ArrayDeque<>();
        MultiCommonResultCallableExecutor<String> pages =
                new MultiCommonResultCallableExecutor<>(queue::add, 1, TimeUnit.SECONDS);
        pages.submit(() -> new CommonResult<>(Arrays.asList("a", "c"), 5, "first"));
        pages.submit(() -> new CommonResult<>(Arrays.asList("b", "a"), 8, "next"));
        pages.submit(() -> {
            throw new IllegalStateException("offline fixture");
        });
        while (!queue.isEmpty()) queue.removeLast().run();
        CommonResult<String> merged = pages.getResult();
        if (!merged.data.equals(Arrays.asList("a", "b", "c")) || merged.total != 8 || merged.hasCursor())
            throw new AssertionError("ordering or partial failure");

        MultiCommonResultCallableExecutor<String> single =
                new MultiCommonResultCallableExecutor<>(Runnable::run, 1, TimeUnit.SECONDS);
        single.submit(() -> new CommonResult<>(Collections.singletonList("a"), null, "next"));
        CommonResult<String> unknown = single.getResult();
        if (unknown.hasTotal() || !unknown.hasCursor() || PageUtil.totalPageAtLeastOne(unknown.total, 10) != 1)
            throw new AssertionError("unknown total");
        if (!CommonResult.create().hasTotal() || CommonResult.create().hasCursor())
            throw new AssertionError("empty page");

        RequestBatch<Integer> timed = new RequestBatch<>(queue::add, 10, TimeUnit.MILLISECONDS);
        timed.submit(() -> 1);
        timed.submit(() -> 2);
        queue.removeLast().run();
        if (!timed.await().equals(Collections.singletonList(2)) || !(timed.failures().get(0) instanceof TimeoutException))
            throw new AssertionError("partial timeout");
        queue.remove().run();

        RequestBatch<Integer> cancelled = new RequestBatch<>(queue::add, 1, TimeUnit.SECONDS);
        cancelled.submit(() -> {
            throw new AssertionError("ran after cancellation");
        });
        Thread.currentThread().interrupt();
        try {
            cancelled.await();
            throw new AssertionError("missing cancellation");
        } catch (CancellationException expected) {
            if (!Thread.interrupted()) throw new AssertionError("lost interrupt");
        }
        queue.remove().run();
        if (!cancelled.await().isEmpty() || !cancelled.failures().isEmpty()) throw new AssertionError("late result");

        ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            RequestBatch<Integer> outer = new RequestBatch<>(worker, 2, TimeUnit.SECONDS);
            outer.submit(() -> {
                RequestBatch<Integer> inner = new RequestBatch<>(worker, 1, TimeUnit.SECONDS);
                inner.submit(() -> 42);
                return inner.await().get(0);
            });
            if (!outer.await().equals(Collections.singletonList(42))) throw new AssertionError("nested aggregation");
        } finally {
            worker.shutdownNow();
            if (!worker.awaitTermination(2, TimeUnit.SECONDS)) throw new AssertionError("worker leak");
        }
    }
}
