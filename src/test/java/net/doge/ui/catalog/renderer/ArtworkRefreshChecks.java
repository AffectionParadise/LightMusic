package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.ArtworkUpdates;
import net.doge.catalog.model.MediaInfo;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.image.ImageConstants;
import net.doge.library.metadata.MediaUtil;
import net.doge.library.model.AudioFile;
import net.doge.platform.SimplePath;
import net.doge.playback.MusicPlayer;
import net.doge.playback.PlaybackEnvironment;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.TrackCover;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.widget.list.CustomList;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

// 不依赖网络和真实窗口，记录封面到达后主动请求重绘的行。
public final class ArtworkRefreshChecks {
    private static final BufferedImage IMAGE = new BufferedImage(80, 80, BufferedImage.TYPE_INT_RGB);

    private static final class Rows extends CustomList<Object> {
        final BitSet dirty = new BitSet();

        Rows(Object... items) {
            DefaultListModel<Object> model = new DefaultListModel<>();
            for (Object item : items) model.addElement(item);
            setModel(model);
            setSize(920, 560);
        }

        @Override
        public void repaint(Rectangle rect) {
            if (dirty != null && rect != null && isShowing()) {
                int index = locationToIndex(rect.getLocation());
                if (index >= 0) dirty.set(index);
            }
            super.repaint(rect);
        }
    }

    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        localTrack();
        alternatingScales();
        String before = SimplePath.cachePath;
        File temp = Files.createTempDirectory("list-artwork").toFile();
        SimplePath.cachePath = temp.getPath();
        JPanel parent = new JPanel(null) {
            @Override
            public boolean isShowing() {
                return true;
            }
        };
        NetAlbumInfo album = new NetAlbumInfo();
        AtomicInteger legacy = new AtomicInteger();
        AtomicInteger batches = new AtomicInteger();
        album.setInvokeLater(legacy::incrementAndGet);
        CountDownLatch reading = new CountDownLatch(1), resume = new CountDownLatch(1);
        NetMusicInfo track = new NetMusicInfo() {
            @Override
            public boolean hasAlbumImage() {
                if (reading.getCount() == 0) return super.hasAlbumImage();
                reading.countDown();
                try {
                    if (!resume.await(5, TimeUnit.SECONDS)) throw new AssertionError("reader timed out");
                } catch (InterruptedException e) {
                    throw new AssertionError(e);
                }
                return false;
            }
        };
        track.setName("sample");
        track.setId("art");
        NetMusicInfo copy = track.copyForPlaybackUrl();
        TrackArtwork cache = new TrackArtwork();
        Rows[] lists = new Rows[2];
        try {
            missingCover();
            SwingUtilities.invokeAndWait(() -> {
                parent.setSize(920, 560);
                Rows cards = lists[0] = new Rows(album, new NetAlbumInfo(), album);
                cards.setHorizontalCardLayout();
                cards.setCellRenderer(new ItemRecommendListRenderer());
                Rows songs = lists[1] = new Rows(track, new NetMusicInfo(), copy);
                songs.setCellRenderer(new MusicListRenderer(null) {
                    @Override
                    public void artworkChanged(CustomList<?> list, Set<Object> items) {
                        batches.incrementAndGet();
                        cache.invalidate(list, items);
                    }
                });
                parent.add(cards);
                parent.add(songs);
                parent.addNotify();
                cards.dirty.clear();
                songs.dirty.clear();
                check(cache.get(songs, track) == null, "initial placeholder");
            });
            check(reading.await(5, TimeUnit.SECONDS), "background reader");
            SwingUtilities.invokeAndWait(() -> {
                album.setCoverImgThumb(IMAGE);
                track.cacheAlbumImage(IMAGE);
                for (int i = 0; i < 100; i++) ArtworkUpdates.publish(track);
            });
            SwingUtilities.invokeAndWait(() -> {
                check(legacy.get() == 1, "existing callback");
                check(batches.get() == 1, "one artwork batch");
                check(lists[0].dirty.equals(BitSet.valueOf(new long[]{5})), "card duplicates " + lists[0].dirty);
                check(lists[1].dirty.equals(BitSet.valueOf(new long[]{5})), "song duplicates " + lists[1].dirty);
                ((DefaultListModel<?>) lists[0].getModel()).clear();
                lists[0].dirty.clear();
                lists[1].dirty.clear();
                cache.get(lists[1], copy);
            });
            resume.countDown();
            album.setCoverImg(IMAGE);
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            boolean[] loaded = {false};
            while (!loaded[0] && System.nanoTime() < deadline) {
                SwingUtilities.invokeAndWait(() -> loaded[0] = cache.get(lists[1], track) != null);
                if (!loaded[0]) Thread.sleep(15);
            }
            check(loaded[0], "late miss replaced the new thumbnail");
            SwingUtilities.invokeAndWait(() -> {
                check(lists[0].dirty.isEmpty(), "old page was repainted");
                check(lists[1].dirty.equals(BitSet.valueOf(new long[]{5})), "decoded image repaint");
            });
        } finally {
            resume.countDown();
            SwingUtilities.invokeAndWait(parent::removeNotify);
            File directory = SimplePath.getImageCacheDirectory();
            SimplePath.cachePath = before;
            Files.deleteIfExists(new File(directory, track.toAlbumImageFileName()).toPath());
            Files.deleteIfExists(directory.toPath());
            Files.deleteIfExists(temp.toPath());
        }
    }

    // 交替模拟屏幕、底栏背景采样和跨屏绘制，已显示的所有行都不能退回占位图。
    private static void alternatingScales() throws Exception {
        var cache = new TrackArtwork();
        var rows = new Rows();
        var image = new BufferedImage(150, 150, BufferedImage.TYPE_INT_RGB);
        var tracks = new NetMusicInfo[12];
        for (int i = 0; i < tracks.length; i++) {
            tracks[i] = new NetMusicInfo();
            tracks[i].setId("dpi-" + i);
            tracks[i].setName("DPI " + i);
        }
        for (int edge : new int[]{40, 60, 80}) {
            boolean[] loaded = {false};
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (!loaded[0] && System.nanoTime() < deadline) {
                SwingUtilities.invokeAndWait(() -> {
                    loaded[0] = true;
                    for (var item : tracks) {
                        BufferedImage result = cache.get(rows, item, image, edge);
                        if (edge > 40) check(result != null, "DPI upgrade cleared a visible cover");
                        if (result == null || result.getWidth() != edge) loaded[0] = false;
                    }
                });
                if (!loaded[0]) Thread.sleep(10);
            }
            check(loaded[0], "DPI upgrade incomplete");
            SwingUtilities.invokeAndWait(() -> {
                for (int frame = 0; frame < 40; frame++)
                    for (var item : tracks) {
                        var before = cache.get(rows, item, image, edge);
                        check(cache.get(rows, item, null, 40) == before, "snapshot changed the cache");
                        check(cache.get(rows, item, image, edge) == before, "blinking thumbnail");
                    }
            });
        }
    }

    // 同一首无图歌曲，普通列表和播放队列使用类型图标，播放器单独显示蓝色封面。
    private static void missingCover() throws Exception {
        NetMusicInfo track = new NetMusicInfo();
        track.setId("no-art");
        track.setName("No cover");
        track.setArtist("Artist");
        track.setAlbumName("Album");
        track.cacheAlbumImage(ImageConstants.DEFAULT_IMG);
        check(!track.hasAlbumImage(), "placeholder cached as artwork");
        PlaybackEnvironment env = (PlaybackEnvironment) Proxy.newProxyInstance(PlaybackEnvironment.class.getClassLoader(),
                new Class<?>[]{PlaybackEnvironment.class}, (proxy, method, args) ->
                        "defaultArtwork".equals(method.getName()) ? ImageConstants.DEFAULT_IMG : null);
        MusicPlayer player = new MusicPlayer(env, null, Runnable::run);
        try {
            SwingUtilities.invokeAndWait(() -> {
                AtomicInteger calls = new AtomicInteger();
                MusicListRenderer renderer = new MusicListRenderer(player) {
                    @Override
                    protected void artwork(Graphics2D g, Rectangle box, BufferedImage image, String icon, boolean round, float zoom) {
                        check(image == null && "media.track".equals(icon), "placeholder leaked into list");
                        calls.incrementAndGet();
                        super.artwork(g, box, image, icon, round, zoom);
                    }
                };
                Rows list = new Rows(track);
                renderer.getListCellRendererComponent(list, track, 0, false, false);
                renderer.setSize(920, 68);
                Graphics2D canvas = new BufferedImage(920, 68, BufferedImage.TYPE_INT_ARGB).createGraphics();
                try {
                    renderer.paint(canvas);
                    player.load((AudioFile) null, track);
                    check(player.getMetaMusicInfo().getAlbumImage() == ImageConstants.DEFAULT_IMG, "playback fallback");
                    renderer.setFloatingQueue(true);
                    renderer.paint(canvas);
                    check(calls.get() == 2, "missing list cover area");
                } finally {
                    canvas.dispose();
                }
            });
        } finally {
            player.unload(false);
        }
        missingCoverTags(track);
    }

    // 验证空结果先于或晚于下载完成时都能写入文本，并保留音频原有封面。
    private static void missingCoverTags(NetMusicInfo track) throws Exception {
        AudioFile file = sample();
        ArrayDeque<Runnable> requests = new ArrayDeque<>();
        SdkTasks.configure(Runnable::run, requests::add);
        try {
            TrackCover.load(track, null);
            requests.remove().run();
            MediaUtil.writeAudioFileInfo(file.getPath(), track);
            MediaUtil.fillAudioFileInfo(file);
            check(track.getName().equals(file.getSongName()) && track.getArtist().equals(file.getArtist())
                    && track.getAlbumName().equals(file.getAlbum()), "text tags lost on empty response");
            check(MediaUtil.getAlbumImage(file) == null, "default image embedded");
            MediaInfo tags = new MediaInfo();
            tags.setTitle("Edited");
            tags.setAlbumImage(ImageConstants.DEFAULT_IMG);
            MediaUtil.writeAudioFileInfo(file, tags);
            check(MediaUtil.getAlbumImage(file) == null, "default image embedded by editor");
            tags.setAlbumImage(IMAGE);
            MediaUtil.writeAudioFileInfo(file, tags);
            TrackCover.load(track, "");
            MediaUtil.writeAudioFileInfo(file.getPath(), track);
            requests.remove().run();
            MediaUtil.fillAudioFileInfo(file);
            check(track.getName().equals(file.getSongName()), "pending request lost text tags");
            BufferedImage original = MediaUtil.getAlbumImage(file);
            check(original != null && original.getWidth() == IMAGE.getWidth(), "embedded artwork lost");
            MediaInfo before = MediaUtil.readTags(file, true);
            check(before != null && before.getAlbumImage() != null, "metadata snapshot");
            MediaInfo edited = MediaUtil.readTags(file, false);
            edited.setAlbumImage(before.getAlbumImage());
            edited.setTitle("Changed");
            edited.setLyrics("First line\nSecond line");
            check(MediaUtil.updateTags(file, before, edited), "save edited tags");
            MediaInfo saved = MediaUtil.readTags(file, true);
            check(saved.getAlbumImage() != null && "Changed".equals(saved.getTitle())
                    && saved.getLyrics().contains("Second line") && track.getArtist().equals(saved.getArtist()), "selective save");
            edited.setBpm("not a number");
            edited.setTitle("Rejected");
            check(!MediaUtil.updateTags(file, saved, edited)
                    && "Changed".equals(MediaUtil.readTags(file, false).getTitle()), "invalid tag committed");
            tags.setAlbumImage(null);
            MediaUtil.writeAudioFileInfo(file, tags);
            check(MediaUtil.getAlbumImage(file) == null, "explicit removal failed");
        } finally {
            SdkTasks.configure(ForkJoinPool.commonPool(), ForkJoinPool.commonPool());
            Files.deleteIfExists(file.toPath());
        }
    }

    // 创建一秒的空白 WAV，标签读写只操作测试文件。
    private static AudioFile sample() throws Exception {
        AudioFile file = new AudioFile(Files.createTempFile("local-cover", ".wav").toFile());
        AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
        try (AudioInputStream audio = new AudioInputStream(new ByteArrayInputStream(new byte[88200]), format, 44100)) {
            AudioSystem.write(audio, AudioFileFormat.Type.WAVE, file);
        }
        return file;
    }

    // 用内嵌封面的真实 WAV 文件验证后台读取、中心裁剪及播放前后缩略图复用。
    private static void localTrack() throws Exception {
        AudioFile file = sample();
        try {
            BufferedImage artwork = new BufferedImage(600, 300, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = artwork.createGraphics();
            g.setColor(Color.BLUE);
            g.fillRect(150, 0, 300, 300);
            g.dispose();
            MediaInfo tags = new MediaInfo();
            tags.setTitle("Test");
            tags.setAlbumImage(artwork);
            MediaUtil.writeAudioFileInfo(file, tags);
            TrackArtwork cache = new TrackArtwork();
            Rows[] rows = new Rows[1];
            SwingUtilities.invokeAndWait(() -> {
                rows[0] = new Rows(file);
                check(cache.get(rows[0], file) == null, "synchronous tag read");
            });
            BufferedImage[] thumb = new BufferedImage[1];
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            do {
                SwingUtilities.invokeAndWait(() -> thumb[0] = cache.get(rows[0], file));
                if (thumb[0] == null) Thread.sleep(20);
            } while (thumb[0] == null && System.nanoTime() < deadline);
            check(thumb[0] != null, "no local thumbnail");
            check(thumb[0].getWidth() == net.doge.infra.image.ScaleUtil.scale(40)
                    && thumb[0].getWidth() == thumb[0].getHeight(), "incorrect thumbnail size");
            check((thumb[0].getRGB(3, 3) & 255) > 220, "wrong crop");
            SwingUtilities.invokeAndWait(() -> check(cache.get(rows[0], file, artwork) == thumb[0], "playing uses original"));
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
