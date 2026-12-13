package net.doge.config;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.infra.log.LogUtil;
import net.doge.playback.PlaybackSpeed;
import net.doge.util.core.json.JsonUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import static net.doge.config.keys.AppearanceKeys.CURRENT_THEME_INDEX;
import static net.doge.config.keys.AppearanceKeys.CUSTOM_THEMES;
import static net.doge.config.keys.PlaybackKeys.SPEED;
import static net.doge.config.keys.PlaybackKeys.VIDEO_SPEED;

// 旧字段迁移与单项容错集中在配置边界，合法的空快捷键和零值保留原意。
public final class ConfigValues {
    public static final int MAX_TASKS = 3, MAX_CACHE_MB = 4096, MAX_HISTORY = 500, MAX_SEARCH_HISTORY = 100;

    static void migrate(JSONObject data) {
        if (data.isEmpty()) return;
        if (integer(data, "configVersion", 0) < 1) {
            rename(data, "rate", SPEED);
            rename(data, "videoRate", VIDEO_SPEED);
            data.put("configVersion", 1);
        }
        if (integer(data, "configVersion", 0) < 2) {
            migrateThemeKeys(data);
            data.put("configVersion", 2);
        }
    }

    // 旧版主题数组与选择索引只在迁移时识别，冲突时优先保留新键。
    public static void migrateThemeKeys(JSONObject data) {
        rename(data, "customUIStyles", CUSTOM_THEMES);
        rename(data, "currUIStyle", CURRENT_THEME_INDEX);
    }

    private static void rename(JSONObject data, String oldKey, String key) {
        if (!data.containsKey(key) && data.containsKey(oldKey)) data.put(key, data.get(oldKey));
        data.remove(oldKey);
    }

    public static <T> T read(String key, Supplier<T> reader, Supplier<T> fallback) {
        try {
            return reader.get();
        } catch (RuntimeException ex) {
            LogUtil.error("读取配置项失败 " + key, ex);
            return fallback.get();
        }
    }

    public static boolean flag(JSONObject data, String key, boolean fallback) {
        return read(key, () -> data.getBooleanValue(key, fallback), () -> fallback);
    }

    public static int integer(JSONObject data, String key, int fallback) {
        return read(key, () -> data.getIntValue(key, fallback), () -> fallback);
    }

    // 枚举在文件中使用自己的编码，未知编码不能直接用于 switch 或索引菜单。
    public static <E extends Enum<E>> E enumValue(JSONObject data, String key, IntFunction<E> decode, E fallback) {
        E result = read(key, () -> {
            Integer code = data.getInteger(key);
            return code == null ? fallback : decode.apply(code);
        }, () -> fallback);
        return result == null ? fallback : result;
    }

    public static int bounded(JSONObject data, String key, int fallback, int min, int max) {
        int n = integer(data, key, fallback);
        return n >= min && n <= max ? n : fallback;
    }

    public static int index(JSONObject data, String key, int fallback, int count) {
        return bounded(data, key, fallback, 0, count - 1);
    }

    public static float opacity(JSONObject data, String key, float fallback) {
        Double n = read(key, () -> data.getDouble(key), () -> null);
        return n != null && n >= 0 && n <= 1 ? n.floatValue() : fallback;
    }

    static double speed(JSONObject data, String key) {
        double n = read(key, () -> data.getDoubleValue(key), () -> 1d);
        return Double.isFinite(n) ? PlaybackSpeed.toMultiplier(PlaybackSpeed.toPercent(n)) : 1d;
    }

    public static List<Integer> keys(JSONObject data, String key, int... defaults) {
        List<Integer> fallback = new ArrayList<>();
        for (int code : defaults) fallback.add(code);
        return read(key, () -> {
            JSONArray keys = data.getJSONArray(key);
            return keys == null ? fallback : jsonArrayToKeys(keys);
        }, () -> fallback);
    }

    public static JSONArray array(JSONObject data, String key) {
        JSONArray values = read(key, () -> data.getJSONArray(key), () -> null);
        return values == null ? new JSONArray() : values;
    }

    /**
     * Json 数组转为 code 列表
     *
     * @param
     * @return
     */
    private static List<Integer> jsonArrayToKeys(JSONArray array) {
        List<Integer> codes = new ArrayList<>();
        if (JsonUtil.notEmpty(array)) {
            for (int i = 0, s = array.size(); i < s; i++) codes.add(array.getIntValue(i));
        }
        return codes;
    }

    /**
     * code 列表转为 Json 数组
     *
     * @param
     * @return
     */
    static JSONArray keysToJsonArray(List<Integer> keys) {
        JSONArray array = new JSONArray();
        array.addAll(keys);
        return array;
    }
}
