package net.doge.ui.theme.resource;

import com.alibaba.fastjson2.JSONObject;
import net.doge.ui.theme.*;
import net.doge.ui.theme.color.ColorContrast;

import java.awt.*;
import java.util.*;

import static net.doge.ui.theme.color.ColorContrast.*;

public final class ThemeSerializer {
    public static JSONObject encode(Theme theme) {
        JSONObject colors = new JSONObject();
        theme.colors.forEach((key, value) -> colors.put(key, hex(value) +
                (value.getAlpha() == 255 ? "" : String.format("%02X", value.getAlpha()))));
        return JSONObject.of("version", 2, "id", theme.id, "nameKey", theme.nameKey, "image", theme.image,
                "mode", theme.mode.name(), "background", hex(theme.background), "colors", colors, "opacity", theme.opacity);
    }

    public static ThemeMode mode(String name, ThemeMode fallback) {
        if (name != null) for (ThemeMode mode : ThemeMode.values()) if (mode.name().equals(name)) return mode;
        return fallback;
    }

    public static Theme decode(JSONObject json, String id, String image) {
        Map<String, Color> colors = new LinkedHashMap<>();
        JSONObject roles = json.getJSONObject("colors");
        if (roles != null) for (String key : ThemeColors.ROLES) {
            String value = roles.getString(key);
            if (value == null) continue;
            if (value.matches("#[a-fA-F0-9]{8}"))
                colors.put(key, alpha(parse(value.substring(0, 7), Color.WHITE), Integer.parseInt(value.substring(7), 16) / 255d));
            else if (parse(value, null) != null) colors.put(key, parse(value, null));
        }
        String name = json.getString("nameKey");
        if (name == null || name.trim().isEmpty() || name.length() > 100)
            throw new IllegalArgumentException("Invalid theme name");
        double opacity = json.containsKey("opacity") ? json.getDoubleValue("opacity") : .42;
        return new Theme(id, name, image, mode(json.getString("mode"), ThemeMode.AUTO),
                parse(json.getString("background"), new Color(0x151A23)), colors, Double.isFinite(opacity) ? opacity : .42);
    }

    // 保留旧版主题的逐项颜色，缺项由调色板推导
    public static Theme legacy(JSONObject json, String id) {
        String[] keys = {"text", "selected", "fore", "lyric", "highlight", "timeBar", "icon", "scrollBar", "slider", "spectrum"};
        String[] roles = {"textPrimary", "accent", "hover", "lyric", "lyricHighlight", "played", "icon", "scroll", "slider", "spectrum"};
        Map<String, Color> colors = new LinkedHashMap<>();
        for (int i = 0; i < keys.length; i++) {
            Color c = parse(json.getString(keys[i] + "Color"), null);
            if (c != null) colors.put(roles[i], i == 2 ? alpha(c, .08) : c);
        }
        boolean light = ColorContrast.luminance(colors.getOrDefault("textPrimary", Color.WHITE)) < .18;
        Color bg = parse(json.getString("bgColor"), light ? new Color(0xf4f6fa) : new Color(0x151a23));
        return new Theme(id, json.getString("name"), json.getString("imgKey"), light ? ThemeMode.LIGHT : ThemeMode.DARK, bg, colors, .42);
    }
}
