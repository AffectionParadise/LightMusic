package net.doge.infra.http;

import okhttp3.Call;

import java.util.concurrent.CancellationException;

// 将一次同步下载及其响应流绑定到可取消的任务，作用域结束后不影响线程池的下一个请求。
public final class RequestCancellation {
    private static final ScopedValue<RequestCancellation> CURRENT = ScopedValue.newInstance();
    private volatile Call call;
    private volatile boolean cancelled;

    // 只追踪当前工作线程在此操作内发出的请求。
    public void run(Runnable operation) {
        try {
            ScopedValue.where(CURRENT, this).run(operation);
        } finally {
            call = null;
        }
    }

    // 先发布请求再检查取消状态，覆盖切页与创建连接同时发生的情况。
    static void track(Call call) {
        if (!CURRENT.isBound()) return;
        RequestCancellation token = CURRENT.get();
        token.call = call;
        check();
    }

    // 下载或解码中止时不能把占位图作为最终结果写回资源。
    public static void check() {
        if (CURRENT.isBound() && CURRENT.get().cancelled) throw new CancellationException();
    }

    public boolean isCancelled() {
        return cancelled;
    }

    // 解除等待中的网络读写，包含已经返回响应头、仍在读取图片的连接。
    public void cancel() {
        cancelled = true;
        Call active = call;
        if (active != null) active.cancel();
    }
}
