package net.doge.util.core.async;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步工具类
 */
public class AsyncUtil {
    /**
     * 清空线程池阻塞队列
     *
     * @param executor
     */
    public static void clearBlockingQueue(ThreadPoolExecutor executor) {
        if (executor == null) return;
        BlockingQueue<Runnable> queue = executor.getQueue();
        List<Runnable> tasks = new ArrayList<>();
        queue.drainTo(tasks);
        // 延时队列只会取出到期任务，剩余任务也应取消，释放等待结果的线程。
        for (Runnable task : queue.toArray(new Runnable[0]))
            if (queue.remove(task)) tasks.add(task);
        for (Runnable task : tasks)
            if (task instanceof Future<?>) ((Future<?>) task).cancel(false);
    }
}
