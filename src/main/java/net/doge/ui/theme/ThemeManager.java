package net.doge.ui.theme;

import net.doge.config.keys.AppearanceKeys;
import com.alibaba.fastjson2.*;
import net.doge.config.ConfigValues;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.color.*;
import net.doge.ui.theme.resource.*;
import net.doge.infra.log.LogUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

// 主题选择、预览与异步取色共用一次提交，过期请求不能覆盖较新的选择
public final class ThemeManager {
    public static ThemeMode mode = ThemeMode.THEME;
    public static int source = 2, folia, spectrum, glass = 1;
    public static boolean readable = true, reduceMotion, desktopIndependent;
    public static Color desktopText = new Color(0xF2F5FA), desktopAccent = new Color(0x83B9FF);
    private static final Set<String> favorites = new LinkedHashSet<>();
    private static final List<String> recent = new ArrayList<>();
    private static final Set<String> favoriteIds = Collections.unmodifiableSet(favorites);
    private static final List<String> recentIds = Collections.unmodifiableList(recent);

    public static Set<String> favorites() {
        return favoriteIds;
    }

    public static List<String> recent() {
        return recentIds;
    }

    public static void toggleFavorite(String id) {
        if (!favorites.add(id)) favorites.remove(id);
    }

    private static final List<Theme> themes = new ArrayList<>(Arrays.asList(ThemeRepository.presets()));
    private static final List<Theme> available = Collections.unmodifiableList(themes);
    private static volatile Theme displayed = themes.get(0);
    private static MainFrame frame;
    private static volatile Theme committed;
    private static Theme requested;
    private static final AtomicLong generation = new AtomicLong();
    private static final ThemeTransition transition = new ThemeTransition();
    private static volatile Color album;
    private static BufferedImage lastAlbum;
    private static boolean automaticLight, systemLight;
    private static boolean preview;
    private static final Map<String, JSONObject> legacy = new LinkedHashMap<>();

    // 预览只改变界面显示，配置保存与取消预览仍以 current() 为准。
    public static Theme displayed() {
        return displayed;
    }

    public static List<Theme> themes() {
        return available;
    }

    public static ThemeColors target() {
        return displayed.palette();
    }

    public static ThemeColors colors() {
        return transition.current(target());
    }

    public static Theme current() {
        return committed == null ? displayed : committed;
    }

    public static Color albumColor() {
        return album;
    }

    public static Theme byId(String id) {
        for (Theme theme : themes) if (theme.id.equals(id)) return theme;
        return null;
    }

    // 旧索引按原始顺序迁移一次，旧图片只读，编辑时再写入独立目录
    public static void load(JSONObject config) {
        ConfigValues.migrateThemeKeys(config);
        themes.removeIf(Theme::isCustom);
        legacy.clear();
        JSONObject options = ConfigValues.read("themeSettings", () -> config.getJSONObject("themeSettings"), JSONObject::new);
        if (options == null) options = new JSONObject();
        mode = ThemeSerializer.mode(options.getString("mode"), ThemeMode.THEME);
        source = ConfigValues.bounded(options, "source", 2, 0, 2);
        folia = ConfigValues.bounded(options, "folia", 0, 0, 2);
        spectrum = ConfigValues.bounded(options, "spectrum", 0, 0, 3);
        glass = ConfigValues.bounded(options, "glass", 1, 0, 2);
        readable = ConfigValues.flag(options, "readable", true);
        reduceMotion = ConfigValues.flag(options, "reduceMotion", false);
        desktopIndependent = ConfigValues.flag(options, "desktopIndependent", false);
        desktopText = ColorContrast.parse(options.getString("desktopText"), desktopText);
        desktopAccent = ColorContrast.parse(options.getString("desktopAccent"), desktopAccent);
        favorites.clear();
        recent.clear();
        for (Object id : ConfigValues.array(options, "favorites"))
            if (id instanceof String) favorites.add((String) id);
        for (Object id : ConfigValues.array(options, "recent"))
            if (id instanceof String) recent.add((String) id);
        JSONArray old = ConfigValues.array(config, AppearanceKeys.CUSTOM_THEMES);
        for (int i = 0; i < old.size(); i++) {
            try {
                JSONObject entry = old.getJSONObject(i);
                String id = entry.getString("themeId");
                if (id == null || !id.matches("custom-[0-9a-f-]{36}"))
                    id = "custom-" + UUID.nameUUIDFromBytes((i + "-" + entry.getString("name")).getBytes(StandardCharsets.UTF_8));
                if (byId(id) != null || entry.getString("name") == null) continue;
                Theme theme = ThemeSerializer.legacy(entry, id);
                themes.add(theme);
                entry.put("themeId", id);
                legacy.put(id, entry);
            } catch (RuntimeException ex) {
                LogUtil.error("读取旧主题失败", ex);
            }
        }
        for (Theme theme : ThemeRepository.load()) replace(theme);
        Theme selected = byId(config.getString("currentThemeId"));
        int index = ConfigValues.integer(config, AppearanceKeys.CURRENT_THEME_INDEX, 0);
        if (selected == null)
            selected = config.containsKey("currentThemeId") || index < 0 || index >= themes.size() ? themes.get(0) : themes.get(index);
        committed = selected;
    }

    public static void save(JSONObject config) {
        Theme active = current();
        config.put("currentThemeId", active.id);
        config.put(AppearanceKeys.CURRENT_THEME_INDEX, Math.max(0, themes.indexOf(active)));
        config.put(AppearanceKeys.CUSTOM_THEMES, new JSONArray(legacy.values()));
        config.put("themeSettings", JSONObject.of("mode", mode.name(), "source", source, "spectrum", spectrum,
                "folia", folia, "glass", glass, "readable", readable, "reduceMotion", reduceMotion,
                "desktopIndependent", desktopIndependent, "desktopText", ColorContrast.hex(desktopText),
                "desktopAccent", ColorContrast.hex(desktopAccent), "favorites", new ArrayList<>(favorites),
                "recent", new ArrayList<>(recent)));
    }

    public static void replace(Theme theme) {
        Theme old = byId(theme.id);
        if (old == null) themes.add(theme);
        else themes.set(themes.indexOf(old), theme);
        legacy.remove(theme.id);
        if (committed == old && old != null) committed = theme;
    }

    public static void remove(Theme theme) {
        if (!theme.isCustom()) return;
        themes.remove(theme);
        favorites.remove(theme.id);
        recent.remove(theme.id);
        legacy.remove(theme.id);
        if (current() == theme) apply(themes.get(0));
        else if (requested == theme) cancelPreview();
    }

    public static void install(MainFrame owner) {
        if (!SwingUtilities.isEventDispatchThread()) {
            try {
                SwingUtilities.invokeAndWait(() -> install(owner));
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } catch (java.lang.reflect.InvocationTargetException ex) {
                throw new IllegalStateException(ex.getCause());
            }
            return;
        }
        frame = owner;
        systemLight = systemIsLight();
        Toolkit.getDefaultToolkit().addPropertyChangeListener("win.dwm.colorizationColor", e -> checkSystemMode());
        Toolkit.getDefaultToolkit().addPropertyChangeListener("apple.awt.application.appearance", e -> checkSystemMode());
        owner.addWindowFocusListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowGainedFocus(java.awt.event.WindowEvent e) {
                checkSystemMode();
            }
        });
        if (!current().hasImg()) owner.applyTheme(colors());
        apply(current());
    }

    private static void checkSystemMode() {
        if (mode != ThemeMode.SYSTEM && !(mode == ThemeMode.THEME && current().mode == ThemeMode.SYSTEM)) return;
        boolean light = systemIsLight();
        if (light != systemLight) {
            systemLight = light;
            request(requested == null ? current() : requested, preview);
        }
    }

    public static boolean systemIsLight() {
        if (com.sun.jna.Platform.isWindows()) try {
            com.sun.jna.Function read = com.sun.jna.Function.getFunction("Advapi32", "RegGetValueW", com.sun.jna.Function.ALT_CONVENTION);
            int[] result = {1};
            int status = read.invokeInt(new Object[]{com.sun.jna.Pointer.createConstant((long) 0x80000001),
                    new com.sun.jna.WString("Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize"),
                    new com.sun.jna.WString("AppsUseLightTheme"), 16, null, result, new int[]{4}});
            if (status == 0) return result[0] != 0;
        } catch (RuntimeException | LinkageError ignored) {
        }
        Object appearance = Toolkit.getDefaultToolkit().getDesktopProperty("apple.awt.application.appearance");
        String gtk = System.getenv("GTK_THEME");
        if (appearance != null || gtk != null)
            return !String.valueOf(appearance != null ? appearance : gtk).toLowerCase(Locale.ROOT).contains("dark");
        return ColorContrast.luminance(SystemColor.window) > .4;
    }

    public static void apply(Theme theme) {
        request(theme, false);
    }

    public static void preview(Theme theme) {
        if (theme != requested) request(theme, true);
    }

    public static void cancelPreview() {
        if (preview) request(current(), false);
    }

    public static void refresh() {
        request(current(), false);
    }

    private static void request(Theme theme, boolean temporary) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> request(theme, temporary));
            return;
        }
        long ticket = generation.incrementAndGet();
        preview = temporary;
        requested = theme;
        if (!temporary) {
            Theme old = committed;
            committed = theme;
            if (old != null && old != theme && old != displayed) old.releaseImage();
            recent.remove(theme.id);
            recent.add(0, theme.id);
            while (recent.size() > 8) recent.remove(recent.size() - 1);
        }
        if (theme.hasImg()) {
            publish(theme, 360);
            return;
        }
        ThemeRepository.loadImage(theme, false).whenComplete((image, error) -> SwingUtilities.invokeLater(() -> {
            if (ticket != generation.get()) return;
            if (error != null) LogUtil.error("主题背景加载失败，使用备用色 " + theme.getName(), error);
            theme.setLoadedImage(image);
            publish(theme, 360);
        }));
    }

    public static void track(BufferedImage image) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> track(image));
            return;
        }
        if (lastAlbum == image) return;
        lastAlbum = image;
        java.util.concurrent.CompletableFuture.supplyAsync(() -> AlbumColorExtractor.extract(image), ThemeRepository.WORKER)
                .thenAccept(color -> SwingUtilities.invokeLater(() -> {
                    if (lastAlbum != image) return;
                    boolean changed = !Objects.equals(album, color);
                    album = color;
                    if (requested != displayed) return;
                    if (source == 1 || changed && (source == 2 || folia == 2)) publish(requested, 650);
                    else if (frame != null && spectrum == 1) frame.repaint();
                }));
    }

    public static ThemeColors resolve(Theme theme) {
        ThemeMode choice = mode == ThemeMode.THEME ? theme.mode : mode;
        boolean light;
        if (choice == ThemeMode.SYSTEM) light = systemLight = systemIsLight();
        else if (choice == ThemeMode.AUTO) {
            BufferedImage image = lastAlbum != null && source == 1 ? lastAlbum : theme.getImg();
            double y = AlbumColorExtractor.brightness(image);
            if (y > .39 || y < .27) automaticLight = y > .39;
            light = automaticLight;
        } else light = choice == ThemeMode.LIGHT;
        return theme.resolve(light, album, source);
    }

    private static void publish(Theme theme, int duration) {
        Theme previous = displayed;
        ThemeColors previousPalette = previous.palette();
        ThemeColors old = colors(), target = resolve(theme);
        transition.stop();
        displayed = theme;
        if (previous != theme && previous != current()) previous.releaseImage();
        theme.setPalette(target);
        if (frame == null) return;
        frame.applyTheme(previousPalette, target);
        transition.start(frame, old, target, reduceMotion || !frame.isShowing() ? 0 : duration);
    }
}
