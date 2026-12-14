package net.doge.ui.playback;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.catalog.search.SearchQuery;
import net.doge.infra.image.ImageUtil;
import net.doge.playback.PlaybackChecks.Clock;
import net.doge.playback.PlaybackController;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.catalog.SearchController;
import net.doge.ui.core.animation.CoverMotion;
import net.doge.ui.shell.Navigator;
import net.doge.ui.shell.TabIndex;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.label.CustomLabel;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static net.doge.infra.image.ScaleUtil.scale;

// 离屏检查布局断点、拖动提交、重复入队和音乐馆返回行为。
public final class PlaybackLayoutChecks {
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        List<String> results = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            layouts();
            coverHandoff();
            miniPlacement();
            progress();
            volumeButtons();
            queue();
            navigation(results);
        });
        timeTransition();
        SwingUtilities.invokeAndWait(() -> check(results.equals(Arrays.asList("true", "latest", "false")), results.toString()));
    }

    // 负坐标副屏、屏幕切换和工作区变化后，保持吸附边与相对位置。
    private static void miniPlacement() {
        int width = scale(460);
        Rectangle work = new Rectangle(-scale(1600), 0, scale(1600), scale(900));
        int x = -scale(1000);
        check(MiniPlacement.resizeEdge(1, width) == MiniPlacement.LEFT
                && MiniPlacement.resizeEdge(width - 1, width) == MiniPlacement.RIGHT
                && MiniPlacement.resizeEdge(width / 2, width) == MiniPlacement.FREE, "resize edges");
        check(MiniPlacement.resizeWidth(work, x, width, -scale(50), MiniPlacement.LEFT) == 510
                && MiniPlacement.resizeWidth(work, x, width, scale(50), MiniPlacement.RIGHT) == 510, "symmetric resize");
        check(MiniPlacement.resizeWidth(work, x, width, scale(600), MiniPlacement.LEFT) == 340
                && MiniPlacement.resizeWidth(work, x, width, scale(600), MiniPlacement.RIGHT) == 640, "resize limits");
        check(MiniPlacement.resizeWidth(work, work.x, width, -scale(80), MiniPlacement.LEFT) == 460, "screen boundary");
        Rectangle area = new Rectangle(-1920, 32, 1920, 1048);
        Rectangle window = new Rectangle(300, 900, 460, 84);
        for (int side = MiniPlacement.TOP; side <= MiniPlacement.RIGHT; side++) {
            window.setLocation(MiniPlacement.locate(area, window, side, 350));
            check(area.contains(window) && MiniPlacement.nearest(area, window) == side, "edge");
            check(Math.abs(MiniPlacement.fraction(area, window, side) - 350) <= 1, "fraction");
        }
        Rectangle smaller = new Rectangle(0, 0, 960, 600);
        window.setLocation(MiniPlacement.locate(smaller, window, MiniPlacement.FREE, 0));
        check(smaller.contains(window), "removed monitor");
        window.setLocation(200, 230);
        check(MiniPlacement.nearest(smaller, window) == MiniPlacement.FREE, "free movement");
    }

    // 模拟位移动画结束时，频谱已改变布局而后台仍保留上一尺寸的封面。
    private static void coverHandoff() {
        AlbumCoverLabel label = new AlbumCoverLabel();
        int edge = scale(224);
        label.setSize(edge, edge);
        for (int size : new int[]{scale(304), scale(168), edge}) {
            BufferedImage source = ImageUtil.createTransparentImage(size, size);
            Graphics2D g = source.createGraphics();
            g.setColor(Color.RED);
            g.fillRect(0, 0, size, size);
            g.dispose();
            label.setPreview(source);
            checkArtwork(label);
            label.setIcon(new ImageIcon(ImageUtil.borderShadow(ImageUtil.radius(source, CoverMotion.cornerArc(size)),
                    PlaybackSidebar.shadowInset(size))));
            label.setPreview(null);
            label.forceRebound();
            checkArtwork(label);
            label.forceCompress();
            checkArtwork(label);
        }
    }

    private static void checkArtwork(AlbumCoverLabel label) {
        BufferedImage frame = ImageUtil.createTransparentImage(label.getWidth(), label.getHeight());
        Graphics2D g = frame.createGraphics();
        label.paint(g);
        g.dispose();
        Rectangle art = label.artworkBounds();
        int mid = (int) art.getCenterY();
        check(frame.getRGB(art.x + 2, mid) == Color.RED.getRGB(), "cover too small");
        check((frame.getRGB(art.x - 2, mid) >>> 24) < 220, "cover too large");
        for (int x : new int[]{art.x, art.x + art.width - 1})
            for (int y : new int[]{art.y, art.y + art.height - 1})
                check((frame.getRGB(x, y) >>> 24) < 100, "clipped cover corner");
    }

    private static void layouts() {
        AlbumCoverLabel cover = new AlbumCoverLabel();
        JPanel status = new JPanel(), collect = new JPanel(), more = new JPanel();
        JPanel spectrum = new JPanel(), slot = new JPanel(), lyrics = new JPanel();
        status.setVisible(false);
        CustomLabel title = new CustomLabel(), artist = new CustomLabel(), album = new CustomLabel();
        PlaybackMetadata metadata = new PlaybackMetadata(title, artist, album);
        PlaybackSidebar sidebar = new PlaybackSidebar(cover, metadata, status, collect, more, spectrum, slot, () -> scale(146));
        sidebar.add(collect);
        sidebar.add(more);
        PlaybackPage page = new PlaybackPage(sidebar, lyrics);
        spectrum.setPreferredSize(new Dimension(240, scale(38)));
        for (int width : new int[]{640, 852, 900, 1100, 1440, 1960, 850}) {
            int height = scale(width < 1000 ? 620 : 900);
            page.setSize(scale(width), height);
            metadata.update("🎵 Chromatic 向着天边的那颗星星一直走 · 長い夜の終わりまで 2026", "A long artist name", "An album");
            page.doLayout();
            check(slot.getY() + slot.getHeight() <= height && cover.getY() >= 0, "vertical bounds");
            check(!status.getBounds().intersects(collect.getBounds()) && !artist.getBounds().intersects(album.getBounds()), "overlap");
            check(cover.getWidth() == cover.getHeight(), "square");
            if (width == 640 || width == 852) {
                check(lyrics.getParent().getY() >= more.getY() + more.getHeight(), "narrow header");
                check(lyrics.getParent().getY() + lyrics.getHeight() <= spectrum.getY(), "narrow controls");
            } else {
                for (boolean paused : new boolean[]{false, true, false}) {
                    if (paused) cover.forceCompress();
                    else cover.forceRebound();
                    page.doLayout();
                    Rectangle art = cover.artworkBounds();
                    art.translate(cover.getX(), cover.getY());
                    check(Math.abs(metadata.getX() - art.x) <= 1, "metadata left");
                    check(Math.abs(more.getX() + more.getWidth() - art.x - art.width) <= 1, "actions right");
                    check(Math.abs(spectrum.getX() - art.x) <= 1 && spectrum.getWidth() == art.width, "spectrum");
                    check(Math.abs(slot.getX() - art.x) <= 1 && slot.getWidth() == art.width, "playback bounds");
                }
                check(lyrics.getParent().getX() >= sidebar.getWidth() && lyrics.getWidth() <= scale(850), "columns");
                check(Math.abs(height - slot.getY() - slot.getHeight() - cover.getY()) <= 1, "center");
            }
            JPanel comments = new JPanel();
            Rectangle sidebarArea = sidebar.getBounds();
            page.openComments(comments);
            check(comments.getBounds().equals(new Rectangle(lyrics.getSize())) && !lyrics.isVisible(), "comment viewport");
            check(sidebar.getBounds().equals(sidebarArea), "comment sidebar");
            sidebar.setVisible(false);
            page.doLayout();
            check(!lyrics.isVisible() && comments.getParent().getWidth() > 0, "Folia comment panel");
            sidebar.setVisible(true);
            page.doLayout();
            check(comments.getParent() == lyrics.getParent(), "restore inline comments");
            page.closeComments(true);
            check(lyrics.isVisible() && comments.getParent() == null, "return to lyrics");
            check(metadata.getX() + metadata.getWidth() < collect.getX(), "metadata collides with actions");
            check(title.getHorizontalAlignment() == SwingConstants.LEADING && artist.getX() == 0, "left alignment");
            check(collect.getY() == more.getY() && collect.getX() < more.getX(), "action row");
            check(Math.abs(collect.getBounds().getCenterY() - metadata.getBounds().getCenterY()) <= 1, "center actions");
            status.setVisible(true);
            page.doLayout();
            check(Math.abs(more.getBounds().getCenterY() - metadata.getBounds().getCenterY()) <= 1, "status shifts actions");
            status.setVisible(false);
            int right = more.getX();
            metadata.update("A", "", "");
            page.doLayout();
            check(right == more.getX() && !artist.isVisible() && !album.isVisible(), "stable actions");
        }
        FontMetrics metrics = title.getFontMetrics(title.getFont());
        String family = "👩‍👩‍👧‍👧";
        String fitted = PlaybackMetadata.fit(family + " extra text", metrics, metrics.stringWidth(family + "..."), 1);
        check(fitted.equals(family + "..."), "split grapheme " + fitted);
    }

    // 进度条右端只在完全透明时切换内容，动画期间使用最新读数。
    private static void timeTransition() throws Exception {
        CompletableFuture<Float> changed = new CompletableFuture<>();
        CompletableFuture<Void> restored = new CompletableFuture<>();
        SwingUtilities.invokeAndWait(() -> {
            var host = new JPanel() {
                @Override
                public boolean isShowing() {
                    return true;
                }
            };
            var label = new PlaybackProgress.TimeLabel("03:00");
            host.add(label);
            host.addNotify();
            label.addPropertyChangeListener("text", e -> {
                if ("−01:29".equals(e.getNewValue())) changed.complete(label.getOpacity());
            });
            boolean reduced = ThemeManager.reduceMotion;
            ThemeManager.reduceMotion = true;
            label.display("−01:30", false);
            check("−01:30".equals(label.getText()) && label.getOpacity() == 1, "reduced time transition");
            label.display("03:00", true);
            ThemeManager.reduceMotion = reduced;
            label.display("−01:30", false);
            label.display("03:00", true);
            label.display("−01:29", false);
            check("03:00".equals(label.getText()), "no abrupt time change");
            Timer poll = new Timer(20, null);
            restored.whenComplete((result, failure) -> poll.stop());
            poll.addActionListener(e -> {
                if (!changed.isDone() || label.getOpacity() != 1) return;
                poll.stop();
                host.removeNotify();
                restored.complete(null);
            });
            poll.start();
        });
        try {
            check(changed.get(3, TimeUnit.SECONDS) == 0, "time change at minimum opacity");
            restored.get(3, TimeUnit.SECONDS);
        } finally {
            restored.cancel(false);
        }
    }

    // 音量面板高度超过按钮高度时，悬停遮罩仍为圆形。
    private static void volumeButtons() {
        CustomButton button = new CustomButton();
        JPanel slot = PlaybackActionsPanel.volumeButtonSlot(button);
        for (int height : new int[]{32, 40, 48}) {
            slot.setSize(scale(30), scale(height));
            slot.doLayout();
            check(button.getWidth() == scale(30) && button.getWidth() == button.getHeight()
                    && Math.abs(2 * button.getY() + button.getHeight() - slot.getHeight()) <= 1, "volume button bounds");
        }
    }

    private static void progress() {
        PlaybackController controller = new PlaybackController();
        Clock clock = new Clock();
        JSlider bar = new JSlider();
        JLabel left = new JLabel(), right = new JLabel();
        PlaybackProgress progress = new PlaybackProgress(bar, left, right, controller, () -> clock, clock::seek);
        progress.install();
        check(!bar.isEnabled() && right.getText().equals("--:--"), "unknown");
        PlaybackController.Binding binding = controller.bind(clock);
        progress.update(binding, 10, 180);
        bar.setValueIsAdjusting(true);
        bar.setValue(300000);
        bar.setValue(500000);
        progress.update(binding, 12, 180);
        check(clock.seeks == 0 && left.getText().equals("01:30"), "preview");
        bar.setValueIsAdjusting(false);
        check(clock.seeks == 1 && clock.sought == 90, "release once");
        progress.setShowTotal(false);
        check(right.getText().equals("−01:30"), "remaining");
        bar.setValueIsAdjusting(true);
        bar.setValue(750000);
        controller.bind(clock);
        bar.setValueIsAdjusting(false);
        check(clock.seeks == 1, "stale drag");
    }

    private static void queue() {
        DefaultListModel<MusicResource> source = new DefaultListModel<>(), model = new DefaultListModel<>();
        NetMusicInfo song = new NetMusicInfo();
        source.addElement(song);
        source.addElement(song);
        JList<MusicResource> queue = new JList<>(model), list = new JList<>(source);
        list.setSelectedIndex(1);
        QueueSelection selection = QueueSelection.select(queue, model, list, song, false, -1);
        check(selection.index == 1 && queue.getSelectedIndex() == 1, "duplicate position");
        QueueSelection.select(queue, model, queue, song, false, 1).removeMissing(model);
        check(model.size() == 1, "remove once");
    }

    private static void navigation(List<String> results) {
        JTabbedPane main = new JTabbedPane(), hall = new JTabbedPane();
        for (int i = 0; i < 6; i++) main.addTab("main", i == 3 ? hall : new JPanel());
        for (int i = 0; i < 7; i++) hall.addTab("category", new JPanel());
        Navigator nav = new Navigator(main, hall, hall);
        nav.select(TabIndex.NET_PLAYLIST);
        check(nav.update(false) == Navigator.Change.RESTORE, "open");
        nav.select(TabIndex.PERSONAL);
        nav.update(false);
        nav.select(TabIndex.NET_PLAYLIST);
        check(nav.update(false) == Navigator.Change.RESTORE && nav.update(true) == Navigator.Change.NONE, "return");
        nav.select(TabIndex.NET_ARTIST);
        check(nav.update(true) == Navigator.Change.SEARCH, "switch category");
        List<Runnable> tasks = new ArrayList<>();
        SearchController search = new SearchController(tasks::add, nav::current, active -> results.add(active.toString()),
                failure -> {
                    throw new AssertionError(failure);
                });
        search.submit(new SearchQuery("x", 1, 1, 50), () -> "stale", results::add);
        search.submit(new SearchQuery("x", 1, 1, 50), () -> "duplicate", results::add);
        check(tasks.size() == 1, "coalesced");
        tasks.get(0).run();
        search.submit(new SearchQuery("y", 1, 1, 50), () -> "latest", results::add);
        tasks.get(1).run();
        search.submitRelated(() -> "related", results::add);
        tasks.get(2).run();
        search.submit(new SearchQuery("y", 1, 2, 50, "a"), () -> "old cursor", results::add);
        search.submit(new SearchQuery("y", 1, 2, 50, "b"), () -> "latest", results::add);
        check(tasks.size() == 5, "cursor identity");
        tasks.get(3).run();
        tasks.get(4).run();
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
