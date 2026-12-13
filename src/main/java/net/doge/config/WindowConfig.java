package net.doge.config;

import com.alibaba.fastjson2.JSONObject;

import java.awt.event.KeyEvent;
import java.util.List;

import static net.doge.config.keys.AppearanceKeys.COMPACT_LISTS;
import static net.doge.config.keys.AppearanceKeys.REDUCE_LIST_MOTION;
import static net.doge.config.keys.NavigationKeys.SHOW_TAB_TEXT;
import static net.doge.config.keys.PlaybackKeys.*;
import static net.doge.config.keys.ShortcutKeys.*;
import static net.doge.config.keys.WindowKeys.*;

// 窗口、显示偏好和快捷键的文件格式。由界面传入尺寸及关闭选项的有效范围。
public final class WindowConfig {
    public int miniWidth, miniEdge, miniPosition;
    public boolean miniPin, miniHide, miniLyric;
    public int windowSize, currCloseWindowOption, miniX, miniY;
    public boolean autoUpdate, keyEnabled, showTotal, videoTimeElapsedMode, videoOnly, resumeAfterVideo;
    public boolean showTabText, showSheetButton, showFobButton, compactLists, reduceListMotion;
    public boolean albumCoverJellyEnabled, albumCoverTiltEnabled;
    public List<Integer> volumeDownKeys, volumeUpKeys, muteKeys, desktopLyricsKeys, miniPlayerKeys, mainWindowKeys;
    public List<Integer> playOrPauseKeys, playLastKeys, playNextKeys, backwardKeys, forwardKeys, videoFullScreenKeys;

    public static WindowConfig read(JSONObject config, int defaultSize, int sizes, int defaultClose, int closeOptions) {
        WindowConfig values = new WindowConfig();
        values.autoUpdate = ConfigValues.flag(config, AUTO_UPDATE, true);
        values.keyEnabled = ConfigValues.flag(config, KEY_ENABLED, true);
        values.playOrPauseKeys = ConfigValues.keys(config, PLAY_OR_PAUSE_KEYS, KeyEvent.VK_CONTROL, KeyEvent.VK_F5);
        values.playLastKeys = ConfigValues.keys(config, PLAY_LAST_KEYS, KeyEvent.VK_CONTROL, KeyEvent.VK_LEFT);
        values.playNextKeys = ConfigValues.keys(config, PLAY_NEXT_KEYS, KeyEvent.VK_CONTROL, KeyEvent.VK_RIGHT);
        values.backwardKeys = ConfigValues.keys(config, BACKWARD_KEYS, KeyEvent.VK_CONTROL, KeyEvent.VK_ALT, KeyEvent.VK_LEFT);
        values.forwardKeys = ConfigValues.keys(config, FORWARD_KEYS, KeyEvent.VK_CONTROL, KeyEvent.VK_ALT, KeyEvent.VK_RIGHT);
        values.videoFullScreenKeys = ConfigValues.keys(config, VIDEO_FULL_SCREEN_KEYS, KeyEvent.VK_F11);
        values.volumeDownKeys = ConfigValues.keys(config, VOLUME_DOWN_KEYS);
        values.volumeUpKeys = ConfigValues.keys(config, VOLUME_UP_KEYS);
        values.muteKeys = ConfigValues.keys(config, MUTE_KEYS);
        values.desktopLyricsKeys = ConfigValues.keys(config, DESKTOP_LYRICS_KEYS);
        values.miniPlayerKeys = ConfigValues.keys(config, MINI_PLAYER_KEYS);
        values.mainWindowKeys = ConfigValues.keys(config, MAIN_WINDOW_KEYS);
        values.currCloseWindowOption = ConfigValues.index(config, CLOSE_WINDOW_OPTION, defaultClose, closeOptions);
        values.windowSize = ConfigValues.index(config, WINDOW_SIZE, defaultSize, sizes);
        values.videoTimeElapsedMode = ConfigValues.flag(config, VIDEO_TIME_ELAPSED_MODE, true);
        values.resumeAfterVideo = ConfigValues.flag(config, RESUME_AFTER_VIDEO, false);
        values.videoOnly = ConfigValues.flag(config, VIDEO_ONLY, true);
        values.showTabText = ConfigValues.flag(config, SHOW_TAB_TEXT, true);
        values.showSheetButton = ConfigValues.flag(config, SHOW_SHEET_BUTTON, false);
        values.showFobButton = ConfigValues.flag(config, SHOW_FOB_BUTTON, false);
        values.albumCoverJellyEnabled = ConfigValues.flag(config, ALBUM_COVER_JELLY_ENABLED, true);
        values.albumCoverTiltEnabled = ConfigValues.flag(config, ALBUM_COVER_TILT_ENABLED, true);
        values.compactLists = ConfigValues.flag(config, COMPACT_LISTS, false);
        values.miniWidth = ConfigValues.bounded(config, MINI_WIDTH, 460, 340, 640);
        values.miniPin = ConfigValues.flag(config, MINI_PIN, true);
        values.miniHide = ConfigValues.flag(config, MINI_HIDE, true);
        values.miniLyric = ConfigValues.flag(config, MINI_LYRIC, false);
        values.miniEdge = ConfigValues.index(config, MINI_EDGE, 0, 5);
        values.miniPosition = ConfigValues.bounded(config, MINI_POSITION, 500, 0, 1000);
        values.miniX = ConfigValues.integer(config, MINIX, -0x3f3f3f3f);
        values.miniY = ConfigValues.integer(config, MINIY, -0x3f3f3f3f);
        values.showTotal = ConfigValues.flag(config, TIME_ELAPSED_MODE, true);
        values.reduceListMotion = ConfigValues.flag(config, REDUCE_LIST_MOTION, false);
        return values;
    }

    public void write(JSONObject config) {
        config.put(AUTO_UPDATE, autoUpdate);
        config.put(KEY_ENABLED, keyEnabled);
        config.put(PLAY_OR_PAUSE_KEYS, ConfigValues.keysToJsonArray(playOrPauseKeys));
        config.put(PLAY_LAST_KEYS, ConfigValues.keysToJsonArray(playLastKeys));
        config.put(PLAY_NEXT_KEYS, ConfigValues.keysToJsonArray(playNextKeys));
        config.put(BACKWARD_KEYS, ConfigValues.keysToJsonArray(backwardKeys));
        config.put(FORWARD_KEYS, ConfigValues.keysToJsonArray(forwardKeys));
        config.put(VIDEO_FULL_SCREEN_KEYS, ConfigValues.keysToJsonArray(videoFullScreenKeys));
        config.put(VOLUME_DOWN_KEYS, ConfigValues.keysToJsonArray(volumeDownKeys));
        config.put(VOLUME_UP_KEYS, ConfigValues.keysToJsonArray(volumeUpKeys));
        config.put(MUTE_KEYS, ConfigValues.keysToJsonArray(muteKeys));
        config.put(DESKTOP_LYRICS_KEYS, ConfigValues.keysToJsonArray(desktopLyricsKeys));
        config.put(MINI_PLAYER_KEYS, ConfigValues.keysToJsonArray(miniPlayerKeys));
        config.put(MAIN_WINDOW_KEYS, ConfigValues.keysToJsonArray(mainWindowKeys));
        config.put(CLOSE_WINDOW_OPTION, currCloseWindowOption);
        config.put(WINDOW_SIZE, windowSize);
        config.put(VIDEO_TIME_ELAPSED_MODE, videoTimeElapsedMode);
        config.put(VIDEO_ONLY, videoOnly);
        config.put(RESUME_AFTER_VIDEO, resumeAfterVideo);
        config.put(SHOW_TAB_TEXT, showTabText);
        config.put(SHOW_SHEET_BUTTON, showSheetButton);
        config.put(SHOW_FOB_BUTTON, showFobButton);
        config.put(ALBUM_COVER_JELLY_ENABLED, albumCoverJellyEnabled);
        config.put(ALBUM_COVER_TILT_ENABLED, albumCoverTiltEnabled);
        config.put(COMPACT_LISTS, compactLists);
        config.put(MINI_WIDTH, miniWidth);
        config.put(MINI_PIN, miniPin);
        config.put(MINI_HIDE, miniHide);
        config.put(MINI_LYRIC, miniLyric);
        config.put(MINI_EDGE, miniEdge);
        config.put(MINI_POSITION, miniPosition);
        config.put(MINIX, miniX);
        config.put(MINIY, miniY);
        config.put(TIME_ELAPSED_MODE, showTotal);
        config.put(REDUCE_LIST_MOTION, reduceListMotion);
    }
}
