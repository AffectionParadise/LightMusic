package net.doge.ui.settings;

import net.doge.config.ConfigValues;
import net.doge.playback.PlaybackPreferences;
import net.doge.playback.engine.AudioOutputSettings;
import net.doge.playback.engine.MediaNetworkSettings;

import java.io.File;

// 在应用设置之前一次性读取目录、容量和媒体参数，校验失败时不修改正在运行的播放器。
final class SettingsDraft {
    final File music, video, cache;
    final int cacheMiB, downloads, history, searches;
    final MediaNetworkSettings network;
    final PlaybackPreferences playback;
    final AudioOutputSettings output;

    SettingsDraft(String music, String video, String cache, String cacheMiB, String downloads,
                  String history, String searches, MediaNetworkSettings network,
                  PlaybackPreferences playback, AudioOutputSettings output) {
        this.music = new File(music);
        this.video = new File(video);
        this.cache = new File(cache);
        this.cacheMiB = number(cacheMiB, 0, ConfigValues.MAX_CACHE_MB);
        this.downloads = number(downloads, 1, ConfigValues.MAX_TASKS);
        this.history = number(history, 0, ConfigValues.MAX_HISTORY);
        this.searches = number(searches, 0, ConfigValues.MAX_SEARCH_HISTORY);
        this.network = network;
        this.playback = playback;
        this.output = output;
    }

    // -1 代表无效输入，保留零容量或零历史记录的原意。
    private static int number(String text, int min, int max) {
        try {
            int value = Integer.parseInt(text);
            return value >= min && value <= max ? value : -1;
        } catch (NumberFormatException invalid) {
            return -1;
        }
    }
}
