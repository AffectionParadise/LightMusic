package net.doge.ui.catalog;

import net.doge.catalog.search.SearchQuery;

import javax.swing.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

// 搜索请求共享一个遮罩。查询替换、返回和后台完成都通过同一序号决定结果归属。
public final class SearchController {
    private final Executor worker;
    private final IntSupplier route;
    private final Consumer<Boolean> loading;
    private final Consumer<Exception> report;
    private final AtomicLong revision = new AtomicLong();
    private SearchQuery active;
    private int activeRoute;
    private FutureTask<Void> pending;

    public SearchController(Executor worker, IntSupplier route, Consumer<Boolean> loading, Consumer<Exception> report) {
        this.worker = worker;
        this.route = route;
        this.loading = loading;
        this.report = report;
    }

    public boolean current(long ticket) {
        return revision.get() == ticket;
    }

    public long invalidate() {
        long ticket = revision.incrementAndGet();
        if (SwingUtilities.isEventDispatchThread()) finish(ticket);
        else SwingUtilities.invokeLater(() -> finish(ticket));
        return ticket;
    }

    private void finish(long ticket) {
        if (current(ticket) && pending != null) {
            active = null;
            pending.cancel(true);
            pending = null;
            loading.accept(false);
        }
    }

    // 关联资源没有检索关键字，每次都替换旧请求，仍共用取消和结果归属检查。
    public <T> void submitRelated(Callable<T> request, Consumer<T> apply) {
        submit(null, request, apply);
    }

    // 只合并正在执行的同一查询，完成后允许显式刷新。
    public <T> void submit(SearchQuery query, Callable<T> request, Consumer<T> apply) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> submit(query, request, apply));
            return;
        }
        int origin = route.getAsInt();
        if (query != null && origin == activeRoute && query.equals(active)) return;
        long ticket = revision.incrementAndGet();
        boolean first = pending == null;
        if (pending != null) pending.cancel(true);
        active = query;
        activeRoute = origin;
        if (first) loading.accept(true);
        pending = new FutureTask<>(() -> {
            if (!current(ticket)) return;
            try {
                T result = request.call();
                publish(ticket, origin, () -> apply.accept(result));
            } catch (CancellationException cancelled) {
                SwingUtilities.invokeLater(() -> finish(ticket));
            } catch (Exception error) {
                publish(ticket, origin, () -> report.accept(error));
            }
        }, null);
        try {
            worker.execute(pending);
        } catch (RejectedExecutionException error) {
            finish(ticket);
            report.accept(error);
        }
    }

    private void publish(long ticket, int origin, Runnable result) {
        SwingUtilities.invokeLater(() -> {
            if (!current(ticket)) return;
            try {
                if (route.getAsInt() == origin) result.run();
            } catch (RuntimeException error) {
                report.accept(error);
            } finally {
                finish(ticket);
            }
        });
    }
}
