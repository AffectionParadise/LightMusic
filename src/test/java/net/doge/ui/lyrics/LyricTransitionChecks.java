package net.doge.ui.lyrics;

import net.doge.infra.image.ScaleUtil;
import net.doge.lyrics.Statement;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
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
                frameClock();
                longLine();
                rowMotion();
                transition();
                preview();
            } finally {
                ThemeManager.reduceMotion = saved;
            }
        });
        System.out.println("Lyric transitions, timing and slider preview passed");
    }

    // 歌词按各行延迟启动，模拟一次较长帧后仍能收敛到累积行高对应的位置。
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
