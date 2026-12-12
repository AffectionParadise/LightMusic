package net.doge.ui;

import net.doge.config.keys.AppearanceKeys;
import net.doge.ui.widget.panel.GlobalPanel;
import com.alibaba.fastjson2.JSONObject;
import net.doge.ui.background.*;
import net.doge.ui.background.animation.BackgroundAnimator;
import net.doge.ui.theme.ThemeColors;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;

import static net.doge.ui.background.BackgroundScene.*;
import static net.doge.ui.background.BackgroundSettings.Param.*;

// 独立验证背景配置迁移、滤镜、缓存、渲染确定性和动画时钟。
public final class BackgroundChecks {
    private static final ThemeColors COLORS = new ThemeColors(new Color(0x19232A), false, Collections.emptyMap());

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        profiles();
        render();
        animation();
        latestRequest();
        System.out.println("Background checks passed");
    }

    private static void profiles() {
        JSONObject json = new JSONObject();
        BackgroundProfiles fresh = BackgroundProfiles.load(json);
        require(fresh.get(MAIN).get(BLUR) == 45 && fresh.inherits(FOLIA), "new install");
        json.put(AppearanceKeys.BACKGROUND_EFFECT, 3);
        json.put(AppearanceKeys.FLUID_ON, false);
        json.put(AppearanceKeys.GROOVE_ON, true);
        json.put(AppearanceKeys.GS_FACTOR_INDEX, 9999);
        json.put(AppearanceKeys.DARKER_ON, false);
        BackgroundProfiles p = BackgroundProfiles.load(json);
        require(p.get(MAIN).style == BackgroundStyle.LINEAR && p.get(MAIN).get(BLUR) == 100, "legacy style");
        require(p.get(MAIN).motion == BackgroundSettings.Motion.ROTATE && p.get(MAIN).get(OVERLAY) == 0, "legacy flags");
        p.set(FOLIA, BackgroundPreset.PURE.apply(p.get(MAIN)).set(FPS, 99));
        p.presets.put("test", p.get(FOLIA).copy());
        p.save(json);
        BackgroundProfiles loaded = BackgroundProfiles.load(JSONObject.parseObject(json.toJSONString()));
        require(loaded.get(FOLIA).get(FPS) == 60 && !loaded.inherits(FOLIA), "override");
        require(loaded.presets.get("test").save().equals(p.get(FOLIA).save()), "preset round trip");
        BackgroundProfiles draft = loaded.copy();
        draft.get(GLOBAL).set(BLUR, 0);
        draft.presets.clear();
        require(loaded.get(GLOBAL).get(BLUR) == 100 && loaded.presets.size() == 1, "cancel");
        draft.set(FOLIA, null);
        require(draft.get(FOLIA) == draft.get(GLOBAL), "restore inheritance");
        require(BackgroundSettings.read(JSONObject.of("source", "missing", "blur", "?")).get(BLUR) == 45, "bad field");
    }

    private static void render() {
        BufferedImage album = new BufferedImage(180, 120, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 120; y++)
            for (int x = 0; x < 180; x++)
                album.setRGB(x, y, (x + 25) << 16 | (y * 2) << 8 | 59);
        int[] input = pixels(album);
        BackgroundCache cache = new BackgroundCache();
        BackgroundSettings s = BackgroundPreset.ORIGINAL.apply(new BackgroundSettings());
        for (BackgroundStyle style : BackgroundStyle.values()) {
            s.style = style;
            BackgroundSnapshot frame = new BackgroundSnapshot(cache, s, album, album, COLORS, false, 160, 90, 240);
            BufferedImage still = frame.still();
            require(still == frame.still(), "uncached " + style);
            require(still.getWidth() == 160 && still.getHeight() == 90, "wrong size " + style);
            require(Arrays.equals(pixels(still), pixels(frame.frame(0))), "unstable " + style);
            if (style.animated()) require(!Arrays.equals(pixels(still), pixels(frame.frame(5))), "no motion " + style);
            if (style == BackgroundStyle.ORIGINAL)
                require(Math.abs((still.getRGB(80, 45) >> 16 & 255) - 115) < 2, "not centered");
        }
        for (BackgroundPreset preset : BackgroundPreset.values()) {
            BackgroundSettings recipe = preset.apply(s);
            BufferedImage result = new BackgroundSnapshot(cache, recipe, album, album, COLORS, true, 640, 360, 240).still();
            require(result.getWidth() == 240, "preview size");
        }
        s.style = BackgroundStyle.ORIGINAL;
        s.source = BackgroundSource.IMAGE;
        BackgroundSnapshot missing = new BackgroundSnapshot(cache, s, null, album, COLORS, false, 180, 120, 200);
        require(missing.fallback && Arrays.equals(input, pixels(missing.still())), "missing image fallback");
        s.source = BackgroundSource.COLOR;
        s.color = 0xBBBBBB;
        s.set(VIGNETTE, 100);
        BufferedImage shade = new BackgroundSnapshot(cache, s, null, album, COLORS, false, 110, 110, 200).still();
        require((shade.getRGB(0, 0) & 255) < 20 && (shade.getRGB(55, 55) & 255) > 180, "vignette");
        s.set(VIGNETTE, 0).set(SATURATION, 0).set(BLUR, 100);
        BufferedImage tiny = new BackgroundSnapshot(cache, s, null, album, COLORS, true, 1, 1, 200).still();
        require(tiny.getWidth() == 1 && Arrays.equals(input, pixels(album)), "source mutated");
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    // 同一批请求只允许最后一幅背景提交到面板。
    private static void latestRequest() {
        GlobalPanel panel = new GlobalPanel();
        java.util.concurrent.CountDownLatch ready = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.atomic.AtomicInteger commits = new java.util.concurrent.atomic.AtomicInteger();
        BackgroundManager manager = new BackgroundManager(panel, () -> false, () -> {
            commits.incrementAndGet();
            ready.countDown();
        });
        try {
            javax.swing.SwingUtilities.invokeAndWait(() -> {
                manager.resize(120, 80);
                for (int i = 0; i < 50; i++) {
                    BackgroundProfiles p = manager.edit();
                    BackgroundSettings s = BackgroundPreset.ORIGINAL.apply(p.get(GLOBAL));
                    s.source = BackgroundSource.COLOR;
                    s.color = 0x125000 + i;
                    s.adaptive = false;
                    p.set(GLOBAL, s);
                    manager.finish(p);
                }
            });
            require(ready.await(10, java.util.concurrent.TimeUnit.SECONDS), "manager timeout");
            javax.swing.SwingUtilities.invokeAndWait(() -> {
                require(commits.get() == 1 && (panel.getBgImg().getRGB(30, 20) & 0xFFFFFF) == 0x125031, "stale frame");
            });
        } catch (Exception ex) {
            throw new AssertionError(ex);
        }
    }

    private static void animation() {
        BackgroundTransition fade = new BackgroundTransition();
        fade.begin(1, 800);
        require(fade.opacity(1) == 0 && fade.opacity(400000001) == .5f && fade.opacity(800000001) == 1, "fade");
        BackgroundAnimator animator = new BackgroundAnimator();
        BackgroundSettings settings = BackgroundPreset.RHYTHM.apply(new BackgroundSettings());
        animator.audio.accept(new float[]{-10, -50, Float.NaN, Float.NEGATIVE_INFINITY}, 44100);
        long now = System.nanoTime();
        for (int i = 0; i < 40; i++) animator.advance(settings, PLAYBACK, now += 50000000, true, 0, 0);
        double phase = animator.phase();
        for (int i = 0; i < 60; i++) animator.advance(settings, PLAYBACK, now += 50000000, false, 0, 0);
        require(phase > 0 && animator.phase() > phase && animator.settled(), "pause");
        phase = animator.phase();
        animator.suspend();
        animator.advance(settings, PLAYBACK, now + 90000000000L, true, 0, 0);
        require(phase == animator.phase(), "resume jump");
        double frozen = animator.textureTime();
        BackgroundAnimator preview = animator.preview();
        preview.advance(settings, PLAYBACK, now, true, 0, 0);
        preview.advance(settings, PLAYBACK, now + 50000000L, true, 0, 0);
        require(preview.textureTime() > frozen && animator.textureTime() == frozen, "preview advanced playback");
        double before = preview.textureTime();
        settings.set(STRENGTH, 5);
        preview.advance(settings, PLAYBACK, now + 50000000L, true, 0, 0);
        require(preview.textureTime() == before, "strength jump");
    }
}
