package net.doge.ui.theme;

import java.awt.*;
import java.util.*;

import net.doge.ui.theme.color.OklabColor;

import static net.doge.ui.theme.color.ColorContrast.*;

// 每次解析生成一份只读调色板，组件不需要自行判断深浅色
public final class ThemeColors {
    public final boolean light;
    public final Color background, surface, elevated, overlay, border, divider;
    public final Color text, secondary, tertiary, disabled, onAccent;
    public final Color accent, hoverAccent, pressedAccent, focus, hover, pressed, selection, selectionText;
    public final Color textSelection, selectedText, icon, playing, lyric, active, highlight, subLyric, glow;
    public final Color track, buffered, played, spectrum, favorite, success, warning, error, info, scroll, slider;
    public static final String[] ROLES = {
            "accent", "textPrimary", "lyricHighlight", "surface", "elevated", "overlay", "border", "divider",
            "textSecondary", "textTertiary", "disabled", "onAccent", "hoverAccent", "pressedAccent", "focus",
            "hover", "pressed", "selection", "selectionText", "textSelection", "selectedText", "icon",
            "playing", "lyric", "lyricActive", "subLyric", "glow", "track", "buffered", "played", "spectrum",
            "favorite", "success", "warning", "error", "info", "scroll", "slider"
    };
    private final Map<String, Color> values = new LinkedHashMap<>();

    public ThemeColors(Color bg, boolean light, Map<String, Color> overrides) {
        this.light = light;
        background = bg;
        Color base = light ? Color.BLACK : Color.WHITE;
        values.putAll(overrides);
        surface = role("surface", mix(bg, base, light ? .045 : .065));
        elevated = role("elevated", mix(bg, base, light ? .08 : .11));
        overlay = role("overlay", mix(bg, light ? Color.WHITE : Color.BLACK, .24));
        border = role("border", mix(bg, base, .22));
        divider = role("divider", mix(bg, base, .14));
        text = legible("textPrimary", light ? new Color(0x20252D) : new Color(0xF2F5FA), bg, 7);
        secondary = legible("textSecondary", mix(bg, text, .77), bg, 4.5);
        tertiary = legible("textTertiary", mix(bg, text, .62), bg, 4.5);
        disabled = role("disabled", mix(bg, text, .42));
        accent = legible("accent", light ? new Color(0x2868C7) : new Color(0x85B9FF), bg, 4.5);
        onAccent = legible("onAccent", readable(accent), accent, 4.5);
        hoverAccent = role("hoverAccent", mix(accent, base, .16));
        pressedAccent = role("pressedAccent", mix(accent, bg, .18));
        focus = legible("focus", accent, bg, 3);
        hover = role("hover", alpha(text, .08));
        pressed = role("pressed", alpha(text, .14));
        selection = role("selection", alpha(accent, light ? .14 : .19));
        selectionText = legible("selectionText", text, composite(selection, bg), 4.5);
        textSelection = role("textSelection", accent);
        selectedText = legible("selectedText", onAccent, textSelection, 4.5);
        icon = legible("icon", mix(text, secondary, .25), bg, 3);
        playing = legible("playing", accent, bg, 4.5);
        lyric = legible("lyric", secondary, bg, 4.5);
        active = legible("lyricActive", text, bg, 4.5);
        highlight = legible("lyricHighlight", accent, bg, 4.5);
        subLyric = legible("subLyric", secondary, bg, 4.5);
        glow = role("glow", highlight);
        track = role("track", alpha(text, .18));
        buffered = role("buffered", alpha(text, .43));
        played = legible("played", accent, bg, 3);
        spectrum = role("spectrum", accent);
        favorite = legible("favorite", new Color(light ? 0xBB305D : 0xFF88AA), bg, 3);
        success = legible("success", new Color(light ? 0x14714C : 0x79D9AA), bg, 4.5);
        warning = legible("warning", new Color(light ? 0x925800 : 0xFFD080), bg, 4.5);
        error = legible("error", new Color(light ? 0xBD2535 : 0xFF9292), bg, 4.5);
        info = legible("info", new Color(light ? 0x205BB0 : 0x8DC8FF), bg, 4.5);
        scroll = role("scroll", secondary);
        slider = role("slider", accent);
    }

    private Color role(String key, Color fallback) {
        return values.computeIfAbsent(key, ignored -> fallback);
    }

    private Color legible(String key, Color fallback, Color surface, double min) {
        Color result = ensure(new Color(role(key, fallback).getRGB()), surface, min);
        values.put(key, result);
        return result;
    }

    public Color get(String role) {
        return values.get(role);
    }

    public ThemeColors transitionTo(ThemeColors target, double progress) {
        Map<String, Color> blended = new HashMap<>();
        for (String key : ROLES) blended.put(key, interpolate(get(key), target.get(key), progress));
        return new ThemeColors(interpolate(background, target.background, progress), target.light, blended);
    }

    private static Color interpolate(Color a, Color b, double progress) {
        if (a.equals(b)) return a;
        Color opaque = new OklabColor(a).blend(new OklabColor(b), progress);
        return alpha(opaque, (a.getAlpha() + progress * (b.getAlpha() - a.getAlpha())) / 255);
    }
}
