package net.doge.ui.playback;

import net.doge.catalog.search.SearchQuery;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.playback.PlaybackChecks.Clock;
import net.doge.playback.PlaybackController;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.catalog.SearchController;
import net.doge.ui.shell.Navigator;
import net.doge.ui.shell.TabIndex;
import net.doge.ui.widget.label.CustomLabel;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static net.doge.infra.image.ScaleUtil.scale;

// 离屏检查布局断点、拖动提交、重复入队和音乐馆返回行为。
public final class PlaybackLayoutChecks {
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        List<String> results = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            layouts();
            progress();
            queue();
            navigation(results);
        });
        SwingUtilities.invokeAndWait(() -> check(results.equals(Arrays.asList("true", "latest", "false")), results.toString()));
    }

    private static void layouts() {
        JPanel cover = new JPanel(), status = new JPanel(), collect = new JPanel(), more = new JPanel();
        JPanel spectrum = new JPanel(), slot = new JPanel(), lyrics = new JPanel();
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
                check(lyrics.getY() >= more.getY() + more.getHeight(), "narrow header");
                check(lyrics.getY() + lyrics.getHeight() <= spectrum.getY(), "narrow controls");
            } else {
                check(lyrics.getX() >= sidebar.getWidth() && lyrics.getWidth() <= scale(850), "columns");
                check(Math.abs(height - slot.getY() - slot.getHeight() - cover.getY()) <= 1, "center");
            }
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
