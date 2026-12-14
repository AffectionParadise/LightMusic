package net.doge.ui.catalog;

import net.doge.catalog.model.ArtworkQueue;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.search.MusicSearchType;
import net.doge.catalog.search.SearchQuery;
import net.doge.catalog.search.SearchQueries;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.source.SourceSupported;
import net.doge.infra.http.TimeoutRuntimeException;
import net.doge.sdk.util.SdkUtil;

import javax.swing.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

// 使用可控执行顺序验证图片优先级、搜索终态和跨页回调。
public final class SearchLifecycleChecks {
    public static void main(String[] args) throws Exception {
        for (int source : SourceSupported.NET_MUSIC_SEARCH) {
            boolean all = source == NetResourceSource.ALL;
            boolean programOnly = source == NetResourceSource.XM || source == NetResourceSource.ME;
            check(MusicSearchType.supports(source, MusicSearchType.NORMAL) == !programOnly, "normal " + source);
            check(MusicSearchType.supports(source, MusicSearchType.PROGRAM)
                    == (all || programOnly || source == NetResourceSource.NC), "program " + source);
            check(MusicSearchType.supportsTag(source) == (all || source == NetResourceSource.ME), "tag " + source);
            check(MusicSearchType.supports(source, MusicSearchType.LYRIC) == (all || source == NetResourceSource.NC
                    || source == NetResourceSource.KG || source == NetResourceSource.QQ || source == NetResourceSource.MG),
                    "lyric " + source);
        }
        artwork();
        search();
        keywords();
        restore();
    }

    // 同词手动刷新也要拒绝先发后到的旧响应，热搜连按只请求一次。
    private static void keywords() throws Exception {
        CountDownLatch first = new CountDownLatch(1), release = new CountDownLatch(1);
        CountDownLatch rendered = new CountDownLatch(2);
        AtomicInteger suggestions = new AtomicInteger(), hot = new AtomicInteger();
        List<String> results = new ArrayList<>();
        SearchQueries service = (SearchQueries) java.lang.reflect.Proxy.newProxyInstance(
                SearchQueries.class.getClassLoader(), new Class<?>[]{SearchQueries.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getHotSearch")) {
                        hot.incrementAndGet();
                        return Set.of("hot");
                    }
                    if (suggestions.incrementAndGet() == 1) {
                        first.countDown();
                        release.await(4, TimeUnit.SECONDS);
                        return Set.of("old");
                    }
                    return Set.of("new");
                });
        try (var executor = Executors.newFixedThreadPool(2)) {
            java.util.function.Consumer<Set<String>> accept = items -> {
                check(SwingUtilities.isEventDispatchThread(), "keyword result outside EDT");
                results.addAll(items);
                rendered.countDown();
            };
            KeywordRequests requests = new KeywordRequests(service, executor, () -> "same", accept, accept,
                    failure -> { throw failure; });
            SwingUtilities.invokeAndWait(requests::refreshSuggestions);
            check(first.await(3, TimeUnit.SECONDS), "first request did not start");
            SwingUtilities.invokeAndWait(() -> {
                requests.refreshSuggestions();
                requests.refreshPopular();
                requests.refreshPopular();
            });
            check(rendered.await(3, TimeUnit.SECONDS), "missing keyword results");
            release.countDown();
        } finally {
            release.countDown();
        }
        SwingUtilities.invokeAndWait(() -> check(results.size() == 2 && results.contains("new")
                && results.contains("hot") && hot.get() == 1, "stale keyword callback " + results));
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

    // 回切复用的是成功展示的同一组条件，手动刷新和其他分类不能被去重。
    private static void restore() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        SearchController controller = new SearchController(Runnable::run, () -> 1, busy -> {
        }, ex -> {
            throw new AssertionError(ex);
        });
        MusicHallPage hall = new MusicHallPage(controller, null, null, null, null);
        DefaultListModel<String> songs = new DefaultListModel<>(), playlists = new DefaultListModel<>();
        SearchQuery page = new SearchQuery("test", 1, 3, 50, "cursor");
        SearchQuery first = new SearchQuery("test", 1, 1, 50);
        Runnable submit = () -> hall.search(songs, page, () -> {
            calls.incrementAndGet();
            return new CommonResult<>(Collections.singletonList("track"), 150);
        }, result -> songs.addElement(result.data.get(0)));
        SwingUtilities.invokeAndWait(submit);
        SwingUtilities.invokeAndWait(() -> {
            check(hall.canRestore(songs, first), "return to page three");
            check(!hall.canRestore(playlists, first), "separate categories");
            check(!hall.canRestore(songs, new SearchQuery("other", 1, 1, 50)), "keyword");
            check(!hall.canRestore(songs, new SearchQuery("test", 2, 1, 50)), "source");
            check(!hall.canRestore(songs, new SearchQuery("test", 1, 1, 50, MusicSearchType.NORMAL, null, true)), "playlist ID");
            check(!hall.canRestore(songs, new SearchQuery("test", 1, 1, 50, MusicSearchType.PROGRAM, "tag", false)), "type");
            submit.run();
        });
        SwingUtilities.invokeAndWait(() -> {
            check(calls.get() == 2, "manual refresh");
            songs.clear();
            check(!hall.canRestore(songs, first), "cleared results");
        });
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
