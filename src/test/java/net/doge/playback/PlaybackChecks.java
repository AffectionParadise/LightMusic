package net.doge.playback;

import net.doge.catalog.model.ArtworkUpdates;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.library.model.AudioFile;
import net.doge.lyrics.LyricTimeline;
import net.doge.lyrics.Statement;
import net.doge.playback.engine.AudioOutputSettings;
import net.doge.playback.engine.PlaybackClock;
import net.doge.playback.engine.gstreamer.GstMediaSession;
import net.doge.playback.queue.PlayMode;
import net.doge.playback.queue.QueueOrder;

import java.awt.image.BufferedImage;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static net.doge.playback.PlaybackController.Command.*;
import static net.doge.playback.PlaybackController.State.*;

// 用可控的媒体时钟复现旧会话回调和异步定位，无需音频设备。
public final class PlaybackChecks {
    public static final class Clock implements PlaybackClock {
        public boolean playing, requested, loading, prepared = true, seekable = true;
        public double duration = 180, sought;
        public int seeks;

        public double getPositionSeconds() {
            return sought;
        }

        public double getDurationSeconds() {
            return duration;
        }

        public boolean isPrepared() {
            return prepared;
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

    // 模拟无图、迟到的封面和切歌交错，确保旧请求不会写入下一首。
    private static void artwork() {
        BufferedImage fallback = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        PlaybackEnvironment env = (PlaybackEnvironment) Proxy.newProxyInstance(PlaybackChecks.class.getClassLoader(),
                new Class<?>[]{PlaybackEnvironment.class}, (proxy, method, args) ->
                        "defaultArtwork".equals(method.getName()) ? fallback : null);
        ArrayDeque<Runnable> tasks = new ArrayDeque<>();
        IllegalStateException unavailable = new IllegalStateException("unavailable source");
        MusicPlayer player = new MusicPlayer(env, null, tasks::add) {
            @Override
            public GstMediaSession createSession(AudioFile file, NetMusicInfo info, AudioOutputSettings output,
                                                 boolean adaptive, boolean skipCache) {
                throw unavailable;
            }
        };
        class Track extends NetMusicInfo {
            BufferedImage image;

            public boolean hasAlbumImage() {
                return image != null;
            }

            public BufferedImage getAlbumImage() {
                return image;
            }
        }
        Track first = new Track(), next = new Track();
        first.setName("Previous");
        first.setArtist("Previous artist");
        first.setDuration(180);
        next.setName("Unavailable");
        next.setArtist("Next artist");
        player.load((AudioFile) null, first);
        tasks.remove().run();
        check(player.getMetaMusicInfo().getAlbumImage() == fallback, "missing network artwork");
        first.image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        ArtworkUpdates.publish(first);
        tasks.remove().run();
        check(player.getMetaMusicInfo().getAlbumImage() == first.image, "late network artwork");
        player.load((AudioFile) null, first);
        player.load((AudioFile) null, next);
        // 下一首请求详情前就可能失败，不能等到有 URL 才交接歌曲卡片。
        check(player.getMusicInfo() == next && "Unavailable".equals(player.getMetaMusicInfo().getName())
                && "Next artist".equals(player.getMetaMusicInfo().getArtist())
                && player.getMetaMusicInfo().getDuration() == 0, "handoff before network response");
        try {
            player.initSession();
            throw new AssertionError("expected playback failure");
        } catch (IllegalStateException expected) {
            check(expected == unavailable && player.getSession() == null && player.getMusicInfo() == next
                    && player.getMetaMusicInfo().getAlbumImage() == null, "failed session restored previous card");
        }
        check(!player.refreshNetworkMetadata(first) && "Unavailable".equals(player.getMetaMusicInfo().getName()),
                "stale network details");
        var old = new TrackLoad();
        NetMusicInfo slow = next.copyForPlayback();
        slow.setPlayUrl("file:/old");
        old.cancel();
        NetMusicInfo current = next.copyForPlayback();
        current.setPlayUrl("file:/new");
        check(player.applyPlaybackUrl(next, current, () -> true), "active source");
        check(!player.applyPlaybackUrl(next, slow, old::isActive) && "file:/new".equals(next.getPlayUrl()),
                "late source overwrote new selection");
        next.setAlbumName("New album");
        next.setDuration(123);
        check(player.refreshNetworkMetadata(next) && "New album".equals(player.getMetaMusicInfo().getAlbumName())
                && player.getMetaMusicInfo().getDuration() == 123, "late metadata");
        tasks.removeLast().run();
        tasks.remove().run();
        check(player.getMetaMusicInfo().getAlbumImage() == fallback, "stale network artwork");
        player.unload(false);
        ArtworkUpdates.publish(next);
        check(tasks.isEmpty(), "unsubscribed artwork");
    }

    // 模拟设备枚举缓慢，确认暂停与卸载无需等待管线创建。
    private static void slowDevice() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        PlaybackEnvironment env = (PlaybackEnvironment) Proxy.newProxyInstance(PlaybackChecks.class.getClassLoader(),
                new Class<?>[]{PlaybackEnvironment.class}, (proxy, method, args) -> null);
        MusicPlayer player = new MusicPlayer(env, null, task -> {
        }) {
            @Override
            public GstMediaSession createSession(AudioFile file, NetMusicInfo info, AudioOutputSettings output,
                                                 boolean adaptive, boolean skipCache) {
                started.countDown();
                try {
                    check(release.await(5, TimeUnit.SECONDS), "device timeout");
                } catch (InterruptedException interrupted) {
                    throw new AssertionError(interrupted);
                }
                throw new IllegalStateException("simulated device error");
            }
        };
        player.load((AudioFile) null, new NetMusicInfo());
        FutureTask<Boolean> load = new FutureTask<>(() -> {
            try {
                player.initSession();
                return false;
            } catch (IllegalStateException expected) {
                return "simulated device error".equals(expected.getMessage());
            }
        });
        new Thread(load).start();
        try {
            check(started.await(2, TimeUnit.SECONDS), "device initialization");
            FutureTask<Void> controls = new FutureTask<>(() -> {
                player.pause();
                player.unload(false);
                return null;
            });
            new Thread(controls).start();
            controls.get(1, TimeUnit.SECONDS);
        } finally {
            release.countDown();
        }
        check(load.get(2, TimeUnit.SECONDS) && player.isEmpty(), "late device failure");
    }

    public static void main(String[] args) throws Exception {
        artwork();
        slowDevice();
        AtomicLong now = new AtomicLong();
        PlaybackController controller = new PlaybackController(now::get);
        Clock clock = new Clock();
        PlaybackController.Binding first = controller.bind(clock);
        clock.loading = true;
        check(first.state() == PAUSED, "user pause");
        clock.requested = true;
        check(!first.ready() && first.state() == LOADING, "buffering");
        clock.loading = false;
        clock.prepared = false;
        check(!first.ready() && first.state() == LOADING, "preroll");
        clock.prepared = true;
        check(first.ready() && first.state() == STARTING, "clear loading before first audio frame");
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
        queue.prioritize(2, 8, 2);
        check(queue.next(PlayMode.SHUFFLE, 2, 8, true) == 3, "priority peek");
        queue.accept(3);
        check(queue.next(PlayMode.SHUFFLE, 3, 8, false) == 4, "priority order");
        for (PlayMode mode : PlayMode.values())
            check(PlayMode.fromCode(mode.getCode()) == mode, "saved mode");
        for (int n = 2; n <= 12; n++) {
            queue.clear();
            int playing = n / 2;
            for (int cycle = 0; cycle < 8; cycle++) {
                boolean[] heard = new boolean[n];
                for (int i = 0; i < n; i++) {
                    check(!heard[playing], "shuffle repeated within a round");
                    heard[playing] = true;
                    int ahead = queue.next(PlayMode.SHUFFLE, playing, n, true);
                    check(ahead != playing, "repeated at round boundary");
                    queue.accept(ahead);
                    check(queue.previous(PlayMode.SHUFFLE, ahead, n) == playing, "actual previous song");
                    queue.accept(playing);
                    check(queue.next(PlayMode.SHUFFLE, playing, n, false) == ahead, "forward history");
                    queue.accept(ahead);
                    playing = ahead;
                }
            }
            int planned = queue.next(PlayMode.SHUFFLE, playing, n, true);
            int end = n - 1;
            queue.reorder(index -> end - index);
            check(queue.next(PlayMode.SHUFFLE, end - playing, n, false) == end - planned, "reorder");
        }
        queue.clear();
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
