package net.doge.ui.background;

import com.alibaba.fastjson2.JSONObject;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

// 已应用的配置与编辑草稿分离，取消编辑时也撤销预设管理操作。
public final class BackgroundProfiles {
    private static final String KEY = "backgroundProfiles";
    private final EnumMap<BackgroundScene, BackgroundSettings> scenes = new EnumMap<>(BackgroundScene.class);
    public final Map<String, BackgroundSettings> presets = new LinkedHashMap<>();

    public BackgroundProfiles() {
        scenes.put(BackgroundScene.GLOBAL, new BackgroundSettings());
    }

    public BackgroundSettings get(BackgroundScene scene) {
        return scenes.getOrDefault(scene, scenes.get(BackgroundScene.GLOBAL));
    }

    public boolean inherits(BackgroundScene scene) {
        return !scenes.containsKey(scene);
    }

    public void set(BackgroundScene scene, BackgroundSettings settings) {
        if (settings != null) scenes.put(scene, settings);
        else if (scene != BackgroundScene.GLOBAL) scenes.remove(scene);
    }

    public BackgroundProfiles copy() {
        BackgroundProfiles result = new BackgroundProfiles();
        scenes.forEach((key, value) -> result.scenes.put(key, value.copy()));
        presets.forEach((key, value) -> result.presets.put(key, value.copy()));
        return result;
    }

    public void save(JSONObject config) {
        JSONObject data = new JSONObject(), custom = new JSONObject();
        scenes.forEach((key, value) -> data.put(key.name(), value.save()));
        presets.forEach((key, value) -> custom.put(key, value.save()));
        data.put("presets", custom);
        config.put(KEY, data);
    }

    public static BackgroundProfiles load(JSONObject config) {
        BackgroundProfiles profiles = new BackgroundProfiles();
        if (!(config.get(KEY) instanceof JSONObject)) {
            profiles.set(BackgroundScene.GLOBAL, BackgroundSettings.migrate(config));
            return profiles;
        }
        JSONObject data = config.getJSONObject(KEY);
        for (BackgroundScene scene : BackgroundScene.values()) {
            if (data.get(scene.name()) instanceof JSONObject)
                profiles.set(scene, BackgroundSettings.read(data.getJSONObject(scene.name())));
        }
        if (data.get("presets") instanceof JSONObject) data.getJSONObject("presets").forEach((key, value) -> {
            if (!key.trim().isEmpty() && value instanceof JSONObject)
                profiles.presets.put(key, BackgroundSettings.read((JSONObject) value));
        });
        return profiles;
    }
}
