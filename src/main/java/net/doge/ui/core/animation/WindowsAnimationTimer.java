package net.doge.ui.core.animation;

import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.win32.StdCallLibrary;
import net.doge.util.core.log.LogUtil;

import java.awt.*;
import java.awt.event.HierarchyEvent;

/**
 * 在窗口显示期间请求 Windows 高精度计时，供 Swing 动画使用
 */
public final class WindowsAnimationTimer implements AutoCloseable {
    private static final int PERIOD_MS = 1;

    private final Frame window;
    private boolean requested;
    private boolean closed;

    public WindowsAnimationTimer(Frame window) {
        this.window = window;
        if (!Platform.isWindows()) return;
        window.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) update();
        });
        window.addWindowStateListener(e -> update());
        update();
    }

    // 暂停播放仍有界面动画，计时精度随窗口显示和最小化状态切换
    private synchronized void update() {
        if (closed) return;
        setRequested(window.isShowing() && (window.getExtendedState() & Frame.ICONIFIED) == 0);
    }

    // 只在状态改变时调用原生接口，确保每次成功申请都有对应的释放
    private void setRequested(boolean enable) {
        if (requested == enable) return;
        try {
            Winmm timer = Winmm.INSTANCE;
            int result = enable ? timer.timeBeginPeriod(PERIOD_MS) : timer.timeEndPeriod(PERIOD_MS);
            if (result != 0) throw new IllegalStateException("Windows multimedia timer error " + result);
            requested = enable;
        } catch (RuntimeException | LinkageError failure) {
            closed = true;
            LogUtil.error("更新 Windows 动画定时器精度失败", failure);
        }
    }

    @Override
    public synchronized void close() {
        closed = true;
        setRequested(false);
    }

    private interface Winmm extends StdCallLibrary {
        Winmm INSTANCE = Native.load("winmm", Winmm.class);

        int timeBeginPeriod(int period);

        int timeEndPeriod(int period);
    }
}
