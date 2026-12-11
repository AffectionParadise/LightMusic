package net.doge.constant.core.player;

import net.doge.constant.core.lang.I18n;

import java.util.Arrays;
import java.util.Locale;

/**
 * 十段均衡器的内置预设，按音乐类型和调音用途排列。
 */
public enum EqualizerData {
    FLAT("effectsEqFlat", 0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
    POP("pop", 1, 3, 2, 0, -1, 0, 2, 2, 1, 1),
    ROCK("rock", 1, 2, 3, 1, -2, -1, 1, 4, 3, 0),
    METAL("effectsEqMetal", 0, 1, 2, 0, -3, -1, 3, 4, 1, -1),
    ELECTRONIC("electronic", 3, 4, 2, -1, -2, 0, 1, 2, 3, 2),
    DANCE("dance", 1, 4, 3, 0, -2, -1, 0, 1, 2, 1),
    RAP("rap", 3, 4, 1, -2, -1, 0, 2, 2, 0, -1),
    RNB("effectsEqRnb", 2, 4, 2, 0, -1, 0, 1, 1, 0, 0),
    JAZZ("jazz", 0, 2, 2, 1, 0, 0, 1, 2, 2, 1),
    BLUES("blue", 0, 1, 2, 2, 0, 0, 2, 1, 0, -1),
    CLASSICAL("classic", 0, 0, 1, 0, -1, 0, 0, 1, 2, 1),
    ACOUSTIC("effectsEqAcoustic", -2, 0, 1, 0, -1, 0, 2, 2, 1, 0),
    FOLK("folk", -1, 0, 1, 2, 0, 1, 2, 1, 0, 0),
    COUNTRY("country", 0, 1, 2, 0, -1, 0, 2, 2, 1, 0),
    CHINESE("chinese", -1, 0, 1, 0, 0, 1, 2, 1, 2, 1),
    ACG("acg", 1, 2, 1, -1, -1, 0, 2, 2, 3, 2),
    VOCAL("vocal", -3, -2, -1, -1, 0, 2, 3, 3, 0, -1),
    DIALOGUE("effectsEqDialogue", -6, -5, -3, -2, 0, 2, 4, 3, -1, -3),
    BASS_BOOST("bassBoost", 5, 5, 3, 1, 0, 0, 0, 0, 0, 0),
    BASS_CUT("effectsEqBassCut", -6, -5, -3, -1, 0, 0, 0, 0, 0, 0),
    TREBLE_BOOST("effectsEqTrebleBoost", 0, 0, 0, 0, 0, 0, 1, 2, 4, 4),
    TREBLE_CUT("effectsEqTrebleCut", 0, 0, 0, 0, 0, 0, -1, -2, -4, -5),
    LOUDNESS("effectsEqLoudness", 4, 4, 2, 0, -1, -1, 0, 1, 3, 3);

    public static final int BAND_NUM = 10;
    private static final EqualizerData[] LEGACY_ORDER = {
            FLAT, POP, DANCE, null, BLUES, CLASSICAL, JAZZ, null, ELECTRONIC, ROCK, COUNTRY, VOCAL,
            ACG, null, CHINESE, FOLK, RAP, null, null, null, TREBLE_BOOST, null, BASS_BOOST,
            LOUDNESS, BASS_BOOST, BASS_BOOST, null, null, null, TREBLE_CUT, null, null
    };

    private final String id = name().toLowerCase(Locale.ROOT);
    private final String labelKey;
    private final double[] gains;

    EqualizerData(String labelKey, double... gains) {
        this.labelKey = labelKey;
        this.gains = gains;
    }

    public String getId() {
        return id;
    }

    public String getLabel() {
        return I18n.getText(labelKey);
    }

    public double[] getGains() {
        return gains.clone();
    }

    // 只有曲线一致时才显示内置预设名称
    public boolean matches(double[] values) {
        return Arrays.equals(gains, values);
    }

    public static EqualizerData find(String id) {
        for (EqualizerData preset : values()) if (preset.id.equals(id)) return preset;
        return null;
    }

    // 旧配置按下拉框位置存储，迁移时按原始顺序识别
    public static EqualizerData fromLegacyIndex(int index) {
        return index >= 0 && index < LEGACY_ORDER.length ? LEGACY_ORDER[index] : null;
    }
}
