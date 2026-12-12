package net.doge.sdk.common.concurrent;

import net.doge.infra.log.LogUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.*;

// 一个批次共享截止时间，子任务可乱序完成，结果按提交顺序交给具体的合并器。
public final class RequestBatch<T> {
    private static final ThreadLocal<Boolean> IN_PROVIDER = new ThreadLocal<>();
    private final List<FutureTask<T>> tasks = new ArrayList<>();
    private final List<Throwable> failures = new ArrayList<>();
    private final Executor executor;
    private final long timeoutNanos;
    private long deadline;

    public RequestBatch() {
        this(SdkTasks::request, 30, TimeUnit.SECONDS);
    }

    public RequestBatch(Executor executor, long timeout, TimeUnit unit) {
        if (timeout <= 0) throw new IllegalArgumentException("timeout");
        this.executor = executor;
        timeoutNanos = unit.toNanos(timeout);
    }

    // 嵌套聚合直接在当前平台任务中执行，避免父任务占满池后互相等待。
    public void submit(Callable<T> operation) {
        if (Thread.currentThread().isInterrupted()) {
            cancel();
            throw new CancellationException();
        }
        if (tasks.isEmpty()) deadline = System.nanoTime() + timeoutNanos;
        FutureTask<T> task = new FutureTask<>(operation);
        tasks.add(task);
        if (IN_PROVIDER.get() != null) {
            task.run();
            return;
        }
        try {
            executor.execute(() -> {
                IN_PROVIDER.set(true);
                try {
                    task.run();
                } finally {
                    IN_PROVIDER.remove();
                }
            });
        } catch (RejectedExecutionException ex) {
            task.cancel(false);
            recordFailure(ex);
        }
    }

    // 某个平台超时不丢弃已完成的其他平台。调用方中断时取消整批任务。
    public List<T> await() {
        List<T> results = new ArrayList<>();
        for (FutureTask<T> task : tasks) {
            if (task.isCancelled()) continue;
            try {
                if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
                results.add(task.get(Math.max(0, deadline - System.nanoTime()), TimeUnit.NANOSECONDS));
            } catch (InterruptedException ex) {
                cancel();
                Thread.currentThread().interrupt();
                throw new CancellationException();
            } catch (ExecutionException ex) {
                if (!(ex.getCause() instanceof CancellationException)) recordFailure(ex.getCause());
            } catch (TimeoutException ex) {
                task.cancel(true);
                recordFailure(ex);
            } catch (CancellationException ignored) {
                // 已被调用方取消的任务不作为平台故障上报。
            }
        }
        return results;
    }

    public void cancel() {
        for (FutureTask<T> task : tasks) task.cancel(true);
    }

    public List<Throwable> failures() {
        return Collections.unmodifiableList(failures);
    }

    private void recordFailure(Throwable error) {
        failures.add(error);
        LogUtil.error("平台请求失败", error);
    }
}
