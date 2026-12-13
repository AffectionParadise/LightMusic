package net.doge.ui.shell;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.source.SourceSupported;
import net.doge.config.BehaviorConfig;
import net.doge.config.BehaviorConfig.QueueMode;
import net.doge.config.SearchHistoryConfig;
import net.doge.download.DownloadNaming;
import net.doge.library.SortMethod;
import net.doge.library.SortOrder;
import net.doge.library.TrackScanner;
import net.doge.library.model.AudioFile;
import net.doge.platform.SimplePath;
import net.doge.playback.cache.PlaybackCache;
import net.doge.ui.library.ModelList;
import net.doge.ui.playback.QueueSelection;

import javax.swing.*;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import java.awt.*;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;

// 离屏验证行为偏好与旧配置兼容性，无需启动主窗口或连接在线服务。
public final class BehaviorChecks {
    public static void main(String[] args) throws Exception {
        config();
        preferences();
        cache();
        naming();
        scan();
        SwingUtilities.invokeAndWait(BehaviorChecks::queue);
        SwingUtilities.invokeAndWait(BehaviorChecks::batch);
        System.out.println("Behavior checks passed");
    }

    private static void require(boolean ok, String feature) {
        if (!ok) throw new AssertionError(feature);
    }

    private static void config() {
        JSONObject data = JSONObject.of("windowSize", 3, "miniPin", false);
        BehaviorConfig prefs = BehaviorConfig.read(data);
        require(prefs.startup == BehaviorConfig.Startup.MAIN && !prefs.rememberWindow
                && prefs.doubleClick == QueueMode.SOURCE && prefs.skipFailed && prefs.skipLimit == 3
                && !prefs.recursive && prefs.suggestions && prefs.naming == DownloadNaming.DEFAULT, "old defaults");
        prefs.startup = BehaviorConfig.Startup.TRAY;
        prefs.rememberWindow = prefs.maximized = prefs.recursive = true;
        prefs.screen = "second";
        prefs.centerX = 720;
        prefs.centerY = 500;
        prefs.skipLimit = 8;
        prefs.skipFailed = prefs.suggestions = false;
        prefs.doubleClick = QueueMode.APPEND;
        prefs.naming = DownloadNaming.from("{id} {title}");
        prefs.write(data);
        require(!data.getBooleanValue("miniPin") && data.getIntValue("windowSize") == 3, "legacy keys");
        BehaviorConfig restored = BehaviorConfig.read(JSONObject.parseObject(data.toJSONString()));
        require(restored.startup == prefs.startup && restored.screen.equals("second") && restored.maximized
                && restored.recursive && !restored.suggestions && !restored.skipFailed && restored.skipLimit == 8
                && restored.doubleClick == QueueMode.APPEND && restored.naming.template.equals(prefs.naming.template), "round trip");
        Rectangle left = new Rectangle(-1920, -50, 1920, 1040);
        Point center = WindowSize.savedCenter(left, restored.centerX, restored.centerY);
        require(new Point(-1200, 450).equals(center) && left.contains(WindowSize.bounds(0, left, center)), "secondary");
        require(WindowSize.savedCenter(left, Integer.MAX_VALUE, 50) == null, "screen resized");
        prefs.customTemplate = prefs.naming.template;
        prefs.naming = DownloadNaming.DEFAULT;
        prefs.write(data);
        require(BehaviorConfig.read(data).customTemplate.equals("{id} {title}"), "retain custom template under preset");
        data.getJSONObject("behavior").remove("customTemplate");
        data.getJSONObject("behavior").put("downloadTemplate", "{artist} {title}");
        require(BehaviorConfig.read(data).customTemplate.equals("{artist} {title}"), "legacy custom template");
        prefs.rememberWindow = false;
        prefs.write(data);
        require(!data.getJSONObject("behavior").containsKey("screen"), "clear position");
        data.getJSONObject("behavior").putAll(JSONObject.of("startup", 183, "doubleClick", -1, "skipLimit", 0,
                "downloadTemplate", "../{title}"));
        prefs = BehaviorConfig.read(data);
        require(prefs.startup == BehaviorConfig.Startup.MAIN && prefs.doubleClick == QueueMode.SOURCE
                && prefs.skipLimit == 3 && prefs.naming == DownloadNaming.DEFAULT, "invalid fields");
    }

    private static void preferences() {
        BehaviorConfig data = BehaviorConfig.read(new JSONObject());
        require(data.hotSearch && !data.rememberSources && data.pageSize == 50 && data.comments == 30
                && data.initialVolume(42) == 42 && data.initialMute(true) && !data.initialMute(false)
                && data.videoLevel(32) == 32 && data.videoHideMs == 2400 && data.followSeconds == 5
                && data.wheelStep == 200 && data.glassTint == 125 && data.shadow && data.corners == BehaviorConfig.NORMAL
                && data.minimumSeconds == 0 && !data.rememberSort && data.conflict == BehaviorConfig.RENAME
                && data.cleanup == BehaviorConfig.CLEAR, "legacy behavior");
        data.volumeMode = BehaviorConfig.MUTED;
        require(data.initialMute(false) && data.initialVolume(45) == 45, "muted startup");
        data.volumeMode = BehaviorConfig.FIXED_VOLUME;
        data.fixedVolume = 23;
        data.separateVideoVolume = true;
        require(data.videoLevel(60) == 60, "initial video volume");
        data.videoVolume = 11;
        data.hotSearch = data.shadow = false;
        data.videoHideMs = data.followSeconds = 0;
        data.corners = BehaviorConfig.SMALL;
        data.wheelStep = 120;
        data.glassTint = 300;
        data.minimumSeconds = 60;
        data.sortMethod = SortMethod.BY_DURATION;
        data.rememberSort = true;
        data.cleanup = BehaviorConfig.TRIM;
        data.conflict = BehaviorConfig.ASK;
        data.defaultSource = NetResourceSource.LZ;
        require(data.source(SearchHistoryConfig.MUSIC, SourceSupported.NET_MUSIC_SEARCH) == NetResourceSource.NC, "source fallback");
        data.rememberSources = true;
        data.sources.put(SearchHistoryConfig.MUSIC, NetResourceSource.HF);
        data.pageSize = 35;
        data.comments = 10;
        JSONObject config = new JSONObject();
        data.write(config);
        data = BehaviorConfig.read(JSONObject.parseObject(config.toJSONString()));
        require(data.initialVolume(80) == 23 && !data.initialMute(true) && data.videoLevel(70) == 11, "volume");
        require(!data.hotSearch && data.pageSize == 35 && data.comments == 10
                && data.source(SearchHistoryConfig.MUSIC, SourceSupported.NET_MUSIC_SEARCH) == NetResourceSource.HF, "search");
        require(!data.shadow && data.corners == BehaviorConfig.SMALL && data.wheelStep == 120 && data.glassTint == 300
                && data.videoHideMs == 0 && data.followSeconds == 0, "visual preferences");
        require(data.rememberSort && data.sortMethod == SortMethod.BY_DURATION && data.minimumSeconds == 60
                && data.conflict == BehaviorConfig.ASK && data.cleanup == BehaviorConfig.TRIM, "policies");
        config.getJSONObject("behavior").putAll(JSONObject.of("pageSize", 0, "comments", -1, "videoHideMs", -1,
                "minimumSeconds", 9000, "fixedVolume", 200, "corners", 6, "cleanup", 4));
        data = BehaviorConfig.read(config);
        require(data.pageSize == 50 && data.comments == 30 && data.videoHideMs == 2400 && data.minimumSeconds == 0
                        && data.fixedVolume == 90 && data.corners == BehaviorConfig.NORMAL && data.cleanup == BehaviorConfig.CLEAR,
                "range fallback");
    }

    private static void cache() throws Exception {
        String previous = SimplePath.cachePath;
        Path root = Files.createTempDirectory("cache-trim-").toRealPath();
        Path active = root.resolve("active.media"), old = root.resolve("old"), recent = root.resolve("recent");
        try {
            SimplePath.cachePath = root.toString();
            for (Path file : Arrays.asList(active, old, recent)) Files.write(file, new byte[8]);
            Files.setLastModifiedTime(active, java.nio.file.attribute.FileTime.fromMillis(1000));
            Files.setLastModifiedTime(old, java.nio.file.attribute.FileTime.fromMillis(2000));
            try (PlaybackCache.Lease lease = PlaybackCache.retain(active)) {
                PlaybackCache.trimToLimit(root, 16);
                require(Files.exists(active) && !Files.exists(old) && Files.exists(recent), "trim oldest unused");
                PlaybackCache.trimToLimit(root, 0);
                require(Files.exists(active) && !Files.exists(recent), "keep active");
            }
            PlaybackCache.trimToLimit(root, 0);
            require(!Files.exists(active), "released");
        } finally {
            SimplePath.cachePath = previous;
            for (Path path : Arrays.asList(active, old, recent, root)) Files.deleteIfExists(path);
        }
    }

    private static NetMusicInfo song(String id) {
        NetMusicInfo music = new NetMusicInfo();
        music.setId(id);
        music.setName("Track " + id);
        music.setArtist("A");
        music.setDownFormat("flac");
        return music;
    }

    private static void naming() {
        NetMusicInfo music = song("15");
        String cacheName = music.toCacheFileBaseName();
        require(DownloadNaming.DEFAULT.music(music, "flac").equals(music.toDownloadFileName()), "old name");
        DownloadNaming artist = DownloadNaming.from(DownloadNaming.ARTIST_FIRST);
        require(artist.music(music, "flac").equals("A - Track 15.flac"), "artist first");
        require(artist.music(music, "lrc").equals("A - Track 15.lrc"), "sidecar");
        require(music.toCacheFileBaseName().equals(cacheName), "cache identity");
        NetMvInfo video = new NetMvInfo();
        video.setName("Video");
        video.setDownFormat("mp4");
        require(artist.video(video).equals("Video.mp4"), "missing artist");
        music.setName(String.join("", Collections.nCopies(120, "音乐🎵")));
        String longName = artist.music(music, "flac");
        require(longName.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 235
                && longName.endsWith(".flac"), "long multi-byte file name");
        music.setName("NUL");
        require("_NUL.lrc".equals(DownloadNaming.from("{title}").music(music, "lrc")), "reserved file name");
        music.setName("A/B$1{artist}");
        require(DownloadNaming.from("{id} {title}").music(music, "lml").equals("15 AB$1{artist}.lml"), "literal fields");
        require(!DownloadNaming.valid("{artist}") && !DownloadNaming.valid("{title} {bad}")
                && !DownloadNaming.valid("../{title}") && !DownloadNaming.valid("C:\\{title}"), "invalid patterns");
    }

    private static void scan() throws Exception {
        AudioFile shortTrack = new AudioFile("short.mp3"), longTrack = new AudioFile("long.mp3");
        shortTrack.setDuration(24);
        longTrack.setDuration(60);
        File[] files = {shortTrack, longTrack};
        require(TrackScanner.prepare(files, 0, false) == files, "fast path");
        require(Arrays.equals(TrackScanner.prepare(files, 60, true), new File[]{longTrack}), "minimum duration");
        java.util.List<MusicResource> sorted = Arrays.asList(shortTrack, longTrack);
        MainFrame.sortTracks(sorted, SortMethod.BY_DURATION, SortOrder.DESCENDING, true);
        require(sorted.get(0) == longTrack, "remembered sort");
        int[] reads = {0};
        java.util.List<MusicResource> tracks = new java.util.ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            long size = i * 13 % 1000;
            tracks.add(new AudioFile(i + ".mp3") {
                @Override
                public long length() {
                    reads[0]++;
                    return size;
                }
            });
        }
        MainFrame.sortTracks(tracks, SortMethod.BY_SIZE, SortOrder.ASCENDING, true);
        require(reads[0] == tracks.size() && ((AudioFile) tracks.get(0)).getName().equals("0.mp3"), "one read per track");
        Path root = Files.createTempDirectory("track-scan-");
        Path nested = Files.createDirectory(root.resolve("album"));
        Path first = Files.createFile(root.resolve("first.mp3"));
        Path second = Files.createFile(nested.resolve("second.mp3"));
        Path other = Files.createFile(nested.resolve("cover.jpg"));
        try {
            File[] flat = TrackScanner.scan(Collections.singletonList(root.toFile()), false, "mp3"::equals);
            require(flat.length == 1 && flat[0].equals(first.toFile()), "non-recursive default");
            File[] all = TrackScanner.scan(Arrays.asList(root.toFile(), nested.toFile()), true, "mp3"::equals);
            require(all.length == 2 && Arrays.asList(all).contains(second.toFile()), "nested and overlapping");
            require(TrackScanner.scan(Collections.singletonList(root.resolve("missing").toFile()),
                    true, "mp3"::equals) == null, "missing root");
        } finally {
            for (Path file : Arrays.asList(first, second, other, nested, root)) Files.deleteIfExists(file);
        }
    }

    private static void batch() {
        DefaultListModel<MusicResource> source = new ModelList.BatchModel<>();
        DefaultListModel<MusicResource> queue = new ModelList.BatchModel<>();
        int[] adds = {0};
        ListDataListener listener = new ListDataListener() {
            public void intervalAdded(ListDataEvent event) {
                adds[0]++;
                require(event.getIndex0() == 0 && event.getIndex1() == 49999, "complete added range");
            }

            public void intervalRemoved(ListDataEvent event) {
            }

            public void contentsChanged(ListDataEvent event) {
            }
        };
        source.addListDataListener(listener);
        queue.addListDataListener(listener);
        NetMusicInfo item = song("large");
        ModelList.batchAdd(source, () -> {
            for (int i = 0; i < 50000; i++) source.addElement(item);
        });
        ModelList.batchAdd(source, () -> {
        });
        JList<MusicResource> list = new JList<>(source);
        list.setSelectedIndex(49999);
        QueueSelection selection = QueueSelection.select(new JList<>(queue), queue, list, item,
                false, -1, QueueMode.REPLACE);
        require(adds[0] == 2 && queue.size() == 50000 && selection.index == 49999, "one notification per model");
    }

    private static void queue() {
        NetMusicInfo a = song("a"), b = song("b"), c = song("c");
        DefaultListModel<MusicResource> model = new DefaultListModel<>();
        JList<MusicResource> queue = new JList<>(model);
        DefaultListModel<MusicResource> tracks = new DefaultListModel<>();
        tracks.addElement(a);
        tracks.addElement(b);
        JList<MusicResource> list = new JList<>(tracks);
        list.setSelectedIndex(1);
        model.addElement(c);
        QueueSelection.select(queue, model, list, b, true, 0, QueueMode.SOURCE);
        require(model.get(0) == c && model.get(1) == b, "default insert");
        QueueSelection.select(queue, model, list, b, false, 1, QueueMode.SOURCE);
        require(model.get(0) == a && model.get(1) == b, "default replace");
        model.addElement(c);
        list.setSelectedIndex(0);
        QueueSelection selected = QueueSelection.select(queue, model, list, a, false, 1, QueueMode.NEXT);
        require(selected.index == 1 && model.get(0) == b && model.get(1) == a && model.size() == 3, "move next");
        selected = QueueSelection.select(queue, model, list, a, false, 0, QueueMode.APPEND);
        require(selected.index == 2 && model.lastElement() == a && model.size() == 3, "append");
        QueueSelection.select(queue, model, list, a, true, 0, QueueMode.REPLACE);
        require(model.size() == 2 && model.firstElement() == a, "replace search results");
        DefaultListModel<String> tasks = new DefaultListModel<>();
        tasks.addElement("download");
        JList<String> downloads = new JList<>(tasks);
        downloads.setSelectedIndex(0);
        selected = QueueSelection.select(queue, model, downloads, c, true, 0, QueueMode.REPLACE);
        require(selected.index == 0 && model.size() == 1 && model.firstElement() == c, "mixed downloads");
    }
}
