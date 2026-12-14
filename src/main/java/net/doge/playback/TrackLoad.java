package net.doge.playback;

import java.util.HashSet;
import java.util.Set;

// 每次选曲拥有独立的加载任务。上一首即便还在等待网络或原生调用，也不会占用下一首的执行线程。
public final class TrackLoad {
    private final Set<Thread> tasks = new HashSet<>();
    private volatile boolean cancelled;

    // 主音源、歌词和重连共用取消边界，注册和取消互斥，避免切歌瞬间漏掉子任务。
    public synchronized void start(Runnable action) {
        if (cancelled) return;
        Thread task = Thread.ofVirtual().name("LightMusic track load").unstarted(() -> {
            try {
                if (!cancelled) action.run();
            } finally {
                synchronized (this) {
                    tasks.remove(Thread.currentThread());
                }
            }
        });
        tasks.add(task);
        task.start();
    }

    // 先使结果失效，再中断等待中的任务，不在事件线程等待任务退出。
    public void cancel() {
        Thread[] pending;
        synchronized (this) {
            cancelled = true;
            pending = tasks.toArray(Thread[]::new);
            tasks.clear();
        }
        for (Thread thread : pending) thread.interrupt();
    }

    // 不响应中断的第三方调用返回后仍需检查请求是否有效。
    public boolean isActive() {
        return !cancelled;
    }
}
