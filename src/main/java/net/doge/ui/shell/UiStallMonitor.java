package net.doge.ui.shell;

import net.doge.infra.log.LogUtil;

import java.awt.*;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.TimeUnit;

// 只保留一个待处理的界面事件，长时间未响应时从后台采集一次阻塞现场。
final class UiStallMonitor extends TimerTask {
    private final Timer timer = new Timer("ui-stall-monitor", true);
    private final Thread eventThread;
    private volatile boolean pending;
    private boolean reported;
    private long posted, lastTick;

    // 主窗口显示后在事件线程启动，避开启动阶段的字体和资源初始化。
    UiStallMonitor() {
        eventThread = Thread.currentThread();
        timer.schedule(this, 1000, 1000);
    }

    @Override
    public void run() {
        long now = System.nanoTime();
        if (!pending) {
            posted = now;
            reported = false;
            pending = true;
            EventQueue.invokeLater(() -> pending = false);
        } else if (now - lastTick > TimeUnit.SECONDS.toNanos(2)) {
            // 系统休眠或整个进程挂起不计入界面响应时间。
            posted = now;
        } else if (!reported && now - posted >= TimeUnit.SECONDS.toNanos(2)) {
            StackTraceElement[] stack = eventThread.getStackTrace();
            if (pending && stack.length > 0) {
                reported = true;
                IllegalStateException trace = new IllegalStateException(eventThread.getName() + " " + eventThread.getState());
                trace.setStackTrace(stack);
                LogUtil.error("界面事件已等待 " + TimeUnit.NANOSECONDS.toMillis(now - posted) + " ms，线程快照", trace);
            }
        }
        lastTick = now;
    }

    // 退出时停止采样，避免把正常的资源释放记录为卡顿。
    void stop() {
        timer.cancel();
    }
}
