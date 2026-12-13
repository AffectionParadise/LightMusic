package net.doge.playback.audio;

import net.doge.i18n.I18n;
import net.doge.infra.image.ScaleUtil;

/**
 * @author Doge
 * @description 频谱参数
 * @date 2020/12/14
 */
public class SpectrumConstants {
    public static final String[] NAMES = I18n.options(() -> new String[]{
            I18n.getText("spectrum.flat"),
            I18n.getText("spectrum.lifted"),
            I18n.getText("spectrum.polyline"),
            I18n.getText("spectrum.curve"),
            I18n.getText("spectrum.summit"),
            I18n.getText("spectrum.wave"),
            I18n.getText("spectrum.mirroredPeaks"),
            I18n.getText("spectrum.mirroredWave")
    });
    // 平地式
    public static final int GROUND = 0;
    // 悬空式
    public static final int ABOVE = 1;
    // 线段式
    public static final int LINE = 2;
    // 曲线式
    public static final int CURVE = 3;
    // 山峰式
    public static final int HILL = 4;
    // 波浪式
    public static final int WAVE = 5;
    // 对称山峰式
    public static final int SYM_HILL = 6;
    // 对称波浪式
    public static final int SYM_WAVE = 7;

    // 频谱带数量
    public static final int NUM_BANDS = 512;
    // 更新频谱时间间隔(s)
    public static final double UPDATE_INTERVAL = 0.040;
    public static final int ANALYSIS_BANDS = 96;
    public static final String[] STYLE_IDS = {"ground", "above", "line", "curve", "hill", "wave", "mirrorHill", "mirrorWave"};

    // 兼容旧版数字索引与新配置的稳定名称。
    public static int styleIndex(Object value) {
        for (int i = 0; i < STYLE_IDS.length; i++)
            if (STYLE_IDS[i].equals(value) || String.valueOf(i).equals(String.valueOf(value))) return i;
        return GROUND;
    }
    // 频谱阈值
    public static final int THRESHOLD = -80;
    // UI 更新频谱 Timer 时间间隔(ms)
    public static final int TIMER_INTERVAL = 16;
    // 进度条上方频谱的默认高度
    public static final int VIEW_HEIGHT = ScaleUtil.scale(38);
    // 频谱每条宽度
    public static final int BAR_WIDTH = ScaleUtil.scale(4);
    // 频谱条与条之间的间距
    public static final int BAR_GAP = ScaleUtil.scale(2);
}
