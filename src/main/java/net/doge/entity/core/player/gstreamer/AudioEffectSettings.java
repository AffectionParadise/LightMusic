package net.doge.entity.core.player.gstreamer;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.constant.core.config.ConfigConstants;
import net.doge.constant.core.player.EqualizerData;
import net.doge.util.core.math.MathUtil;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 可持久化的音效参数，界面编辑后向媒体线程提交独立快照。
 */
public final class AudioEffectSettings {
    public enum Parameter {
        ENABLED(1), PITCH(-12, 12, 0), TAPE(0),
        EQUALIZER(0), BALANCE(-100, 100, 0), STEREO(0, 100, 0), MONO(0),
        KARAOKE(0, 100, 0), ECHO(0, 60, 0), ECHO_DELAY(200, 900, 300), ECHO_FEEDBACK(0, 65, 25),
        REVERB(0, 45, 0), REVERB_ROOM(18, 95, 45), REVERB_FEEDBACK(0, 65, 36),
        REPLAY_GAIN(0), ALBUM_GAIN(1), COMPRESSOR(0), THRESHOLD(-36, -3, -18), RATIO(100, 800, 250),
        LIMITER(0), HIGH_PASS(0), HIGH_PASS_HZ(20, 4000, 80), LOW_PASS(0), LOW_PASS_HZ(500, 20000, 12000), FIR(0);

        public final int min;
        public final int max;
        private final int initial;

        Parameter(int initial) {
            this(0, 1, initial);
        }

        Parameter(int min, int max, int initial) {
            this.min = min;
            this.max = max;
            this.initial = initial;
        }
    }

    public static final int[] GRAPHIC_FREQUENCIES = {29, 59, 119, 237, 474, 947, 1895, 3790, 7579, 15159};
    public static final int PARAMETRIC_BANDS = 5;
    public static final int MAX_TAPS = 257;
    public static final String USER_PRESET = "user:";

    private final EnumMap<Parameter, Integer> values = new EnumMap<>(Parameter.class);
    private String preset = EqualizerData.FLAT.getId();
    private Equalizer equalizer = new Equalizer();
    private final Map<String, Equalizer> presets = new LinkedHashMap<>();
    private double[] fir = {1};
    private int firLatency;

    public int get(Parameter parameter) {
        return values.getOrDefault(parameter, parameter.initial);
    }

    public void set(Parameter parameter, int value) {
        values.put(parameter, MathUtil.clamp(value, parameter.min, parameter.max));
    }

    public boolean enabled(Parameter parameter) {
        return get(parameter) != 0;
    }

    public String getPreset() {
        return preset;
    }

    public void setPreset(String preset) {
        this.preset = preset;
    }

    public Equalizer getEqualizer() {
        return equalizer;
    }

    public Map<String, Equalizer> getPresets() {
        return presets;
    }

    public void loadPreset(Equalizer preset) {
        equalizer = preset.copy();
    }

    public void resetEqualizer() {
        Arrays.fill(equalizer.gains, 0);
        Arrays.fill(equalizer.parametricGains, 0);
        preset = "";
    }

    public double[] getFir() {
        return fir.clone();
    }

    public int getFirLatency() {
        return firLatency;
    }

    /**
     * 更新 FIR 前校验所有系数及延迟，失败时保留当前滤波器。
     */
    public void setFir(double[] coefficients, int latency) {
        if (coefficients.length < 1 || coefficients.length > MAX_TAPS || latency < 0 || latency >= coefficients.length)
            throw new IllegalArgumentException("Invalid FIR length or latency");
        double sum = 0;
        for (double coefficient : coefficients) {
            if (!Double.isFinite(coefficient) || Math.abs(coefficient) > 4)
                throw new IllegalArgumentException("Invalid FIR coefficient");
            sum += Math.abs(coefficient);
        }
        if (sum == 0 || sum > 16) throw new IllegalArgumentException("Invalid FIR gain");
        fir = coefficients.clone();
        firLatency = latency;
    }

    // 恢复处理参数，用户保存的均衡器预设仍可选用
    public void reset() {
        values.clear();
        equalizer = new Equalizer();
        preset = EqualizerData.FLAT.getId();
        setFir(new double[]{1}, 0);
    }

    public AudioEffectSettings snapshot() {
        AudioEffectSettings copy = new AudioEffectSettings();
        copy.values.putAll(values);
        copy.equalizer = equalizer.copy();
        copy.fir = fir.clone();
        copy.firLatency = firLatency;
        return copy;
    }

    public JSONObject toJson() {
        JSONObject parameters = new JSONObject();
        values.forEach((key, value) -> parameters.put(key.name(), value));
        JSONObject saved = new JSONObject();
        presets.forEach((name, eq) -> saved.put(name, eq.toJson()));
        return JSONObject.of("parameters", parameters, "equalizer", equalizer.toJson(), "preset", preset,
                "presets", saved, "fir", fir, "firLatency", firLatency);
    }

    public static AudioEffectSettings fromJson(JSONObject saved, JSONObject legacy) {
        AudioEffectSettings result = new AudioEffectSettings();
        if (saved == null) {
            if (legacy == null) return result;
            result.set(Parameter.BALANCE, (int) Math.round(legacy.getDoubleValue(ConfigConstants.BALANCE) * 100));
            EqualizerData preset = EqualizerData.fromLegacyIndex(legacy.getIntValue(ConfigConstants.EQUALIZER));
            JSONArray gains = legacy.getJSONArray(ConfigConstants.EQUALIZER_DATA);
            if (gains == null && preset != null) result.equalizer.setGraphic(preset.getGains());
            readArray(gains, result.equalizer.gains, -12, 12);
            result.keepMatchingPreset(preset);
            result.set(Parameter.EQUALIZER, Arrays.stream(result.equalizer.gains).anyMatch(gain -> gain != 0) ? 1 : 0);
            return result;
        }
        JSONObject parameters = saved.getJSONObject("parameters");
        if (parameters != null) for (Parameter parameter : Parameter.values()) {
            if (parameters.containsKey(parameter.name()))
                result.set(parameter, parameters.getIntValue(parameter.name()));
        }
        result.equalizer = Equalizer.fromJson(saved.getJSONObject("equalizer"));
        JSONObject presets = saved.getJSONObject("presets");
        if (presets != null)
            presets.keySet().forEach(name -> result.presets.put(name, Equalizer.fromJson(presets.getJSONObject(name))));
        result.restorePreset(saved.getString("preset"));
        JSONArray fir = saved.getJSONArray("fir");
        if (fir != null && fir.size() <= MAX_TAPS) {
            double[] coefficients = new double[fir.size()];
            for (int i = 0; i < coefficients.length; i++) coefficients[i] = fir.getDoubleValue(i);
            try {
                result.setFir(coefficients, saved.getIntValue("firLatency"));
            } catch (IllegalArgumentException invalid) {
                result.set(Parameter.FIR, 0);
            }
        }
        return result;
    }

    // 迁移旧索引和已移除的预设时保留当前频段数据，重调过的曲线显示为自定义
    private void restorePreset(String id) {
        if (id == null || id.isEmpty()) {
            preset = "";
        } else if (id.startsWith(USER_PRESET)) {
            preset = presets.containsKey(id.substring(USER_PRESET.length())) ? id : "";
        } else {
            EqualizerData selected = EqualizerData.find(id);
            if (selected == null && id.length() <= 2 && id.chars().allMatch(c -> c >= '0' && c <= '9'))
                selected = EqualizerData.fromLegacyIndex(Integer.parseInt(id));
            keepMatchingPreset(selected);
        }
    }

    private void keepMatchingPreset(EqualizerData selected) {
        preset = selected != null && !equalizer.parametric && selected.matches(equalizer.gains) ? selected.getId() : "";
    }

    private static void readArray(JSONArray source, double[] dest, double min, double max) {
        if (source == null) return;
        for (int i = 0; i < Math.min(source.size(), dest.length); i++) {
            double value = source.getDoubleValue(i);
            if (Double.isFinite(value)) dest[i] = MathUtil.clamp(value, min, max);
        }
    }

    /**
     * 一套互斥的十段与参数均衡器设置。
     */
    public static final class Equalizer {
        public boolean parametric;
        public final double[] gains = new double[GRAPHIC_FREQUENCIES.length];
        public final double[] frequencies = {80, 250, 1000, 4000, 12000};
        public final double[] bandwidths = {80, 200, 800, 2500, 6000};
        public final double[] parametricGains = new double[PARAMETRIC_BANDS];

        public void setGraphic(double[] values) {
            parametric = false;
            for (int i = 0; i < Math.min(gains.length, values.length); i++)
                gains[i] = Double.isFinite(values[i]) ? MathUtil.clamp(values[i], -12, 12) : 0;
        }

        public Equalizer copy() {
            Equalizer copy = new Equalizer();
            copy.parametric = parametric;
            System.arraycopy(gains, 0, copy.gains, 0, gains.length);
            System.arraycopy(frequencies, 0, copy.frequencies, 0, frequencies.length);
            System.arraycopy(bandwidths, 0, copy.bandwidths, 0, bandwidths.length);
            System.arraycopy(parametricGains, 0, copy.parametricGains, 0, parametricGains.length);
            return copy;
        }

        private JSONObject toJson() {
            return JSONObject.of("parametric", parametric, "gains", gains, "frequencies", frequencies,
                    "bandwidths", bandwidths, "parametricGains", parametricGains);
        }

        private static Equalizer fromJson(JSONObject source) {
            Equalizer result = new Equalizer();
            if (source == null) return result;
            result.parametric = source.getBooleanValue("parametric");
            readArray(source.getJSONArray("gains"), result.gains, -12, 12);
            readArray(source.getJSONArray("frequencies"), result.frequencies, 20, 20000);
            readArray(source.getJSONArray("bandwidths"), result.bandwidths, 10, 20000);
            readArray(source.getJSONArray("parametricGains"), result.parametricGains, -12, 12);
            return result;
        }
    }
}
