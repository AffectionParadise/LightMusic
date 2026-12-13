package net.doge.catalog.model;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.concurrent.Executor;

// 缩略图共用原来的下载线程，优先处理当前视口里的资源。
public final class ArtworkQueue {
    private static final LinkedHashSet<Job> waiting = new LinkedHashSet<>();
    private static final ArrayDeque<Job> visible = new ArrayDeque<>();
    private static final int VISIBLE_LIMIT = 32;
    private static final Map<Object, Job> byItem = new IdentityHashMap<>();

    // 每次提交只占用一个执行名额，实际开始下载时再选择队首任务。
    public static void submit(Executor executor, Object item, Runnable load) {
        Job job = new Job(item, load);
        synchronized (waiting) {
            waiting.add(job);
            byItem.put(item, job);
        }
        try {
            executor.execute(ArtworkQueue::runNext);
        } catch (RuntimeException e) {
            synchronized (waiting) {
                waiting.remove(job);
                visible.remove(job);
                byItem.remove(item, job);
            }
            throw e;
        }
    }

    // 只移动尚未开始的同一实例，避免跨页同 ID 的对象互相抢占。
    public static void prioritize(Object item) {
        synchronized (waiting) {
            Job job = byItem.get(item);
            if (job == null) return;
            // 快速滚动时只扫描最近一屏，移出优先区的图片仍然按原顺序预取。
            visible.remove(job);
            visible.addFirst(job);
            if (visible.size() > VISIBLE_LIMIT) visible.removeLast();
        }
    }

    // 下载与解码始终在锁外运行。
    private static void runNext() {
        Job job;
        synchronized (waiting) {
            job = visible.isEmpty() ? waiting.iterator().next() : visible.removeFirst();
            waiting.remove(job);
            byItem.remove(job.item, job);
        }
        job.load.run();
    }

    private static final class Job {
        final Object item;
        final Runnable load;

        Job(Object item, Runnable load) {
            this.item = item;
            this.load = load;
        }
    }
}
