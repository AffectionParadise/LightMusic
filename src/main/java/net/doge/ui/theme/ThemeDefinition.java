package net.doge.ui.theme;

import net.doge.util.core.math.MathUtil;
import java.awt.*;
import java.util.*;

import net.doge.ui.theme.color.OklabColor;

import static net.doge.ui.theme.color.ColorContrast.*;

// 持久化定义只保存用户选择，播放时动态生成的颜色不会写回主题
public class ThemeDefinition {
    public final String id, nameKey, image;
    public final ThemeMode mode;
    public final Color background;
    public final Map<String, Color> colors;
    public final double opacity;

    public ThemeDefinition(String id, String nameKey, String image, ThemeMode mode, Color bg, Map<String, Color> colors, double opacity) {
        this.id = id;
        this.nameKey = nameKey;
        this.image = image == null ? "" : image;
        this.mode = mode;
        this.background = bg;
        this.colors = Collections.unmodifiableMap(new LinkedHashMap<>(colors));
        this.opacity = MathUtil.clamp(opacity, .1, .9);
    }

    public ThemeColors resolve(boolean light, Color album, int source) {
        Map<String, Color> roles = new LinkedHashMap<>(colors);
        Color bg = background;
        if ((luminance(bg) > .4) != light) bg = mix(light ? new Color(0xF6F8FC) : new Color(0x151923), bg, .08);
        if (album != null && source != 0) {
            Color accent = new OklabColor(album).accent(light);
            if (source == 1) {
                bg = mix(light ? Color.WHITE : new Color(0x10131A), album, light ? .12 : .18);
            } else accent = new OklabColor(roles.getOrDefault("accent", accent)).blend(new OklabColor(accent), .75);
            roles.put("accent", accent);
            roles.put("lyricHighlight", accent);
            roles.put("played", accent);
            roles.put("spectrum", accent);
        }
        return new ThemeColors(bg, light, roles);
    }
}
