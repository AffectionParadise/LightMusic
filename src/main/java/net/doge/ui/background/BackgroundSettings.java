package net.doge.ui.background;

import com.alibaba.fastjson2.JSONObject;
import net.doge.config.keys.AppearanceKeys;
import net.doge.util.core.math.MathUtil;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Objects;

import static net.doge.ui.background.BackgroundSettings.Param.*;

// 一个场景的背景配置，磁盘与预设均使用稳定的枚举名。
public final class BackgroundSettings {
    public enum Motion {OFF, ROTATE, BREATHE, DRIFT, FLOW, AUDIO, PARALLAX}

    public enum Param {
        BLUR(0, 100, 45), BRIGHTNESS(-100, 100, 0), CONTRAST(-100, 100, 0),
        SATURATION(0, 200, 105), TEMPERATURE(-100, 100, 0), VIGNETTE(0, 100, 15),
        OVERLAY(0, 100, 0), GRAIN(0, 20, 2), ZOOM(100, 150, 105),
        SPEED(10, 200, 100), STRENGTH(0, 100, 65), FADE(0, 2000, 800), FPS(10, 60, 24);

        public final int min, max, initial;

        Param(int min, int max, int initial) {
            this.min = min;
            this.max = max;
            this.initial = initial;
        }
    }

    public BackgroundSource source = BackgroundSource.ALBUM;
    public BackgroundStyle style = BackgroundStyle.FLUID;
    public Motion motion = Motion.BREATHE;
    public String image = "";
    public int color = 0x304766;
    public boolean adaptive = true;
    private final EnumMap<Param, Integer> values = new EnumMap<>(Param.class);

    public int get(Param key) {
        return values.getOrDefault(key, key.initial);
    }

    public BackgroundSettings set(Param key, int value) {
        values.put(key, Math.max(key.min, Math.min(key.max, value)));
        return this;
    }

    // 渲染和预览各自持有副本，避免滑动条改变正在生成的帧。
    public BackgroundSettings copy() {
        BackgroundSettings result = new BackgroundSettings();
        result.source = source;
        result.style = style;
        result.motion = motion;
        result.image = image;
        result.color = color;
        result.adaptive = adaptive;
        result.values.putAll(values);
        return result;
    }

    public JSONObject save() {
        JSONObject json = JSONObject.of("source", source.name(), "style", style.name(), "motion", motion.name());
        json.put("image", image);
        json.put("color", color);
        json.put("adaptive", adaptive);
        for (Param key : Param.values()) json.put(key.name().toLowerCase(Locale.ROOT), get(key));
        return json;
    }

    public static BackgroundSettings read(JSONObject json) {
        BackgroundSettings result = new BackgroundSettings();
        if (json == null) return result;
        result.source = option(json, "source", result.source);
        result.style = option(json, "style", result.style);
        result.motion = option(json, "motion", result.motion);
        if (json.get("image") instanceof String) result.image = json.getString("image");
        result.color = number(json, "color", result.color) & 0xFFFFFF;
        result.adaptive = !Boolean.FALSE.equals(json.get("adaptive"));
        for (Param key : Param.values())
            result.set(key, number(json, key.name().toLowerCase(Locale.ROOT), key.initial));
        return result;
    }

    private static <T extends Enum<T>> T option(JSONObject json, String key, T fallback) {
        for (T value : fallback.getDeclaringClass().getEnumConstants())
            if (Objects.equals(value.name(), json.get(key))) return value;
        return fallback;
    }

    private static int number(JSONObject json, String key, int fallback) {
        Object value = json.get(key);
        return value instanceof Number ? ((Number) value).intValue() : fallback;
    }

    // 仅在旧版确实保存过背景配置时进行一次迁移。
    static BackgroundSettings migrate(JSONObject config) {
        BackgroundSettings result = new BackgroundSettings();
        if (!config.containsKey(AppearanceKeys.BACKGROUND_EFFECT) && !config.containsKey(AppearanceKeys.FLUID_ON))
            return result;
        int mode = number(config, AppearanceKeys.BACKGROUND_EFFECT, BackgroundEffectConstants.CV);
        if (mode == BackgroundEffectConstants.OFF) result.source = BackgroundSource.THEME;
        switch (mode) {
            case BackgroundEffectConstants.MC:
                result.style = BackgroundStyle.SOLID;
                break;
            case BackgroundEffectConstants.LG:
                result.style = BackgroundStyle.LINEAR;
                break;
            case BackgroundEffectConstants.FBM:
                result.style = BackgroundStyle.FBM;
                break;
            default:
                result.style = BackgroundStyle.ORIGINAL;
        }
        if (config.getBooleanValue(AppearanceKeys.FLUID_ON, true)) result.style = BackgroundStyle.FLUID;
        result.motion = config.getBooleanValue(AppearanceKeys.GROOVE_ON, false) ? Motion.ROTATE : Motion.OFF;
        int blur = number(config, AppearanceKeys.GS_FACTOR_INDEX, 3);
        int shade = number(config, AppearanceKeys.DARKER_FACTOR_INDEX, 1);
        result.set(BLUR, config.getBooleanValue(AppearanceKeys.GS_ON, true)
                ? new int[]{10, 20, 40, 60, 80, 100}[MathUtil.clamp(blur, 0, 5)] : 0);
        result.set(OVERLAY, config.getBooleanValue(AppearanceKeys.DARKER_ON, true)
                ? 20 + 5 * MathUtil.clamp(shade, 0, 5) : 0);
        result.set(SATURATION, config.getBooleanValue(AppearanceKeys.VIBRANT_ON, true) ? 120 : 100);
        return result.set(ZOOM, 100).set(GRAIN, 0).set(VIGNETTE, 0);
    }
}
