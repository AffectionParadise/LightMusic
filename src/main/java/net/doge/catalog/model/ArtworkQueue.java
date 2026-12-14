package net.doge.catalog.model;

import net.doge.infra.http.RequestCancellation;
import net.doge.infra.log.LogUtil;

import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

// 查询期间先收集缩略图，只有页面接受查询结果后才占用下载线程。
public final class ArtworkQueue {
    private static final ScopedValue<Batch> CURRENT = ScopedValue.newInstance();
    private static final Map<Object, Job> byItem = new IdentityHashMap<>();
    private static final Batch independent = new Batch();

    // 将当前页传递到各个平台的请求线程，不影响独立 SDK 调用。
    public static Runnable inherit(Runnable request) {
        if (!CURRENT.isBound()) return request;
        var scope = ScopedValue.where(CURRENT, CURRENT.get());
        return () -> scope.run(request);
    }

    // 无实体的独立图片维持原有执行策略，页面内的图片也随查询取消。
    public static void submit(Executor executor, Runnable load) {
        if (CURRENT.isBound()) CURRENT.get().collect(executor, null, load);
        else executor.execute(load);
    }

    // 独立任务继续即时执行，页面任务只在本次查询的收集期登记。
    public static void submit(Executor executor, Object item, Runnable load) {
        if (CURRENT.isBound()) {
            CURRENT.get().collect(executor, item, load);
            return;
        }
        Job job = new Job(independent, item, load);
        synchronized (byItem) {
            independent.waiting.add(job);
            if (item != null) byItem.put(item, job);
        }
        try {
            executor.execute(() -> {
                Job next;
                synchronized (byItem) {
                    next = independent.take();
                }
                if (next != null) next.load.run();
            });
        } catch (RuntimeException e) {
            synchronized (byItem) {
                independent.waiting.remove(job);
                byItem.remove(item, job);
            }
            throw e;
        }
    }

    // 只移动尚未开始的同一实例，避免跨页同 ID 的对象互相抢占。
    public static void prioritize(Object item) {
        Batch batch;
        synchronized (byItem) {
            Job job = byItem.get(item);
            if (job == null) return;
            batch = job.owner;
            batch.waiting.addFirst(job);
            if (batch == independent) return;
            // 只保留最近一屏的下载需求，移出窗口的任务仍可在滚回来时再次激活。
            if (batch.waiting.size() > Batch.VISIBLE_LIMIT && batch.waiting.getLast().item != null)
                batch.waiting.removeLast();
        }
        batch.startWorkers();
    }

    public static final class Batch {
        // 为播放页、歌曲小图等独立任务留出线程，线程池队列中不堆积整页图片。
        private static final int PARALLELISM = 4;
        private static final int VISIBLE_LIMIT = 48;
        private final Set<Job> pending = new LinkedHashSet<>();
        private final LinkedHashSet<Job> waiting = new LinkedHashSet<>();
        private final Set<RequestCancellation> running = new HashSet<>();
        private final Runnable worker = this::drain;
        private Executor executor;
        private boolean active, sealed;
        private int workers;

        // 汇总请求结束后忽略迟到的平台回调。
        public <T> T query(Callable<T> request) throws Exception {
            try {
                return ScopedValue.where(CURRENT, this).call(request::call);
            } finally {
                synchronized (byItem) {
                    sealed = true;
                }
            }
        }

        private void collect(Executor executor, Object item, Runnable load) {
            synchronized (byItem) {
                if (sealed) return;
                this.executor = executor;
                pending.add(new Job(this, item, load));
            }
        }

        // 有资源标识的封面由列表首次绘制时按需激活，未进入视口的图片不占用网络。
        public void resume() {
            synchronized (byItem) {
                if (active || pending.isEmpty() && running.isEmpty()) return;
                active = true;
                for (Job job : pending) {
                    if (job.item == null) waiting.add(job);
                    else byItem.put(job.item, job);
                }
            }
            startWorkers();
        }

        // 同一批最多投递四个工作任务，不为每一张图片向线程池提交一个 Runnable。
        private void startWorkers() {
            int count;
            synchronized (byItem) {
                if (!active || waiting.isEmpty()) return;
                count = Math.min(PARALLELISM, waiting.size() + running.size()) - workers;
                if (count <= 0) return;
                workers += count;
            }
            for (int i = 0; i < count; i++) {
                try {
                    executor.execute(worker);
                } catch (RuntimeException error) {
                    synchronized (byItem) {
                        workers -= count - i;
                    }
                    pause();
                    throw error;
                }
            }
        }

        // 切页后立即撤下优先项、排队的工作和正在传输的网络请求。
        public void pause() {
            List<RequestCancellation> downloads;
            synchronized (byItem) {
                if (!active) return;
                active = false;
                for (Job job : pending) byItem.remove(job.item, job);
                if (executor instanceof ThreadPoolExecutor pool)
                    while (pool.remove(worker)) workers--;
                downloads = List.copyOf(running);
            }
            downloads.forEach(RequestCancellation::cancel);
        }

        private Job take() {
            if (waiting.isEmpty()) return null;
            Job job = waiting.removeFirst();
            pending.remove(job);
            byItem.remove(job.item, job);
            return job;
        }

        // 一次只取一张，下载和解码都在锁外完成。
        private void drain() {
            while (true) {
                Job job;
                RequestCancellation token = new RequestCancellation();
                synchronized (byItem) {
                    if (!active || (job = take()) == null) {
                        workers--;
                        return;
                    }
                    running.add(token);
                }
                try {
                    token.run(job.load);
                } catch (CancellationException cancelled) {
                    if (token.isCancelled()) {
                        synchronized (byItem) {
                            pending.add(job);
                            waiting.addFirst(job);
                            if (active && job.item != null) byItem.put(job.item, job);
                        }
                    }
                } catch (RuntimeException error) {
                    LogUtil.error("加载列表封面", error);
                } finally {
                    synchronized (byItem) {
                        running.remove(token);
                    }
                }
            }
        }
    }

    // 按任务身份排队，同一实体可能同时请求封面与头像。
    private static final class Job {
        final Batch owner;
        final Object item;
        final Runnable load;

        Job(Batch owner, Object item, Runnable load) {
            this.owner = owner;
            this.item = item;
            this.load = load;
        }
    }
}
