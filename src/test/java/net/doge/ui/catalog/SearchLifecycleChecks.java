package net.doge.ui.catalog;

import net.doge.catalog.model.ArtworkQueue;
import net.doge.catalog.search.SearchQuery;
import net.doge.infra.http.TimeoutRuntimeException;
import net.doge.sdk.util.SdkUtil;

import javax.swing.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

// 使用可控执行顺序验证图片优先级、搜索终态和跨页回调。
public final class SearchLifecycleChecks {
    public static void main(String[] args) throws Exception {
        artwork();
        search();
    }

    // 可见项应越过旧页的预取任务，同 ID 不同实例仍分别只解码一次。
    private static void artwork() {
        List<Runnable> work = new ArrayList<>();
        List<Integer> order = new ArrayList<>();
        String a = new String("same"), b = new String("same");
        ArtworkQueue.submit(work::add, a, () -> order.add(1));
        ArtworkQueue.submit(work::add, new Object(), () -> order.add(2));
        ArtworkQueue.submit(work::add, b, () -> order.add(3));
        ArtworkQueue.prioritize(a);
        ArtworkQueue.prioritize(b);
        ArtworkQueue.prioritize(b);
        work.forEach(Runnable::run);
        check(order.equals(Arrays.asList(3, 1, 2)), "visible order " + order);
        String url = "https://example.org/cover";
        check(url.equals(SdkUtil.artworkUrl(url)) && url.equals(SdkUtil.artworkUrl("//example.org/cover")), "scheme");
    }

    // 模拟排队超时、任务被拒绝、运行时错误以及快速换分类后重复搜索。
    private static void search() throws Exception {
        List<Runnable> work = new ArrayList<>();
        AtomicInteger busy = new AtomicInteger(), result = new AtomicInteger(), errors = new AtomicInteger();
        CountDownLatch expiry = new CountDownLatch(1);
        SearchQuery q = new SearchQuery("test", 0, 1, 50);
        SearchController requests = new SearchController(work::add, () -> 1,
                active -> busy.addAndGet(active ? 1 : -1), ex -> {
            errors.incrementAndGet();
            if (ex instanceof TimeoutRuntimeException) expiry.countDown();
        }, 250);
        SwingUtilities.invokeAndWait(() -> requests.submit(q, () -> 1, result::set));
        check(expiry.await(3, TimeUnit.SECONDS) && busy.get() == 0, "timeout");
        SwingUtilities.invokeAndWait(() -> {
            requests.submit(q, () -> 2, result::set);
            requests.submit(q, () -> 3, result::set);
            check(work.size() == 2, "duplicate");
            requests.invalidate();
            requests.submit(q, () -> 4, result::set);
            work.forEach(Runnable::run);
        });
        SwingUtilities.invokeAndWait(() -> {
            check(result.get() == 4 && busy.get() == 0, "stale response");
            requests.submit(q, () -> 6, result::set);
            ((Future<?>) work.get(work.size() - 1)).cancel(true);
        });
        SwingUtilities.invokeAndWait(() -> {
            check(busy.get() == 0 && result.get() == 4, "external cancellation");
            requests.submit(q, () -> {
                throw new LinkageError("test");
            }, result::set);
            work.get(work.size() - 1).run();
            new SearchController(task -> {
                throw new RejectedExecutionException();
            }, () -> 1,
                    active -> busy.addAndGet(active ? 1 : -1), ex -> errors.incrementAndGet())
                    .submit(q, () -> 5, result::set);
        });
        SwingUtilities.invokeAndWait(() -> check(errors.get() == 3 && busy.get() == 0 && result.get() == 4, "terminal state"));
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
