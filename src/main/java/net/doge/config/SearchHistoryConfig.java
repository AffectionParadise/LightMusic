package net.doge.config;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.ArrayList;
import java.util.List;

import static net.doge.config.keys.SearchKeys.*;

// 每类搜索独立存储，读取和写入都保留原有次序及有效容量。
public enum SearchHistoryConfig {
    MUSIC(NET_MUSIC_HISTORY_SEARCH), PLAYLIST(NET_PLAYLIST_HISTORY_SEARCH),
    ALBUM(NET_ALBUM_HISTORY_SEARCH), ARTIST(NET_ARTIST_HISTORY_SEARCH),
    RADIO(NET_RADIO_HISTORY_SEARCH), MV(NET_MV_HISTORY_SEARCH), USER(NET_USER_HISTORY_SEARCH);

    private final String key;

    SearchHistoryConfig(String key) {
        this.key = key;
    }

    public List<String> read(JSONObject config, int limit) {
        List<String> result = new ArrayList<>();
        collect(ConfigValues.array(config, key), result, limit);
        return result;
    }

    public void write(JSONObject config, List<String> words, int limit) {
        JSONArray values = new JSONArray();
        collect(words, values, limit);
        config.put(key, values);
    }

    private static void collect(Iterable<?> source, List<? super String> target, int limit) {
        int count = Math.min(limit, ConfigValues.MAX_SEARCH_HISTORY);
        for (Object item : source) {
            if (target.size() >= count) break;
            if (item instanceof String && !((String) item).trim().isEmpty()) target.add((String) item);
        }
    }
}
