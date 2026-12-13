package net.doge.config;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.library.model.AudioFile;
import net.doge.library.model.LocalPlaylist;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.playback.queue.PlayMode;
import net.doge.download.TaskType;
import net.doge.download.Task;
import net.doge.catalog.model.base.MusicResource;
import net.doge.catalog.model.base.NetResource;
import net.doge.util.core.crypto.CryptoUtil;
import net.doge.infra.resources.LMDataUtil;

import java.nio.file.*;
import java.util.*;

import static net.doge.config.keys.AppearanceKeys.*;
import static net.doge.config.keys.DownloadKeys.*;
import static net.doge.config.keys.LibraryKeys.*;
import static net.doge.config.keys.PlaybackKeys.*;
import static net.doge.config.keys.ResourceKeys.*;
import static net.doge.config.keys.ShortcutKeys.*;
import static net.doge.config.keys.WindowKeys.*;

// 只对临时目录写入，独立运行即可验证旧版文件、损坏恢复和各模块往返。
public final class ConfigChecks {
    public static void main(String[] args) throws Exception {
        require(!LibraryConfig.containsLists(null) && !LibraryConfig.containsLists(JSONObject.of("other", 1)), "unrelated JSON");
        require(LibraryConfig.containsLists(JSONObject.parseObject("{\"albumCollection\":[]}")), "partial backup");
        Path dir = Files.createTempDirectory("config-check-");
        try {
            checkStore(dir.resolve("config.lmd"));
            checkLibrary();
            checkDownloads();
            checkValues();
            checkWindowAndSearch();
            System.out.println("Configuration checks passed");
        } finally {
            try (DirectoryStream<Path> files = Files.newDirectoryStream(dir)) {
                for (Path file : files) Files.deleteIfExists(file);
            }
            Files.deleteIfExists(dir);
        }
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void checkStore(Path path) throws Exception {
        require(new ConfigStore(path).snapshot().isEmpty(), "first launch");
        byte[] input = {1, 2, 3};
        require(Arrays.equals(input, CryptoUtil.decompress(CryptoUtil.compress(input))), "short compressed data");
        JSONObject old = JSONObject.of("rate", "1.25", "videoRate", 1.5, UI_LANGUAGE, 1,
                PLAYBACK_PREFERENCES, JSONObject.of("rememberPosition", true), PLAYBACK_POSITION, 16.25,
                "unknownSection", JSONObject.of("sample", "原始内容"));
        LMDataUtil.toFile(old, path.toFile());
        ConfigStore store = new ConfigStore(path);
        require(store.startupInt(UI_LANGUAGE, 0) == 1, "language before UI");
        JSONObject snapshot = store.snapshot();
        PlaybackConfig p = PlaybackConfig.read(snapshot);
        require(p.speed == 1.25 && p.videoSpeed == 1.5 && p.position == 16.25, "rate migration");
        snapshot.getJSONObject("unknownSection").clear();
        JSONObject output = new JSONObject();
        p.write(output);
        store.save(output);
        JSONObject round = LMDataUtil.read(path.toFile());
        require("原始内容".equals(round.getJSONObject("unknownSection").getString("sample")), "unknown keys");
        require(!round.containsKey("rate") && round.getDoubleValue(SPEED) == 1.25, "new speed field");
        require(PlaybackConfig.read(round).preferences.equals(p.preferences), "playback settings");
        store.save(JSONObject.of(SPEED, 1.75));
        require(new ConfigStore(path).snapshot().getDoubleValue(SPEED) == 1.75, "persistence");
        Files.write(path, new byte[]{120, -100, 35});
        ConfigStore recovered = new ConfigStore(path);
        require(recovered.snapshot().getDoubleValue(SPEED) == 1.25, "fallback to last good version");
        recovered.save(JSONObject.of(SPEED, 2));
        require(LMDataUtil.read(path.toString() + ".bak").getDoubleValue(SPEED) == 1.25, "preserve backup");
        require(new ConfigStore(path).snapshot().getDoubleValue(SPEED) == 2, "save after recovery");
        Files.delete(path);
        require(new ConfigStore(path).snapshot().isEmpty(), "intentional reset with backup present");
    }

    private static void checkLibrary() {
        JSONArray entries = new JSONArray();
        entries.add("audio/日本語.flac");
        JSONObject track = JSONObject.of(NET_MUSIC_NAME, "测试 & 🎵", NET_MUSIC_ID, "abc", NET_MUSIC_DURATION, 101.32,
                NET_MUSIC_ARTIST_ID, "312", NET_MUSIC_HASH, "hash", NET_MUSIC_QUALITY_TYPE, 2);
        require(LibraryConfig.readMusic(track).getAlbumThumbUrl() == null, "legacy track without cover");
        String preview = "https://example.org/cover.jpg?size=120";
        track.put(NET_MUSIC_ALBUM_THUMB_URL, preview);
        entries.add(track);
        entries.add(track.toJSONString());
        LocalPlaylist list = new LocalPlaylist("收藏", true);
        List<MusicResource> tracks = list.getTracks();
        LibraryConfig.loadTracks(entries, tracks, file -> {
        });
        require(tracks.size() == 3 && tracks.get(0) instanceof AudioFile, "mixed tracks");
        require(LibraryConfig.tracks(tracks).getJSONObject(2).getString(NET_MUSIC_NAME).equals("测试 & 🎵"), "track text");
        JSONObject data = new JSONObject();
        LibraryConfig.savePlaylists(data, false, Collections.singletonList(list));
        LocalPlaylist restored = LibraryConfig.playlists(data, false, file -> {
        }).get(0);
        NetMusicInfo restoredTrack = (NetMusicInfo) restored.getTracks().get(1);
        require(preview.equals(restoredTrack.getAlbumThumbUrl()), "playlist cover URL");
        require(preview.equals(restoredTrack.copyForDownload().getAlbumThumbUrl()), "copy cover URL");
        require(restored.isDefault() && restored.getTracks().size() == 3, "collection import");
        for (LibraryConfig.Favorites<?> codec : Arrays.asList(LibraryConfig.PLAYLIST, LibraryConfig.ALBUM, LibraryConfig.ARTIST,
                LibraryConfig.RADIO, LibraryConfig.MV, LibraryConfig.RANK, LibraryConfig.USER)) {
            List<NetResource> items = new ArrayList<>();
            JSONObject input = new JSONObject();
            for (String key : Arrays.asList(PLAYLIST_COLLECTION, ALBUM_COLLECTION, ARTIST_COLLECTION, RADIO_COLLECTION,
                    MV_COLLECTION, RANK_COLLECTION, USER_COLLECTION))
                input.put(key, JSONArray.of(JSONObject.of("name", "示例", "id", "xyz", "source", 1)));
            codec.load(input, items);
            JSONObject saved = new JSONObject();
            codec.save(saved, items);
            require(items.size() == 1 && saved.toJSONString().contains("示例"), "favorite");
        }
    }

    private static void checkDownloads() {
        List<Task> tasks = new ArrayList<>();
        NetMusicInfo music = new NetMusicInfo();
        music.setName("Test");
        music.setArtist("Singer");
        music.setId("123");
        Task download = new Task(null, TaskType.MUSIC, music);
        download.setDest("audio/result.flac");
        download.setFinished(999);
        tasks.add(download);
        JSONObject data = new JSONObject();
        DownloadConfig.save(data, tasks);
        data.getJSONArray(TASKS).add(JSONObject.of(TASK_TYPE, 12345));
        tasks.clear();
        DownloadConfig.load(data, tasks, m -> new Task(null, TaskType.MUSIC, m), v -> new Task(null, TaskType.MV, v));
        require(tasks.size() == 1 && tasks.get(0).getFinished() == 999 &&
                download.getDest().equals(tasks.get(0).getDest()), "download state");
    }

    private static void checkWindowAndSearch() {
        JSONObject config = new JSONObject();
        WindowConfig window = WindowConfig.read(config, 1, 6, 0, 3);
        require(window.windowSize == 1 && window.showTotal && window.albumCoverTiltEnabled, "window defaults");
        window.miniX = -42;
        window.playNextKeys.clear();
        window.showTotal = false;
        window.write(config);
        WindowConfig saved = WindowConfig.read(config, 1, 6, 0, 3);
        require(saved.miniX == -42 && saved.playNextKeys.isEmpty() && !saved.showTotal, "window roundtrip");
        SearchHistoryConfig.MUSIC.write(config, java.util.Arrays.asList("夜空", " ", "A", "B"), 2);
        require(SearchHistoryConfig.MUSIC.read(config, 5).equals(java.util.Arrays.asList("夜空", "A")), "history cap");
        require(SearchHistoryConfig.ALBUM.read(config, 5).isEmpty(), "history separation");
        require(SearchHistoryConfig.MUSIC.read(config, 0).isEmpty(), "disabled history");
    }

    private static void checkValues() {
        JSONObject data = JSONObject.of(WINDOW_SIZE, -3, MAX_CONCURRENT_TASK_COUNT, 0, PLAY_OR_PAUSE_KEYS, new JSONArray(),
                "rate", 1.2, SPEED, 1.75);
        ConfigValues.migrate(data);
        require(ConfigValues.index(data, WINDOW_SIZE, 1, 3) == 1, "invalid index");
        require(ConfigValues.bounded(data, MAX_CONCURRENT_TASK_COUNT, 3, 1, 3) == 3, "invalid pool size");
        require(ConfigValues.keys(data, PLAY_OR_PAUSE_KEYS, 17).isEmpty(), "explicit empty shortcuts");
        require(ConfigValues.keys(data, PLAY_NEXT_KEYS, 17).size() == 1, "default shortcuts");
        require(PlaybackConfig.read(data).speed == 1.75, "new field preferred");
        data.put(PLAY_MODE, -500);
        require(ConfigValues.enumValue(data, PLAY_MODE, PlayMode::fromCode, PlayMode.LIST_CYCLE) == PlayMode.LIST_CYCLE,
                "unknown playback mode");
        data.put(PLAY_MODE, PlayMode.SHUFFLE.getCode());
        require(ConfigValues.enumValue(data, PLAY_MODE, PlayMode::fromCode, PlayMode.LIST_CYCLE) == PlayMode.SHUFFLE,
                "persisted playback mode");
    }
}
