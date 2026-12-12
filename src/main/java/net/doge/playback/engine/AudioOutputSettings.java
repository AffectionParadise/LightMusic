package net.doge.playback.engine;

import com.alibaba.fastjson2.JSONObject;
import net.doge.util.core.math.MathUtil;

import java.util.Objects;

/**
 * 输出设备及格式偏好，自动档由 GStreamer 协商。
 */
public final class AudioOutputSettings {
    public enum Mode {AUTO, WASAPI, EXCLUSIVE}

    public final String deviceId;
    public final Mode mode;
    public final int rate, bits, resampleQuality;
    public final boolean lowLatency, bypass;

    public AudioOutputSettings() {
        this("", Mode.AUTO, 0, 0, 4, false, false);
    }

    public AudioOutputSettings(String deviceId, Mode mode, int rate, int bits, int resampleQuality,
                               boolean lowLatency, boolean bypass) {
        this.deviceId = deviceId == null ? "" : deviceId;
        this.mode = mode;
        this.rate = rate >= 8000 && rate <= 192000 ? rate : 0;
        this.bits = bits == 16 || bits == 24 || bits == 32 ? bits : 0;
        this.resampleQuality = MathUtil.clamp(resampleQuality, 0, 10);
        this.lowLatency = lowLatency;
        this.bypass = bypass;
    }

    public AudioOutputSettings withDevice(String id) {
        return new AudioOutputSettings(id, mode, rate, bits, resampleQuality, lowLatency, bypass);
    }

    public AudioOutputSettings shared() {
        return withMode(Mode.WASAPI);
    }

    public AudioOutputSettings withAutomaticFormat() {
        return new AudioOutputSettings(deviceId, mode, 0, 0, resampleQuality, lowLatency, bypass);
    }

    public AudioOutputSettings withMode(Mode value) {
        return new AudioOutputSettings(deviceId, value, rate, bits, resampleQuality, lowLatency, bypass);
    }

    public AudioOutputSettings automatic() {
        return new AudioOutputSettings("", Mode.AUTO, 0, 0, 4, false, bypass);
    }

    public String caps() {
        String caps = "audio/x-raw";
        if (rate != 0) caps += ",rate=" + rate;
        if (bits == 24) caps += ",format=(string){S24LE,S24_32LE}";
        else if (bits == 32) caps += ",format=(string){S32LE,F32LE}";
        else if (bits != 0) caps += ",format=S" + bits + "LE";
        return caps;
    }

    public JSONObject toJson() {
        return JSONObject.of("device", deviceId, "mode", mode.name(), "rate", rate, "bits", bits,
                "quality", resampleQuality, "lowLatency", lowLatency, "bypass", bypass);
    }

    public static AudioOutputSettings fromJson(JSONObject config) {
        if (config == null) return new AudioOutputSettings();
        Mode mode = Mode.AUTO;
        try {
            mode = Mode.valueOf(config.getString("mode", "AUTO"));
        } catch (IllegalArgumentException ignored) {
        }
        return new AudioOutputSettings(config.getString("device"), mode, config.getIntValue("rate"),
                config.getIntValue("bits"), config.getIntValue("quality", 4),
                config.getBooleanValue("lowLatency"), config.getBooleanValue("bypass"));
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof AudioOutputSettings)) return false;
        AudioOutputSettings output = (AudioOutputSettings) other;
        return mode == output.mode && rate == output.rate && bits == output.bits && resampleQuality == output.resampleQuality
                && lowLatency == output.lowLatency && bypass == output.bypass && deviceId.equals(output.deviceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(deviceId, mode, rate, bits, resampleQuality, lowLatency, bypass);
    }
}
