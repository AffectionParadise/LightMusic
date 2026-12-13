package net.doge.config;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.source.NetResourceSource;
import net.doge.download.DownloadNaming;
import net.doge.library.SortMethod;

import java.util.EnumMap;
import java.util.Map;

// 新增的行为偏好独立保存，旧版已有的窗口、歌词和播放字段仍沿用原来的键。
public final class BehaviorConfig {
    public enum Startup {MAIN, MINI, TRAY}

    public enum QueueMode {SOURCE, REPLACE, NEXT, APPEND}

    public static final int MAX_SKIPS = 20;
    public Startup startup = Startup.MAIN;
    public boolean rememberWindow;
    public String screen;
    public int centerX, centerY;
    public boolean maximized;
    public QueueMode doubleClick = QueueMode.SOURCE;
    public boolean skipFailed = true;
    public int skipLimit = 3;
    public boolean suggestions = true;
    public boolean recursive;
    public DownloadNaming naming = DownloadNaming.DEFAULT;
    public String customTemplate = DownloadNaming.TITLE_FIRST;

    public static final int LAST_VOLUME = 0, FIXED_VOLUME = 1, MUTED = 2;
    public static final int RENAME = 0, SKIP = 1, ASK = 2;
    public static final int CLEAR = 0, TRIM = 1, MANUAL = 2;
    public static final int SMALL = 0, NORMAL = 1, LARGE = 2;
    public final Map<SearchHistoryConfig, Integer> sources = new EnumMap<>(SearchHistoryConfig.class);
    public SortMethod sortMethod;
    public boolean hotSearch = true;
    public boolean rememberSources;
    public int defaultSource;
    public int pageSize = 50;
    public int comments = 30;
    public int volumeMode;
    public int fixedVolume = 90;
    public boolean separateVideoVolume;
    public int videoVolume = -1;
    public int videoHideMs = 2400;
    public int followSeconds = 5;
    public int wheelStep = 200;
    public int glassTint = 125;
    public boolean shadow = true;
    public int corners = 1;
    public boolean rememberSort;
    public int minimumSeconds;
    public int conflict;
    public int cleanup;

    public int initialVolume(int last) {
        return volumeMode == FIXED_VOLUME ? fixedVolume : last;
    }

    public boolean initialMute(boolean last) {
        return volumeMode == MUTED || volumeMode == LAST_VOLUME && last;
    }

    public int source(SearchHistoryConfig section, int[] supported) {
        int selected = rememberSources ? sources.getOrDefault(section, defaultSource) : defaultSource;
        for (int value : supported) if (value == selected) return selected;
        return supported.length > 0 ? supported[0] : NetResourceSource.NC;
    }

    public int videoLevel(int music) {
        return separateVideoVolume && videoVolume >= 0 ? videoVolume : music;
    }

    public static BehaviorConfig read(JSONObject config) {
        BehaviorConfig values = new BehaviorConfig();
        JSONObject data = ConfigValues.read("behavior", () -> config.getJSONObject("behavior"), () -> null);
        if (data == null) return values;
        values.startup = Startup.values()[ConfigValues.index(data, "startup", 0, Startup.values().length)];
        values.rememberWindow = ConfigValues.flag(data, "rememberWindow", false);
        if (values.rememberWindow && data.get("screen") instanceof String) {
            values.centerX = ConfigValues.integer(data, "centerX", -1);
            values.centerY = ConfigValues.integer(data, "centerY", -1);
            if (values.centerX >= 0 && values.centerY >= 0) values.screen = data.getString("screen");
            values.maximized = ConfigValues.flag(data, "maximized", false);
        }
        values.doubleClick = QueueMode.values()[ConfigValues.index(data, "doubleClick", 0, QueueMode.values().length)];
        values.skipFailed = ConfigValues.flag(data, "skipFailed", true);
        values.skipLimit = ConfigValues.bounded(data, "skipLimit", 3, 1, MAX_SKIPS);
        values.suggestions = ConfigValues.flag(data, "suggestions", true);
        values.recursive = ConfigValues.flag(data, "recursive", false);
        values.hotSearch = ConfigValues.flag(data, "hotSearch", true);
        values.rememberSources = ConfigValues.flag(data, "rememberSources", false);
        values.defaultSource = ConfigValues.bounded(data, "defaultSource", 0, 0, NetResourceSource.ALL);
        values.pageSize = ConfigValues.bounded(data, "pageSize", 50, 10, 50);
        values.comments = ConfigValues.bounded(data, "comments", 30, 10, 50);
        values.volumeMode = ConfigValues.bounded(data, "volumeMode", 0, 0, 2);
        values.fixedVolume = ConfigValues.bounded(data, "fixedVolume", 90, 0, 100);
        values.separateVideoVolume = ConfigValues.flag(data, "separateVideoVolume", false);
        values.videoVolume = ConfigValues.bounded(data, "videoVolume", -1, -1, 100);
        values.videoHideMs = ConfigValues.bounded(data, "videoHideMs", 2400, 0, 15000);
        values.followSeconds = ConfigValues.bounded(data, "followSeconds", 5, 0, 30);
        values.wheelStep = ConfigValues.bounded(data, "wheelStep", 200, 40, 600);
        values.glassTint = ConfigValues.bounded(data, "glassTint", 125, 0, 800);
        values.shadow = ConfigValues.flag(data, "shadow", true);
        values.corners = ConfigValues.bounded(data, "corners", 1, 0, 2);
        values.rememberSort = ConfigValues.flag(data, "rememberSort", false);
        values.minimumSeconds = ConfigValues.bounded(data, "minimumSeconds", 0, 0, 600);
        values.conflict = ConfigValues.bounded(data, "conflict", 0, 0, 2);
        values.cleanup = ConfigValues.bounded(data, "cleanup", 0, 0, 2);
        values.sortMethod = SortMethod.fromCode(ConfigValues.integer(data, "sortMethod", -1));
        for (SearchHistoryConfig section : SearchHistoryConfig.values()) {
            int source = ConfigValues.index(data, "source." + section.name(), -1, NetResourceSource.NAMES.length);
            if (source >= 0) values.sources.put(section, source);
        }
        if (data.get("downloadTemplate") instanceof String)
            values.naming = DownloadNaming.from(data.getString("downloadTemplate"));
        String custom = data.get("customTemplate") instanceof String ? data.getString("customTemplate") : null;
        values.customTemplate = DownloadNaming.valid(custom) ? custom : values.naming.template;
        return values;
    }

    public void write(JSONObject config) {
        JSONObject data = new JSONObject();
        data.put("startup", startup.ordinal());
        data.put("rememberWindow", rememberWindow);
        if (rememberWindow && screen != null) {
            data.put("screen", screen);
            data.put("centerX", centerX);
            data.put("centerY", centerY);
            data.put("maximized", maximized);
        }
        data.put("doubleClick", doubleClick.ordinal());
        data.put("skipFailed", skipFailed);
        data.put("skipLimit", skipLimit);
        data.put("suggestions", suggestions);
        data.put("recursive", recursive);
        data.put("downloadTemplate", naming.template);
        data.put("customTemplate", customTemplate);
        data.put("hotSearch", hotSearch);
        data.put("rememberSources", rememberSources);
        data.put("defaultSource", defaultSource);
        data.put("pageSize", pageSize);
        data.put("comments", comments);
        data.put("volumeMode", volumeMode);
        data.put("fixedVolume", fixedVolume);
        data.put("separateVideoVolume", separateVideoVolume);
        data.put("videoVolume", videoVolume);
        data.put("videoHideMs", videoHideMs);
        data.put("followSeconds", followSeconds);
        data.put("wheelStep", wheelStep);
        data.put("glassTint", glassTint);
        data.put("shadow", shadow);
        data.put("corners", corners);
        data.put("rememberSort", rememberSort);
        data.put("minimumSeconds", minimumSeconds);
        data.put("conflict", conflict);
        data.put("cleanup", cleanup);
        if (sortMethod != null) data.put("sortMethod", sortMethod.getCode());
        if (rememberSources) sources.forEach((section, source) -> data.put("source." + section.name(), source));
        config.put("behavior", data);
    }
}
