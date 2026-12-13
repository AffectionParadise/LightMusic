package net.doge.ui.lyrics;

import com.alibaba.fastjson2.JSONObject;
import net.doge.config.keys.LyricKeys;
import net.doge.lyrics.Statement;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.typography.Fonts;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;

import static net.doge.ui.lyrics.DesktopLyricOptions.*;

// 不依赖真实显示器和音频设备的桌面歌词回归检查。
public final class DesktopLyricChecks {
    // 在事件线程按真实组件的绘制路径验证配置、排版、滚动和时间线。
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(() -> {
            placement();
            timing();
            layout();
            scroll();
        });
        System.out.println("Desktop lyric placement, timing, layout and scroll passed");
    }

    // 覆盖负坐标、窄屏、配置往返和不合法选项。
    private static void placement() {
        Rectangle monitor = new Rectangle(-1920, -220, 1920, 1020);
        DesktopLyricOptions options = new DesktopLyricOptions();
        options.load(new JSONObject());
        Rectangle initial = DesktopLyricPlacement.restore(monitor, options, 96);
        Rectangle safe = DesktopLyricPlacement.safe(monitor);
        check(safe.contains(initial) && initial.getMaxY() == safe.getMaxY(), "default bottom");
        Rectangle moved = DesktopLyricPlacement.constrain(monitor, new Rectangle(-1800, -156, 900, 96), true);
        check(moved.x < 0 && moved.y < 0, "negative screen coordinates");
        options.layout = SING_ALONG;
        options.background = CONTRAST;
        options.simulate = false;
        options.screen = "secondary";
        options.width = moved.width;
        DesktopLyricPlacement.remember(monitor, moved, options);
        JSONObject data = new JSONObject();
        options.save(data);
        DesktopLyricOptions restored = new DesktopLyricOptions();
        restored.load(JSONObject.parseObject(data.toJSONString()));
        check(restored.layout == SING_ALONG && !restored.simulate && restored.screen.equals("secondary"), "options");
        check(moved.equals(DesktopLyricPlacement.restore(monitor, restored, moved.height)), "position round trip");
        Rectangle narrow = new Rectangle(-320, 40, 320, 240);
        check(narrow.contains(DesktopLyricPlacement.restore(narrow, restored, 400)), "small monitor");
        data.getJSONObject(LyricKeys.DESKTOP_VIEW).put("layout", 99);
        restored.load(data);
        check(restored.layout == SINGLE, "invalid layout");
    }

    // 偏移只加一次，逐字时间优先，错误的行尾时间不得产生 NaN。
    private static void timing() {
        Statement a = new Statement(5, "<0,1000>W<1800,0>i");
        Statement b = new Statement(7, "second");
        List<Statement> song = Arrays.asList(a, b);
        LyricProgress first = LyricProgress.at(song, 0, 5.25, .25, 10, false);
        HighlightLyric small = new HighlightLyric(a, Fonts.NORMAL);
        HighlightLyric large = new HighlightLyric(a, Fonts.NORMAL.deriveFont(54f));
        check(first.elapsed == .5 && first.duration == 2 && first.fraction(first.elapsed) == .25, "offset");
        check(first.ratio(small, false, 0) == small.computeRatio(.5, 0), "timed playback");
        check(first.ratio(large, true, 0) == large.computeRatio(.5, 0), "desktop word width");
        check(LyricProgress.at(song, 0, 6.9, 0, 10, true).ratio(large, true, 0) == 1, "zero word duration");
        check(LyricProgress.at(song, -1, 2, 0, 10, true).ratio(null, false, 0) == 0, "before start");
        check(LyricProgress.at(song, 1, 7.5, 0, 7, true).ratio(null, true, 0) == 1, "invalid end");
        check(LyricProgress.at(song, 1, 8, 0, 10, true).ratio(null, false, 0) == 1, "simulation disabled");
    }

    // 保留缺译行的基线和空白副行，末句无跟唱残影。
    private static void layout() {
        Statement a = new Statement(0, "Café スター 🎵", "混合语言的译文");
        Statement b = new Statement(3, "الثانية");
        List<Statement> lines = Arrays.asList(a, b);
        LyricProgress first = LyricProgress.at(lines, 0, 1, 0, 6, true);
        LyricProgress last = LyricProgress.at(lines, 1, 4, 0, 6, true);
        check(DesktopLyricView.subtitle(BILINGUAL, first).equals(a.getSubLyric()), "translation");
        check(DesktopLyricView.subtitle(BILINGUAL, last).isEmpty(), "borrowed translation");
        check(DesktopLyricView.subtitle(SING_ALONG, first).equals(b.getPlainLyric()), "upcoming");
        check(DesktopLyricView.subtitle(SING_ALONG, last).isEmpty(), "stale last line");
        DesktopLyricOptions options = new DesktopLyricOptions();
        DesktopLyricView view = new DesktopLyricView(options);
        for (int font : new int[]{34, 54, 68, 81, 108}) {
            options.layout = SINGLE;
            int one = view.configure(lines, 860, font, 1);
            options.layout = BILINGUAL;
            check(one == view.configure(Arrays.asList(b), 860, font, 1), "missing translations");
            int two = view.configure(lines, 860, font, 1);
            check(two > one, "two rows");
            view.setSize(860, two);
            view.update(first);
            check(pixels(view, one) > 0, "subtitle missing");
            view.update(last);
            check(pixels(view, one) == 0 && pixels(view, 0) > 0, "blank subtitle");
        }
        view.release();
    }

    // 透明背景下只统计文字实际覆盖的像素。
    private static int pixels(JComponent view, int from) {
        BufferedImage image = new BufferedImage(view.getWidth(), view.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        view.paint(graphics);
        graphics.dispose();
        int count = 0;
        for (int y = from; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++) if (image.getRGB(x, y) >>> 24 != 0) count++;
        return count;
    }

    // 检查长句开头、结尾、暂停、回退定位以及分段翻页。
    private static void scroll() {
        double x = 0;
        for (int i = 0; i <= 600; i++) {
            double progress = i / 600d;
            double next = DesktopLyricLine.offset(x, 6000, 620, progress, progress + .01, .016, false);
            check(next >= x && next <= 5380 && 6000 * progress <= next + 620, "visible word");
            check(next == DesktopLyricLine.offset(next, 6000, 620, progress, progress + .01, 0, false), "pause");
            x = next;
        }
        check(x == 5380, "last character");
        check(DesktopLyricLine.offset(x, 6000, 620, 0, 0, Double.NaN, false) == 0, "seek back");
        check(DesktopLyricLine.offset(x, 6000, 620, .01, .01, 0, true) == 0, "reduced motion");
    }

    // 给出失败的检查名称。
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
