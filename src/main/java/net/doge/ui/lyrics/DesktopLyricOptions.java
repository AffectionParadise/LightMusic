package net.doge.ui.lyrics;

import com.alibaba.fastjson2.JSONObject;
import net.doge.config.ConfigValues;
import net.doge.config.keys.LyricKeys;

// 桌面视图的独立选项，原有字号、置顶、透明度等键继续兼容旧配置。
public final class DesktopLyricOptions {
    public static final int SINGLE = 0, BILINGUAL = 1, SING_ALONG = 2;
    public static final int CLEAR = 0, SOFT = 1, CONTRAST = 2;
    public int layout, background, alignment = 1, backingOpacity = 65;
    public boolean simulate = true, hideForVideo = true, keepTitle, countdown;
    int width;
    String screen = "";
    int x = 5000, y = 10000;

    // 缺失或损坏的设置只回退相应字段。
    public void load(JSONObject config) {
        Object value = config.get(LyricKeys.DESKTOP_VIEW);
        JSONObject data = value instanceof JSONObject ? (JSONObject) value : new JSONObject();
        layout = ConfigValues.index(data, "layout", SINGLE, 3);
        background = ConfigValues.index(data, "background", CLEAR, 3);
        alignment = ConfigValues.index(data, "alignment", 1, 3);
        backingOpacity = ConfigValues.bounded(data, "backingOpacity", 65, 10, 100);
        simulate = ConfigValues.flag(data, "simulate", true);
        hideForVideo = ConfigValues.flag(data, "hideForVideo", true);
        keepTitle = ConfigValues.flag(data, "keepTitle", false);
        countdown = ConfigValues.flag(data, "countdown", false);
        width = ConfigValues.bounded(data, "width", 0, 0, 32768);
        screen = data.get("screen") instanceof String ? data.getString("screen") : "";
        x = ConfigValues.bounded(data, "x", 5000, 0, 10000);
        y = ConfigValues.bounded(data, "y", 10000, 0, 10000);
    }

    // 位置按可移动距离的万分比保存，分辨率改变后仍可还原。
    public void save(JSONObject config) {
        JSONObject data = new JSONObject();
        data.put("layout", layout);
        data.put("background", background);
        data.put("alignment", alignment);
        data.put("backingOpacity", backingOpacity);
        data.put("simulate", simulate);
        data.put("hideForVideo", hideForVideo);
        data.put("keepTitle", keepTitle);
        data.put("countdown", countdown);
        data.put("width", width);
        data.put("screen", screen);
        data.put("x", x);
        data.put("y", y);
        config.put(LyricKeys.DESKTOP_VIEW, data);
    }
}
