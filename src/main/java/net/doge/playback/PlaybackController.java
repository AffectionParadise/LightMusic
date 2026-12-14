package net.doge.playback;

import net.doge.playback.engine.PlaybackClock;
import net.doge.playback.queue.PlayMode;
import net.doge.playback.queue.QueueOrder;

import java.util.function.LongSupplier;

// 共享传输命令、会话代次与定位确认。音频、歌词和时间条消费相同的媒体时钟。
public final class PlaybackController {
    public enum Command {LOAD, RESUME, PAUSE, REPLAY, STOP, NEXT, UNLOAD}

    public enum State {LOADING, PLAYING, PAUSED, STARTING}

    public final QueueOrder queue = new QueueOrder();
    private final LongSupplier now;
    private volatile Binding current;

    public PlaybackController() {
        this(System::nanoTime);
    }

    PlaybackController(LongSupplier now) {
        this.now = now;
    }

    public Command toggle(PlayerStatus status) {
        switch (status) {
            case EMPTY:
                return Command.LOAD;
            case STOPPED:
                return Command.REPLAY;
            case PLAYING:
                return Command.PAUSE;
            default:
                return Command.RESUME;
        }
    }

    public Command ended(PlayMode mode, int index, int count) {
        if (mode == PlayMode.DISABLED) return Command.STOP;
        if (mode == PlayMode.SINGLE) return Command.REPLAY;
        return mode.canAdvance(index, count) ? Command.NEXT : Command.UNLOAD;
    }

    // 无缝播放可能复用同一个原生会话，每首歌仍需独立的回调身份。
    public Binding bind(PlaybackClock clock) {
        Binding next = new Binding(clock);
        current = next;
        return next;
    }

    public Binding current() {
        return current;
    }

    public final class Binding {
        private final PlaybackClock clock;
        private double target = Double.NaN;
        private long deadline;

        private Binding(PlaybackClock clock) {
            this.clock = clock;
        }

        public boolean active(PlaybackClock actual) {
            return current == this && clock == actual;
        }

        // 已接收播放命令不等于已准备好，预滚和实际缓冲都结束才可移除加载提示。
        public boolean ready() {
            return clock.isPrepared() && !clock.isNetworkLoading();
        }

        public State state() {
            if (!clock.isPlayRequested()) return State.PAUSED;
            if (!ready()) return State.LOADING;
            return clock.isPlaying() ? State.PLAYING : State.STARTING;
        }

        public double duration() {
            return clock.getDurationSeconds();
        }

        public boolean canSeek() {
            double duration = clock.getDurationSeconds();
            return current == this && duration > 0 && Double.isFinite(duration) && clock.canSeek();
        }

        // 拖动过程中不调用此方法。释放后只发送一次定位，不改变引擎的播放意图和速度。
        public double seek(double seconds) {
            if (!canSeek() || !Double.isFinite(seconds)) return Double.NaN;
            target = Math.max(0, Math.min(clock.getDurationSeconds(), seconds));
            deadline = now.getAsLong() + 900_000_000L;
            clock.seek(target);
            return target;
        }

        // 原生 Seek 异步完成，暂时屏蔽排队的旧位置。失败时重新以引擎为准。
        public double position(double reported) {
            if (!Double.isNaN(target)) {
                if (Math.abs(reported - target) > .35 && now.getAsLong() < deadline) return target;
                target = Double.NaN;
            }
            return reported;
        }
    }
}
