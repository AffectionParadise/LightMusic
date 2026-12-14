package net.doge.ui;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.config.keys.AppearanceKeys;
import net.doge.i18n.I18n;
import net.doge.infra.image.ImageUtil;
import net.doge.ui.theme.*;
import net.doge.ui.theme.background.BackgroundReadability;
import net.doge.ui.theme.color.AlbumColorExtractor;
import net.doge.ui.theme.resource.ThemeRepository;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static net.doge.ui.theme.color.ColorContrast.ratio;

// 无需启动播放器。文件往返测试使用独立临时工作目录，避免改动用户主题库。
public final class ThemeChecks {
    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            StringJoiner classpath = new StringJoiner(File.pathSeparator);
            for (String entry : System.getProperty("java.class.path").split(File.pathSeparator))
                classpath.add(Paths.get(entry).toAbsolutePath().normalize().toString());
            Path work = Files.createTempDirectory("lightmusic-theme-checks");
            String command = Paths.get(System.getProperty("java.home"), "bin", "java").toString();
            Process child = new ProcessBuilder(command, "--enable-native-access=ALL-UNNAMED", "-Duser.home=" + work,
                    "-Djava.io.tmpdir=" + work, "-Dfile.encoding=UTF-8", "-cp", classpath.toString(),
                    ThemeChecks.class.getName(), "isolated").directory(work.toFile()).inheritIO().start();
            require(child.waitFor() == 0, "theme checks failed");
            return;
        }
        presets();
        migration();
        roundTrip();
        preview();
        System.out.println("Themes OK: 19 presets, modes, contrast, icons, migration, archives and preview");
    }

    private static void presets() throws Exception {
        Set<String> ids = new HashSet<>();
        for (Theme theme : ThemeManager.themes()) {
            require(ids.add(theme.id), "duplicate preset");
            require(!theme.getName().equals("theme.builtin." + theme.nameKey), "Missing preset name: " + theme.id);
            BufferedImage thumb = ThemeRepository.loadImage(theme, true).get();
            require(thumb.getWidth() == 360 && thumb.getHeight() == 225, theme.id);
            for (boolean light : new boolean[]{false, true})
                for (int source = 0; source < 3; source++) {
                    ThemeColors colors = theme.resolve(light, Color.ORANGE, source);
                    for (String role : ThemeColors.ROLES) {
                        require(colors.get(role) != null, role);
                        require(!I18n.getText("theme.role." + role).equals("theme.role." + role), role);
                    }
                    require(ratio(colors.text, colors.background) >= 4.5, theme.id);
                    require(ratio(colors.secondary, colors.background) >= 4.5, theme.id);
                    require(ratio(colors.accent, colors.background) >= 4.5, theme.id);
                    require(ratio(colors.selectedText, colors.textSelection) >= 4.5, theme.id);
                    require(ratio(colors.onAccent, colors.accent) >= 4.5, theme.id);
                    require(colors.transitionTo(colors, .5).accent.equals(colors.accent), theme.id);
                }
        }
        require(ids.size() == 19, "presets");
        ThemeDefinition custom = new ThemeDefinition("custom", "", "", ThemeMode.DARK, Color.BLACK,
                Collections.singletonMap("textPrimary", Color.YELLOW), 1);
        require(custom.resolve(false, Color.ORANGE, 1).text.equals(Color.YELLOW), "Album accent lost text color");
        BufferedImage album = ImageUtil.dyeRect(64, 32, new Color(0xd55c42));
        require(AlbumColorExtractor.extract(album).equals(new Color(0xd55c42)), "album");
        require(AlbumColorExtractor.extract(ImageUtil.dyeRect(2, 2, Color.GRAY)) == null, "neutral");
        ThemeColors dark = ThemeManager.themes().get(0).resolve(false, null, 0);
        BufferedImage white = ImageUtil.dyeRect(40, 40, Color.WHITE);
        BufferedImage result = BackgroundReadability.apply(white, dark);
        require(white.getRGB(1, 1) == Color.WHITE.getRGB() && ratio(new Color(result.getRGB(1, 1)), dark.text) >= 4.5, "mask");
        ImageIcon icon = ThemeIcon.load("theme.palette");
        ImageIcon blue = ThemeIcon.dye(icon, Color.BLUE);
        require(blue.getImage() == ThemeIcon.dye(ThemeIcon.dye(icon, Color.YELLOW), Color.BLUE).getImage(), "tint cache");
    }

    private static void migration() {
        JSONObject config = new JSONObject();
        JSONArray legacy = new JSONArray();
        legacy.add(JSONObject.of("name", "Legacy", "bgColor", "#141721", "textColor", "FFFFFF", "selectedColor", "#76A5FF"));
        config.put("customUIStyles", legacy);
        config.put("currUIStyle", 19);
        ThemeManager.load(config);
        require(config.containsKey(AppearanceKeys.CUSTOM_THEMES) && config.containsKey(AppearanceKeys.CURRENT_THEME_INDEX)
                && !config.containsKey("customUIStyles") && !config.containsKey("currUIStyle"), "migrated theme keys");
        Theme theme = ThemeManager.current();
        require(theme.isCustom() && "Legacy".equals(theme.getName()), "legacy");
        ThemeManager.toggleFavorite(theme.id);
        ThemeManager.mode = ThemeMode.LIGHT;
        ThemeManager.save(config);
        config.put(AppearanceKeys.CURRENT_THEME_INDEX, 2);
        ThemeManager.load(JSONObject.parseObject(config.toJSONString()));
        require(theme.id.equals(ThemeManager.current().id), "stable id");
        require(ThemeManager.favorites().contains(theme.id) && ThemeManager.mode == ThemeMode.LIGHT, "settings");
        config.put("currentThemeId", "deleted");
        ThemeManager.load(config);
        require(ThemeManager.current() == ThemeManager.themes().get(0), "missing current id");
        ThemeManager.load(new JSONObject());
    }

    private static void roundTrip() throws Exception {
        Map<String, Color> overrides = new HashMap<>();
        overrides.put("hover", new Color(5, 22, 77, 128));
        Theme draft = new Theme(ThemeRepository.newId(), "Test", "", ThemeMode.DARK, Color.BLACK, overrides, .66);
        BufferedImage cover = ImageUtil.dyeRect(80, 60, Color.CYAN);
        Theme saved = ThemeRepository.save(draft, cover);
        require(saved.colors.equals(overrides) && saved.opacity == .66, "alpha");
        Path oldImage = Paths.get(saved.image);
        Path unrelated = oldImage.resolveSibling("cover-" + UUID.randomUUID() + ".png");
        Files.write(unrelated, new byte[]{42});
        saved = ThemeRepository.save(draft, cover);
        require(!Files.exists(oldImage) && Files.exists(unrelated), "unrelated file removed");
        try {
            ThemeRepository.save(ThemeManager.themes().get(0), cover);
            throw new AssertionError("preset overwritten");
        } catch (IOException expected) {
            require(Files.exists(Paths.get(saved.image)), "private background lost");
        }
        Path archive = Paths.get("sample.lmt");
        ThemeRepository.exportTheme(saved, archive);
        Theme imported = ThemeRepository.importTheme(archive);
        require(!saved.id.equals(imported.id) && !saved.image.equals(imported.image), "independent copy");
        ThemeRepository.archive(imported);
        require(Files.exists(Paths.get(saved.image)) && ThemeRepository.load().size() == 1, "archive");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archive))) {
            zip.putNextEntry(new ZipEntry("../untrusted"));
            zip.write(1);
        }
        try {
            ThemeRepository.importTheme(archive);
            throw new AssertionError("invalid theme accepted");
        } catch (IOException expected) {
            require(ThemeRepository.load().size() == 1, "unexpected write");
        }
    }

    private static void preview() throws Exception {
        Theme base = new Theme(ThemeRepository.newId(), "A", "", ThemeMode.DARK, Color.BLACK, Collections.emptyMap(), .5);
        Theme next = new Theme(ThemeRepository.newId(), "B", "", ThemeMode.LIGHT, Color.WHITE, Collections.emptyMap(), .5);
        SwingUtilities.invokeAndWait(() -> {
            ThemeManager.apply(base);
            ThemeManager.preview(next);
            require(ThemeManager.current() == base && ThemeManager.displayed() == next, "temporary");
            JSONObject config = new JSONObject();
            ThemeManager.save(config);
            require(base.id.equals(config.getString("currentThemeId")), "preview persistence");
            ThemeManager.cancelPreview();
            require(ThemeManager.displayed() == base, "revert");
            ThemeManager.preview(ThemeManager.themes().get(3));
            ThemeManager.apply(next);
        });
        ThemeRepository.WORKER.shutdown();
        require(ThemeRepository.WORKER.awaitTermination(20, java.util.concurrent.TimeUnit.SECONDS), "async timeout");
        SwingUtilities.invokeAndWait(() -> require(ThemeManager.displayed() == next, "stale callback"));
    }
}
