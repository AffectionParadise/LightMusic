package net.doge.ui.catalog;

import net.doge.catalog.model.ArtworkQueue;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.search.SearchQuery;
import net.doge.infra.http.TimeoutRuntimeException;

import javax.swing.*;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

// 同一控制器的请求共用列表加载提示。查询替换、返回和后台完成都通过同一序号决定结果归属。
public final class SearchController {
    private final Executor worker;
    private final IntSupplier route;
    private final Consumer<Boolean> loading;
    private final Consumer<Exception> report;
    private final AtomicLong revision = new AtomicLong();
    private SearchQuery active;
    private int activeRoute;
    private FutureTask<?> pending;
    private final int timeoutMillis;
    private Timer deadline;
    // 搜索分类各保留一页，推荐和榜单复用同一视图，只保留最后一次成功结果。
    private final Map<Integer, ArtworkQueue.Batch> artwork = new HashMap<>();
    private ArtworkQueue.Batch visibleArtwork;

    public SearchController(Executor worker, IntSupplier route, Consumer<Boolean> loading, Consumer<Exception> report) {
        this(worker, route, loading, report, 0);
    }

    // 搜索页的超时从排队开始，避免线程池拥堵时加载提示一直停留。
    public SearchController(Executor worker, IntSupplier route, Consumer<Boolean> loading,
                            Consumer<Exception> report, int timeoutMillis) {
        this.timeoutMillis = timeoutMillis;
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
        Runnable cancel = () -> {
            if (!current(ticket)) return;
            pauseArtwork();
            finish(ticket);
        };
        if (SwingUtilities.isEventDispatchThread()) cancel.run();
        else SwingUtilities.invokeLater(cancel);
        return ticket;
    }

    private void finish(long ticket) {
        if (current(ticket) && pending != null) {
            if (deadline != null) deadline.stop();
            deadline = null;
            active = null;
            pending.cancel(true);
            pending = null;
            loading.accept(false);
        }
    }

    // 查询失效时即使数据早已返回，也要停止其后续图片请求。
    void pauseArtwork() {
        if (visibleArtwork != null) visibleArtwork.pause();
        visibleArtwork = null;
    }

    // 返回缓存页时继续未完成的图片，不重复请求列表数据。
    public void resumeArtwork() {
        ArtworkQueue.Batch batch = artwork.get(route.getAsInt());
        if (batch == visibleArtwork) return;
        pauseArtwork();
        visibleArtwork = batch;
        if (batch != null) batch.resume();
    }

    // 平台合并过程中不启动图片下载，只有仍属于当前页的结果才能加入工作队列。
    public <T extends CommonResult<?>> void submitPage(SearchQuery query, Callable<T> request, Consumer<T> apply) {
        ArtworkQueue.Batch batch = new ArtworkQueue.Batch();
        submit(query, () -> batch.query(request), result -> {
            long ticket = revision.get();
            apply.accept(result);
            if (!current(ticket)) return;
            // 曲谱等独立页面在应用数据后才切换视图，按实际显示位置保存图片。
            if (query == null || query.page == 1 || !result.data.isEmpty()) artwork.put(route.getAsInt(), batch);
            resumeArtwork();
        });
    }

    // 右键关联查询先切换目标分类，再把未加载的封面交给实际展示列表的控制器。
    public <T extends CommonResult<?>> void submitTo(SearchController destination, Callable<T> request, Consumer<T> apply) {
        ArtworkQueue.Batch batch = new ArtworkQueue.Batch();
        submitRelated(() -> batch.query(request), result -> {
            apply.accept(result);
            destination.artwork.put(destination.route.getAsInt(), batch);
            destination.resumeArtwork();
        });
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
        pauseArtwork();
        boolean first = pending == null || origin != activeRoute;
        if (pending != null) {
            if (deadline != null) deadline.stop();
            pending.cancel(true);
            if (first) loading.accept(false);
        }
        active = query;
        activeRoute = origin;
        if (first) loading.accept(true);
        pending = new FutureTask<T>(request) {
            @Override
            protected void done() {
                if (!current(ticket)) return;
                SwingUtilities.invokeLater(() -> complete(ticket, origin, this, apply));
            }
        };
        if (timeoutMillis > 0) {
            deadline = new Timer(timeoutMillis, e -> {
                if (!current(ticket) || pending == null || pending.isDone()) return;
                invalidate();
                if (route.getAsInt() == origin) report.accept(new TimeoutRuntimeException("资源搜索超时"));
            });
            deadline.setRepeats(false);
            deadline.start();
        }
        try {
            worker.execute(pending);
        } catch (RejectedExecutionException error) {
            finish(ticket);
            report.accept(error);
        }
    }

    // 结果与加载状态按顺序交付，错误或取消也必须释放当前提示。
    private <T> void complete(long ticket, int origin, FutureTask<T> task, Consumer<T> apply) {
        if (!current(ticket) || task != pending) return;
        try {
            if (!task.isCancelled() && route.getAsInt() == origin) apply.accept(task.get());
        } catch (ExecutionException error) {
            Throwable cause = error.getCause();
            if (route.getAsInt() == origin) resumeArtwork();
            if (!(cause instanceof CancellationException))
                report.accept(cause instanceof Exception ? (Exception) cause : error);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException error) {
            report.accept(error);
        } finally {
            finish(ticket);
        }
    }
}
