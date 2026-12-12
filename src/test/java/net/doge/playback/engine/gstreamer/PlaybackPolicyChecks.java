package net.doge.playback.engine.gstreamer;

import net.doge.playback.engine.PlaybackPolicy;

import java.util.concurrent.TimeUnit;

import static net.doge.playback.engine.PlaybackPolicy.BufferAction.*;

// 不加载原生设备，检查缓冲、暂停意图、重试及设备恢复的边界。
public final class PlaybackPolicyChecks {
    public static void main(String[] args) {
        if (PlaybackPolicy.onBuffering(true, false, false, 90, true, false) != PAUSE
                || PlaybackPolicy.onBuffering(true, false, true, 100, true, false) != RESUME
                || PlaybackPolicy.onBuffering(true, false, true, 100, false, false) != STAY_PAUSED
                || PlaybackPolicy.onBuffering(true, false, true, 100, true, true) != STAY_PAUSED
                || PlaybackPolicy.onBuffering(true, true, false, 20, true, false) != NONE
                || PlaybackPolicy.onBuffering(true, false, true, 90, true, false) != NONE)
            throw new AssertionError("buffer transitions");
        if (PlaybackPolicy.nextAttempt(false, 0, 2) != 0 || PlaybackPolicy.nextAttempt(true, 0, 2) != 1
                || PlaybackPolicy.nextAttempt(true, 2, 2) != 0) throw new AssertionError("retry limit");
        if (PlaybackPolicy.fadeProgress(2, 4, true) != .75 || PlaybackPolicy.fadeProgress(2, 4, false) != .5
                || PlaybackPolicy.fadeProgress(7, 4, true) != 1) throw new AssertionError("fade envelope");

        OutputRecovery recovery = new OutputRecovery();
        if (!OutputRecovery.deviceLost("AUDCLNT_E_DEVICE_INVALIDATED") || !OutputRecovery.deviceLost("88890004")
                || OutputRecovery.deviceLost("network") || !recovery.begin(0) || !recovery.retrySelected()
                || !recovery.recent(1) || !recovery.begin(2) || !recovery.begin(3) || !recovery.useAutomatic()
                || recovery.begin(4)) throw new AssertionError("device recovery fallback");
        long later = TimeUnit.SECONDS.toNanos(5);
        if (recovery.recent(later) || !recovery.begin(later) || !recovery.retrySelected())
            throw new AssertionError("device recovery window");
    }
}
