package net.doge.playback;

import net.doge.lyrics.LyricTimeline;
import net.doge.lyrics.Statement;
import net.doge.playback.engine.PlaybackClock;
import net.doge.playback.queue.PlayMode;
import net.doge.playback.queue.QueueOrder;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static net.doge.playback.PlaybackController.Command.*;
import static net.doge.playback.PlaybackController.State.*;

// 用可控的媒体时钟复现旧会话回调和异步定位，无需音频设备。
public final class PlaybackChecks {
    public static final class Clock implements PlaybackClock {
        public boolean playing, requested, loading, seekable = true;
        public double duration = 180, sought;
        public int seeks;

        public double getPositionSeconds() {
            return sought;
        }

        public double getDurationSeconds() {
            return duration;
        }

        public boolean isPlaying() {
            return playing;
        }

        public boolean isPlayRequested() {
            return requested;
        }

        public boolean isNetworkLoading() {
            return loading;
        }

        public boolean canSeek() {
            return seekable;
        }

        public void seek(double value) {
            sought = value;
            seeks++;
        }
    }

    public static void main(String[] args) {
        AtomicLong now = new AtomicLong();
        PlaybackController controller = new PlaybackController(now::get);
        Clock clock = new Clock();
        PlaybackController.Binding first = controller.bind(clock);
        clock.loading = true;
        check(first.state() == PAUSED, "user pause");
        clock.requested = true;
        check(first.state() == LOADING, "buffering");
        clock.loading = false;
        check(first.state() == STARTING, "starting");
        clock.playing = true;
        check(first.state() == PLAYING, "playing");
        check(first.seek(190) == 180 && first.position(12) == 180, "pending seek");
        check(first.position(179.9) == 179.9, "confirmed");
        first.seek(-9);
        now.addAndGet(950_000_000L);
        check(first.position(3) == 3, "timeout");
        PlaybackController.Binding second = controller.bind(clock);
        check(!first.active(clock) && Double.isNaN(first.seek(40)) && clock.seeks == 2, "gapless reuse");
        check(second.active(clock) && !second.active(new Clock()), "session identity");
        clock.seekable = false;
        check(Double.isNaN(second.seek(40)), "live");
        clock.seekable = true;
        clock.duration = Double.NaN;
        check(!second.canSeek(), "unknown duration");
        check(controller.toggle(PlayerStatus.PAUSED) == RESUME && controller.toggle(PlayerStatus.PLAYING) == PAUSE, "toggle");
        check(controller.ended(PlayMode.DISABLED, 0, 3) == STOP, "stop");
        check(controller.ended(PlayMode.SINGLE, 0, 3) == REPLAY, "single");
        check(controller.ended(PlayMode.SEQUENCE, 2, 3) == UNLOAD, "end");
        check(controller.ended(PlayMode.LIST_CYCLE, 2, 3) == NEXT, "cycle");
        QueueOrder queue = controller.queue;
        check(queue.previous(0, 3) == 2 && queue.next(PlayMode.SEQUENCE, 2, 3, false) == 0, "manual");
        int current = 0;
        for (int i = 0; i < 200; i++) {
            int next = queue.next(PlayMode.SHUFFLE, current, 4, true);
            check(next != current && next == queue.next(PlayMode.SHUFFLE, current, 4, false), "preload");
            if (i % 7 != 0) queue.accept(next);
            current = next;
        }
        List<Statement> lyrics = Arrays.asList(new Statement(2, "A"), new Statement(5, "B"), new Statement(5, "C"));
        check(LyricTimeline.next(lyrics, 1, 0) == 0, "before first");
        check(LyricTimeline.next(lyrics, 4.49, .5) == 1 && LyricTimeline.next(lyrics, 4.5, .5) == 3, "offset");
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
