package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.MediaInfo;
import net.doge.library.metadata.MediaUtil;
import net.doge.library.model.AudioFile;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.platform.SimplePath;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.widget.list.CustomList;

import javax.swing.*;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.BitSet;
import java.util.concurrent.CountDownLatch;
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
            SwingUtilities.invokeAndWait(() -> {
                parent.setSize(920, 560);
                Rows cards = lists[0] = new Rows(album, new NetAlbumInfo(), album);
                cards.setHorizontalCardLayout();
                cards.setCellRenderer(new ItemRecommendListRenderer());
                Rows songs = lists[1] = new Rows(track, new NetMusicInfo(), copy);
                songs.setCellRenderer(new MusicListRenderer(null) {
                    @Override
                    public void artworkChanged(CustomList<?> list, Object item) {
                        if (item instanceof NetMusicInfo) cache.invalidate(list, (NetMusicInfo) item);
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
            album.setCoverImgThumb(IMAGE);
            track.cacheAlbumImage(IMAGE);
            SwingUtilities.invokeAndWait(() -> {
                check(legacy.get() == 1, "existing callback");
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

    // 用内嵌封面的真实 WAV 文件验证后台读取、中心裁剪及播放前后缩略图复用。
    private static void localTrack() throws Exception {
        AudioFile file = new AudioFile(Files.createTempFile("local-cover", ".wav").toFile());
        try {
            AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
            try (AudioInputStream audio = new AudioInputStream(new ByteArrayInputStream(new byte[88200]), format, 44100)) {
                AudioSystem.write(audio, AudioFileFormat.Type.WAVE, file);
            }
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
