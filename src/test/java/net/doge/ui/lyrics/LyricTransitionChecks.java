package net.doge.ui.lyrics;

import net.doge.infra.image.ScaleUtil;
import net.doge.lyrics.Statement;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.scrollpane.viewport.CustomViewport;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.ui.widget.tooltip.CustomToolTip;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

// 在事件线程离屏检查切句、逐字计时和播放时间预览。
public final class LyricTransitionChecks {
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(() -> {
            boolean saved = ThemeManager.reduceMotion;
            try {
                timing();
                wordMotion();
                sharpLyrics();
                frameClock();
                longLine();
                seekAnchor();
                viewportFade();
                scrollFade();
                wrappedFade();
                rowMotion();
                transition();
                preview();
            } finally {
                ThemeManager.reduceMotion = saved;
            }
        });
        System.out.println("Lyric transitions, timing and slider preview passed");
    }

    // 校验同屏、跨屏、快速反向定位，以及手动滚动和减少动态效果。
    private static void seekAnchor() {
        ThemeManager.reduceMotion = false;
        DefaultListModel<String> model = new DefaultListModel<>();
        for (int i = 0; i < 60; i++) model.addElement("line " + i);
        LyricList<String> list = new LyricList<String>(model) {
            @Override
            public boolean isShowing() {
                return true;
            }
        };
        JViewport view = new JViewport();
        view.setSize(400, 400);
        list.setFixedCellHeight(50);
        list.setBorder(BorderFactory.createEmptyBorder(210, 0, 210, 0));
        view.setView(list);
        list.setSize(400, 3420);
        list.addNotify();
        try {
            list.setActiveIndex(1, false);
            int initial = view.getViewPosition().y;
            list.seekToIndex(3);
            check(list.getActiveIndex() == 3 && list.activeBounds() == null, "immediate focus, preserve edge fade");
            list.advance(.032);
            int first = view.getViewPosition().y;
            check(first > initial && first < initial + 100, "local seek skipped transition");
            list.seekToIndex(56);
            check(list.getActiveIndex() == 56 && view.getViewRect().intersects(list.getCellBounds(56, 56)), "long seek");
            list.advance(.032);
            list.seekToIndex(0);
            for (int i = 0; i < 18; i++) list.advance(.016);
            check(list.activeBounds() != null && list.activeBounds().getCenterY() - view.getViewPosition().y == 176,
                    "rapid reverse seek missed anchor");
            list.seekToIndex(59);
            list.advance(.032);
            view.setViewPosition(new Point(0, 350));
            list.advance(.016);
            check(view.getViewPosition().y == 350, "manual scroll should interrupt seek");
            ThemeManager.reduceMotion = true;
            list.seekToIndex(59);
            check(list.activeBounds().getCenterY() - view.getViewPosition().y == 176, "reduced motion seek");
        } finally {
            list.removeNotify();
        }
    }

    // 局部重绘和整页重绘使用同一渐隐区，模拟只更新当前歌词的上下边缘。
    private static void viewportFade() {
        CustomViewport viewport = new CustomViewport();
        viewport.setEdgeFaded(true);
        viewport.setSize(300, 200);
        JPanel content = new JPanel();
        content.setBackground(Color.WHITE);
        content.setSize(300, 900);
        viewport.setView(content);
        viewport.setViewPosition(new Point(0, 200));
        BufferedImage image = new BufferedImage(300, 200, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setClip(0, 0, 300, 200);
        viewport.paint(g);
        int top = image.getRGB(120, 10) >>> 24;
        int bottom = image.getRGB(120, 190) >>> 24;
        check(top > 0 && top < 200 && bottom > 0 && bottom < 200 && image.getRGB(120, 100) >>> 24 == 255,
                "viewport edge fade");
        g.setClip(100, 0, 40, 16);
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(100, 0, 40, 16);
        g.setComposite(AlphaComposite.SrcOver);
        viewport.paint(g);
        g.dispose();
        check(image.getRGB(120, 10) >>> 24 == top, "partial viewport repaint");
    }

    // 桌面长句滚动时两侧渐隐，最左、最右的完整字形不受遮罩影响。
    private static void scrollFade() {
        JLabel label = new JLabel();
        label.setFont(Fonts.NORMAL.deriveFont(30f));
        Statement line = new Statement("████████████████████");
        HighlightLyric full = new HighlightLyric(label, line, Color.WHITE, Color.GRAY, 0, true, 4096, false);
        HighlightLyric part = new HighlightLyric(label, line, Color.WHITE, Color.GRAY, 0, true, 144, false);
        for (double ratio : new double[]{0, .5, 1}) {
            full.setRatio(ratio);
            part.setRatio(ratio);
            BufferedImage image = part.getImg();
            int w = image.getWidth(), end = full.getImg().getWidth() - w;
            int offset = Math.max(0, Math.min((int) Math.round(full.getImg().getWidth() * ratio) - w / 2, end));
            int changed = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < w; x++) {
                    int actual = image.getRGB(x, y) >>> 24, reference = full.getImg().getRGB(offset + x, y) >>> 24;
                    if (x == w / 2 || ratio == 0 && x < w / 2 || ratio == 1 && x > w / 2)
                        check(actual == reference, "uncropped text faded");
                    if (ratio == .5 && (x == 0 || x == w - 1)) check(actual < 4, "hard desktop edge");
                    if (actual > 0 && actual < reference) changed++;
                }
            }
            check(changed > 0, "missing desktop gradient");
        }
    }

    // 换行后高亮与未唱部分之间仍有连续过渡。
    private static void wrappedFade() {
        LyricTextLayout layout = new LyricTextLayout("████████████████", Fonts.NORMAL.deriveFont(30f));
        Icon icon = layout.getHighlightedIcon(130, SwingConstants.LEFT, Color.RED, Color.BLUE, .1);
        BufferedImage image = new BufferedImage(icon.getIconWidth(), icon.getIconHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        icon.paintIcon(new JLabel(), g, 0, 0);
        g.dispose();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                Color c = new Color(image.getRGB(x, y), true);
                if (c.getRed() > 30 && c.getBlue() > 30) return;
            }
        }
        throw new AssertionError("wrapped lyric lost highlight gradient");
    }

    // 验证逐行延时和弹簧收敛。
    private static void rowMotion() {
        double[] y = {0, 0}, v = {0, 0}, delay = {0, .03}, prefix = {0, 56, 142};
        int steps = LyricRowMotion.steps(.016);
        boolean moving = LyricRowMotion.advance(y, v, delay, prefix, 100, steps, .016 / steps);
        check(moving && y[0] > 0 && y[1] == 0, "stagger");
        steps = LyricRowMotion.steps(.12);
        for (int i = 0; i < 50 && moving; i++)
            moving = LyricRowMotion.advance(y, v, delay, prefix, 100, steps, .12 / steps);
        check(!moving && y[0] == 100 && y[1] == 156, "settled");
    }

    // 桌面歌词隐藏时不生成图像，带时间戳的歌词仍按相同字宽计算进度。
    // 40 毫秒媒体采样之间保持位移连续，并限制暂停、卡流和定位后的时间。
    private static void frameClock() {
        LyricFrameClock clock = new LyricFrameClock();
        clock.reset(3, 0);
        double first = clock.position(16_000_000, 1.5, true);
        double second = clock.position(32_000_000, 1.5, true);
        check(Math.abs(first - 3.024) < 1e-8 && second > first, "speed interpolation");
        clock.accept(3.06, 40_000_000);
        double third = clock.position(48_000_000, 1.5, true);
        check(third > second && clock.position(80_000_000, 1.5, false) == third, "pause");
        check(clock.position(900_000_000, 1.5, true) <= 3.143, "stalled clock");
        clock.reset(.8, 920_000_000);
        check(clock.position(930_000_000, 1, false) == .8, "paused seek");
    }

    // 将滚动窗口逐像素对比整行裁切，覆盖双向文字、可变字距和逐字位移。
    private static void longLine() {
        JLabel label = new JLabel();
        label.setFont(Fonts.NORMAL.deriveFont(30f));
        for (String text : new String[]{"流动的长句 ABC 和弦 🎵 再见，昨天", "مرحبا بالعالم مرة أخرى", "Hello 世界 مرحبا"}) {
            Statement line = new Statement(text);
            HighlightLyric full = new HighlightLyric(label, line, Color.WHITE, Color.GRAY, 0, false, 4096, false);
            HighlightLyric window = new HighlightLyric(label, line, Color.WHITE, Color.GRAY, 0, false, 102, false);
            for (int i = 0; i < full.wordDrops.length; i++) full.wordDrops[i] = window.wordDrops[i] = i % 4;
            for (double ratio : new double[]{0, .12, .42, .5, .91, 1}) {
                full.setRatio(ratio);
                window.setRatio(ratio);
                BufferedImage source = full.getImg(), part = window.getImg();
                int end = source.getWidth() - part.getWidth();
                int left = Math.max(0, Math.min((int) Math.round(source.getWidth() * ratio) - part.getWidth() / 2, end));
                if (full.isRightToLeft()) left = end - left;
                for (int y = 0; y < part.getHeight(); y++)
                    for (int x = 0; x < part.getWidth(); x++)
                        check(source.getRGB(left + x, y) == part.getRGB(x, y), "scroll crop");
            }
        }
    }

    // 快字接力、长音悬停、零时长标点、暂停和跳转都由播放时间决定。
    private static void wordMotion() {
        var line = new Statement(0, "<0,110>快<110,0>（<110,150>节<260,1600>奏");
        var timing = HighlightLyric.forList(line, Fonts.NORMAL.deriveFont(32f));
        check(timing.getImg() == null && timing.getImgL() == null, "list allocated low resolution textures");
        timing.updateWordEffects(.18, 0);
        check(timing.wordDrops[0] < 0 && timing.wordDrops[2] < 0, "syllables should overlap");
        check(timing.wordDrops[1] == timing.wordDrops[2], "punctuation separated");
        var positions = timing.wordDrops.clone();
        timing.updateWordEffects(.18, 0);
        check(java.util.Arrays.equals(positions, timing.wordDrops), "pause changed positions");
        timing.updateWordEffects(.65, 0);
        check(timing.wordDrops[3] < -3 && timing.getWordGlowOpacities()[3] > .9f, "sustained note");
        timing.updateWordEffects(3, 0);
        check(java.util.Arrays.equals(new float[4], timing.wordDrops), "unsettled lyric");
        timing.updateWordEffects(.18, 0);
        check(java.util.Arrays.equals(positions, timing.wordDrops), "backward seek left stale positions");
        var simple = HighlightLyric.forList(new Statement("A👩‍🚀e\u0301"), Fonts.NORMAL);
        simple.updateNormalWordEffects(.15, 0, 2);
        check(simple.wordDrops.length == 3 && simple.wordDrops[0] < 0, "split a grapheme cluster");
        check(LyricWordMotion.offset(-30, 200, 32, true) < 0, "missing lead into next syllable");
        check(LyricWordMotion.offset(850, 1500, 32, true) < LyricWordMotion.offset(340, 1500, 32, true),
                "long notes should keep rising");
        for (long duration : new long[]{1, 85, 250, 1000, 4700}) {
            float last = 0;
            int samples = 0;
            for (double ms = -120; ms <= duration + 360; ms += 4) {
                float y = LyricWordMotion.offset(ms, duration, 32, true);
                check(Float.isFinite(y) && y <= 0 && Math.abs(y - last) < .35, "discontinuous word motion");
                if (y != last) samples++;
                last = y;
            }
            check(last == 0 && samples > 50, "integer-stepped motion");
        }
    }

    // 对比高亮行与普通行的字形透明度，并实际绘制混排、换行和持续音。
    private static void sharpLyrics() {
        Font font = Fonts.NORMAL.deriveFont(32f);
        for (String text : new String[]{"清晰 Clear", "一段歌词需要多次换行 👩‍🚀 和声", "明天\n再见", "שלום עולם", "Hello مرحبا"}) {
            var line = new Statement(0, text);
            var timing = HighlightLyric.forList(line, font);
            var layout = new LyricTextLayout(text, font);
            var painter = new LyricWordPainter(timing);
            var plain = layout.getIcon(164, SwingConstants.CENTER);
            var active = layout.getHighlightedIcon(164, SwingConstants.CENTER, Color.WHITE, Color.GRAY, 1, painter);
            for (double dpi : new double[]{1, 1.25, 1.5, 1.75, 2}) {
                var a = render(plain, dpi);
                var b = render(active, dpi);
                check(java.util.Arrays.equals(pixels(a), pixels(b)), "resampled lyric at " + dpi);
            }
            timing.updateNormalWordEffects(.19, 0, 3);
            var moving = layout.getHighlightedIcon(164, SwingConstants.CENTER, Color.WHITE, Color.GRAY, .06, painter);
            int[] first = pixels(render(moving, 1.5));
            check(java.util.Arrays.equals(first, pixels(render(moving, 1.5))), "motion not stable at same time");
        }
        var sustained = new Statement(0, "<0,1600>星<1600,300>光");
        var timing = HighlightLyric.forList(sustained, font);
        var layout = new LyricTextLayout(sustained.getPlainLyric(), font);
        timing.updateWordEffects(.52, 0);
        var painter = new LyricWordPainter(timing);
        var a = layout.getHighlightedIcon(160, SwingConstants.LEFT, Color.WHITE, Color.GRAY, .22, painter);
        int[] lit = pixels(render(a, 1.5));
        painter.setRemainingLift(.5f);
        int[] halfway = pixels(render(a, 1.5));
        check(!java.util.Arrays.equals(lit, halfway), "outgoing word stuck");
        check(java.util.Arrays.equals(halfway, pixels(render(a, 1.5))), "outgoing motion depends on repaint count");
        painter.setRemainingLift(0);
        int[] landed = pixels(render(a, 1.5));
        painter.setRemainingLift(1);
        timing.updateWordEffects(0, 0);
        check(java.util.Arrays.equals(landed, pixels(render(a, 1.5))), "jump at end of transition");
        check(!java.util.Arrays.equals(lit, pixels(render(a, 1.5))), "missing word motion");
    }

    private static int[] pixels(BufferedImage image) {
        return ((java.awt.image.DataBufferInt) image.getRaster().getDataBuffer()).getData();
    }

    // 模拟画笔处于分数缩放和非整数起点的真实列表。
    private static BufferedImage render(Icon icon, double dpi) {
        var image = new BufferedImage(420, 620, BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        var label = new JLabel();
        label.setForeground(Color.WHITE);
        try {
            g.translate(.35, .62);
            g.scale(dpi, dpi);
            icon.paintIcon(label, g, 8, 12);
        } finally {
            g.dispose();
        }
        return image;
    }

    private static void timing() {
        Statement line = new Statement(3, "<0,500>向<500,900>前 🌙<1400,0>！");
        JLabel label = new JLabel();
        label.setFont(Fonts.NORMAL_HUGE);
        HighlightLyric hidden = new HighlightLyric(line, label.getFont());
        HighlightLyric visible = new HighlightLyric(label, line, Color.WHITE, Color.GRAY, 0, true, 360, true);
        check(hidden.isByWord() && hidden.getImg() == null && hidden.getImgL() == null, "hidden bitmaps");
        for (double t : new double[]{2.9, 3, 3.2, 3.6, 4.4, 5}) {
            double ratio = hidden.computeRatio(t, 3);
            check(Math.abs(ratio - visible.computeRatio(t, 3)) < 1e-8, "timing at " + t);
        }
        BufferedImage frame = visible.getImg();
        visible.setRatio(1);
        visible.setRatio(0);
        check(frame == visible.getImg(), "frame buffer replaced");
        check(!new HighlightLyric(new Statement("普通歌词"), label.getFont()).isByWord(), "plain timing");
    }

    // 同时验证进出两行、连续打断、减少动效和中英混排长句的固定高度。
    private static void transition() {
        Statement first = new Statement(0, "第一句", "First line");
        Statement second = new Statement(2, "A long lyric with 中文和表情 👩‍🚀 需要折成多行显示", "第二句");
        JList<Statement> list = new JList<>(new Statement[]{first, second, new Statement(3, "短句")});
        list.setSize(ScaleUtil.scale(400), ScaleUtil.scale(600));
        LyricListRenderer renderer = new LyricListRenderer();
        renderer.setHighlightColor(Color.WHITE);
        renderer.setBgColor(Color.LIGHT_GRAY);
        ThemeManager.reduceMotion = true;
        renderer.setRow(0);
        int height = renderer.getStableCellHeight(list, second, 1, list.getWidth());
        check(height > renderer.getStableCellHeight(list, first, 0, list.getWidth()), "long line did not wrap");
        ThemeManager.reduceMotion = false;
        renderer.setRow(1);
        for (double progress : new double[]{0, .25, .5, .75, 1}) {
            check(renderer.emphasis(0, progress) == 1 - progress, "outgoing size");
            check(renderer.emphasis(1, progress) == progress, "incoming size");
        }
        Component cell = renderer.getListCellRendererComponent(list, second, 1, false, false);
        cell.setSize(list.getWidth(), height);
        cell.doLayout();
        int subY = renderer.getSubLyricLabel().getY();
        renderer.setRow(2);
        check(renderer.emphasis(1, 0) <= 1 && renderer.emphasis(2, 0) == 0, "rapid transition");
        renderer.getListCellRendererComponent(list, second, 1, false, false);
        cell.doLayout();
        check(height == renderer.getStableCellHeight(list, second, 1, list.getWidth())
                && subY == renderer.getSubLyricLabel().getY(), "translation moved");
        ThemeManager.reduceMotion = true;
        renderer.setRow(0);
        check(renderer.emphasis(0, 0) == 1 && !renderer.getFontTimer().isRunning(), "reduced motion");
    }

    // 模拟窄窗口两端和顶部的悬停，校验相对鼠标的坐标及主题透明边缘。
    private static void preview() {
        JRootPane root = new JRootPane();
        root.setSize(ScaleUtil.scale(340), ScaleUtil.scale(300));
        root.doLayout();
        root.getContentPane().setLayout(null);
        CustomSlider slider = new CustomSlider();
        root.getContentPane().add(slider);
        slider.setBounds(0, ScaleUtil.scale(242), root.getWidth(), ScaleUtil.scale(24));
        slider.setToolTipText("01:23\n夜空 <月光> & 岸边走过的人，a long line with special characters");
        CustomToolTip tip = slider.createToolTip();
        check(!tip.isOpaque() && tip.getComponent() == slider, "tooltip theme");
        for (int x : new int[]{0, slider.getWidth() / 2, slider.getWidth() - 1}) {
            Point point = location(slider, x);
            Dimension size = tip.getPreferredSize();
            check(point.x >= 0 && point.x + size.width <= root.getWidth(), "horizontal clipping");
            check(point.y + size.height <= 0 && point.y >= -slider.getY(), "not above slider");
        }
        slider.setLocation(0, 0);
        check(location(slider, 0).y >= slider.getHeight(), "missing below fallback");
        slider.setToolTipText(null);
        check(location(slider, 0) == null, "stale preview");
    }

    // 直接走 Swing 提示框的位置计算逻辑。
    private static Point location(CustomSlider slider, int x) {
        return slider.getToolTipLocation(new MouseEvent(slider, MouseEvent.MOUSE_MOVED,
                System.currentTimeMillis(), 0, x, 5, 0, false));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
