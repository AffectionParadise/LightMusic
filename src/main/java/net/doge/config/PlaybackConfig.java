package net.doge.config;

import com.alibaba.fastjson2.JSONObject;
import net.doge.playback.PlaybackPreferences;
import net.doge.playback.audio.AudioEffectSettings;
import net.doge.playback.engine.AudioOutputSettings;
import net.doge.playback.engine.MediaNetworkSettings;

import static net.doge.config.keys.NetworkKeys.*;
import static net.doge.config.keys.PlaybackKeys.*;

// 播放相关配置按模块解码。单个插件的参数异常不会阻止音频输出和网络设置加载。
public final class PlaybackConfig {
    public final AudioEffectSettings effects;
    public final PlaybackPreferences preferences;
    public final MediaNetworkSettings network;
    public final AudioOutputSettings output;
    public final double speed, videoSpeed, position;

    public PlaybackConfig(AudioEffectSettings effects, PlaybackPreferences preferences, MediaNetworkSettings network,
                          AudioOutputSettings output, double speed, double videoSpeed, double position) {
        this.effects = effects;
        this.preferences = preferences;
        this.network = network;
        this.output = output;
        this.speed = speed;
        this.videoSpeed = videoSpeed;
        this.position = preferences.rememberPosition && Double.isFinite(position) ? Math.max(0, position) : 0;
    }

    public static PlaybackConfig read(JSONObject data) {
        return new PlaybackConfig(
                ConfigValues.read(AUDIO_EFFECTS, () -> {
                    JSONObject saved = data.getJSONObject(AUDIO_EFFECTS);
                    return saved != null ? AudioEffectSettings.fromJson(saved) :
                            AudioEffectSettings.fromLegacy(data.getDoubleValue(BALANCE), data.getIntValue(EQUALIZER),
                                    data.getJSONArray(EQUALIZER_DATA));
                }, AudioEffectSettings::new),
                ConfigValues.read(PLAYBACK_PREFERENCES, () -> PlaybackPreferences.fromJson(data.getJSONObject(PLAYBACK_PREFERENCES)),
                        PlaybackPreferences::new),
                ConfigValues.read(MEDIA_NETWORK, () -> MediaNetworkSettings.fromJson(data.getJSONObject(MEDIA_NETWORK)),
                        () -> MediaNetworkSettings.fromJson(null)),
                ConfigValues.read(AUDIO_OUTPUT, () -> AudioOutputSettings.fromJson(data.getJSONObject(AUDIO_OUTPUT)),
                        AudioOutputSettings::new),
                ConfigValues.speed(data, SPEED), ConfigValues.speed(data, VIDEO_SPEED),
                ConfigValues.read(PLAYBACK_POSITION, () -> data.getDoubleValue(PLAYBACK_POSITION), () -> 0d));
    }

    public void write(JSONObject data) {
        data.put(SPEED, speed);
        data.put(VIDEO_SPEED, videoSpeed);
        data.put(AUDIO_EFFECTS, effects.toJson());
        data.put(PLAYBACK_PREFERENCES, preferences.toJson());
        data.put(MEDIA_NETWORK, network.toJson());
        data.put(AUDIO_OUTPUT, output.toJson());
        data.put(PLAYBACK_POSITION, position);
    }
}
