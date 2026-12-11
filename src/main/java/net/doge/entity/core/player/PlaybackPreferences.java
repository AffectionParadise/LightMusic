package net.doge.entity.core.player;

import com.alibaba.fastjson2.JSONObject;
import net.doge.util.core.math.MathUtil;

import java.util.Objects;

/**
 * 控制自动切歌、淡化和启动时恢复的播放设置。
 */
public final class PlaybackPreferences {
    public enum Transition {NORMAL, GAPLESS, CROSSFADE}

    public final Transition transition;
    public final int fadeSeconds;
    public final boolean preload, smoothPause, fadeStop, rememberPosition, autoResume, keepEffects;

    public PlaybackPreferences() {
        this(Transition.NORMAL, 5, false, true, false, false, false, true);
    }

    public PlaybackPreferences(Transition transition, int fadeSeconds, boolean preload, boolean smoothPause,
                               boolean fadeStop, boolean rememberPosition, boolean autoResume, boolean keepEffects) {
        this.transition = transition;
        this.fadeSeconds = MathUtil.clamp(fadeSeconds, 1, 12);
        this.preload = preload;
        this.smoothPause = smoothPause;
        this.fadeStop = fadeStop;
        this.rememberPosition = rememberPosition;
        this.autoResume = autoResume;
        this.keepEffects = keepEffects;
    }

    public JSONObject toJson() {
        return JSONObject.of("transition", transition.name(), "fadeSeconds", fadeSeconds, "preload", preload,
                "smoothPause", smoothPause, "fadeStop", fadeStop, "rememberPosition", rememberPosition,
                "autoResume", autoResume, "keepEffects", keepEffects);
    }

    public static PlaybackPreferences fromJson(JSONObject config) {
        if (config == null) return new PlaybackPreferences();
        Transition transition = Transition.NORMAL;
        try {
            transition = Transition.valueOf(config.getString("transition", "NORMAL"));
        } catch (IllegalArgumentException ignored) {
        }
        return new PlaybackPreferences(transition, config.getIntValue("fadeSeconds", 5), config.getBooleanValue("preload"),
                config.getBooleanValue("smoothPause", true), config.getBooleanValue("fadeStop"),
                config.getBooleanValue("rememberPosition"), config.getBooleanValue("autoResume"),
                config.getBooleanValue("keepEffects", true));
    }

    @Override
    public boolean equals(Object value) {
        if (!(value instanceof PlaybackPreferences)) return false;
        PlaybackPreferences settings = (PlaybackPreferences) value;
        return transition == settings.transition && fadeSeconds == settings.fadeSeconds && preload == settings.preload
                && smoothPause == settings.smoothPause && fadeStop == settings.fadeStop && rememberPosition == settings.rememberPosition
                && autoResume == settings.autoResume && keepEffects == settings.keepEffects;
    }

    @Override
    public int hashCode() {
        return Objects.hash(transition, fadeSeconds, preload, smoothPause, fadeStop, rememberPosition, autoResume, keepEffects);
    }
}
