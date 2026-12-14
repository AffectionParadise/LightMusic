package net.doge.ui;

import net.doge.ui.core.animation.ComponentChangeFadingAnimation;
import net.doge.infra.image.DeviceLayer;
import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.textfield.CustomTextField;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

// 离屏验证切页时只绘制一次子树、恢复实时绘制，以及按钮隐藏后取消高亮。
public final class PageTransitionChecks {
    private static final class Page extends CustomBox {
        int paints;

        Page() {
            super(BoxLayout.Y_AXIS);
            setSize(400, 280);
        }

        @Override
        public boolean isShowing() {
            return true;
        }

        @Override
        protected void paintComponent(Graphics g) {
            paints++;
            g.setColor(Color.BLUE);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.DIALOG, Font.PLAIN, 15));
            g.drawString("Music 123 / 播放队列", 9, 33);
        }
    }

    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        boolean previous = ThemeManager.reduceMotion;
        CountDownLatch done = new CountDownLatch(1);
        AtomicInteger swaps = new AtomicInteger();
        try {
            ThemeManager.reduceMotion = false;
            SwingUtilities.invokeAndWait(() -> {
                checkGlyphs();
                checkHover();
                for (double scale : new double[]{1, 1.25, 1.5, 1.75, 2}) {
                    checkPopupText(scale);
                    checkTextFrame(scale);
                    checkSearchText(scale, true);
                    checkSearchText(scale, false);
                }
                Page from = new Page(), to = new Page();
                BufferedImage image = new BufferedImage(400, 280, BufferedImage.TYPE_INT_ARGB);
                Timer draw = new Timer(8, e -> {
                    Graphics2D g = image.createGraphics();
                    try {
                        (swaps.get() == 0 ? from : to).paint(g);
                    } finally {
                        g.dispose();
                    }
                });
                ComponentChangeFadingAnimation transition = new ComponentChangeFadingAnimation(from, to,
                        (a, b) -> swaps.incrementAndGet(), (a, b) -> {
                    draw.stop();
                    if (ComponentChangeFadingAnimation.active(from) || ComponentChangeFadingAnimation.active(to))
                        throw new AssertionError("Unreleased frame");
                    if (from.paints != 1 || to.paints != 1)
                        throw new AssertionError("Subtree paints " + from.paints + "/" + to.paints);
                    Graphics2D g = image.createGraphics();
                    to.paint(g);
                    g.dispose();
                    if (to.paints != 2) throw new AssertionError("Frozen target");
                    done.countDown();
                });
                transition.transition();
                draw.start();
            });
            if (!done.await(4, TimeUnit.SECONDS) || swaps.get() != 1) throw new AssertionError("Transition");
        } finally {
            ThemeManager.reduceMotion = previous;
        }
    }

    // 首帧与原页面的文字像素应一致，底栏采样也不能改变页面快照。
    private static void checkTextFrame(double scale) {
        Page page = new Page();
        ComponentChangeFadingAnimation transition = new ComponentChangeFadingAnimation(page, new Page(), null, null);
        int[] original = render(page, scale);
        transition.transition();
        try {
            int[] first = render(page, scale);
            if (!java.util.Arrays.equals(original, first)) throw new AssertionError("Text changed at " + scale);
            render(page, 0.2);
            if (!java.util.Arrays.equals(first, render(page, scale)) || page.paints != 2)
                throw new AssertionError("Frame replaced during backdrop sampling");
        } finally {
            transition.force();
        }
    }

    // 动画末帧与直接绘制必须使用相同的字形覆盖率，包含非整数屏幕原点。
    private static void checkPopupText(double scale) {
        int[][] pixels = new int[2][];
        DeviceLayer layer = new DeviceLayer();
        for (int pass = 0; pass < 2; pass++) {
            BufferedImage image = new BufferedImage(420, 100, BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g = image.createGraphics();
            try {
                g.scale(scale, scale);
                g.translate(3, 5);
                g.setFont(new Font(Font.DIALOG, Font.PLAIN, 15));
                g.setColor(new Color(200, 192, 180));
                java.util.function.Consumer<Graphics2D> paint = canvas ->
                        GraphicsUtil.text(canvas).drawString("歌词样式 / Music 123", 5, 24);
                if (pass == 0) paint.accept(g);
                else {
                    layer.render(g, 192, 38, paint);
                    layer.draw(g, 0, 0);
                }
            } finally {
                g.dispose();
            }
            pixels[pass] = image.getRGB(0, 0, 420, 100, null, 0, 420);
        }
        if (!java.util.Arrays.equals(pixels[0], pixels[1])) throw new AssertionError("Popup text changed at " + scale);
    }

    // 小字号与重字重采用相同的轮廓度量，切换透明图层时不能重新对齐到整数栅格。
    private static void checkGlyphs() {
        int previous = Fonts.currFont;
        try {
            Fonts.setCurrentFont(2);
            for (int size : new int[]{16, 20, 30}) {
                Font font = Fonts.NORMAL.deriveFont((float) size);
                BufferedImage image = new BufferedImage(280, 48, BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D g = image.createGraphics();
                try {
                    GraphicsUtil.text(g);
                    if (!g.getFontRenderContext().usesFractionalMetrics())
                        throw new AssertionError("Glyphs snapped to whole pixels");
                    g.setFont(font);
                    g.drawString("落带藏(live)", 0, 35);
                    var first = g.getFontRenderContext();
                    g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
                    GraphicsUtil.prepareTextLayer(g);
                    if (!first.equals(g.getFontRenderContext())) throw new AssertionError("Text layer metrics");
                } finally {
                    g.dispose();
                }
            }
        } finally {
            Fonts.setCurrentFont(previous);
        }
    }

    private static int[] render(Page page, double scale) {
        BufferedImage image = new BufferedImage(400, 100, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        try {
            g.scale(scale, scale);
            g.translate(3, 5);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            if (scale < 1) page.printAll(g);
            else page.paint(g);
        } finally {
            g.dispose();
        }
        return image.getRGB(0, 0, 400, 100, null, 0, 400);
    }

    // 透明快照必须保留半透明输入框、关键词背景上中英文字形的抗锯齿边缘。
    private static void checkSearchText(double scale, boolean html) {
        CustomBox page = new CustomBox(BoxLayout.Y_AXIS) {
            @Override
            public boolean isShowing() {
                return true;
            }
        };
        page.setSize(480, 100);
        CustomTextField search = new CustomTextField(20, true);
        search.setHintText("单曲 / 歌手 / 专辑 / 歌词 / 节目");
        search.setBounds(9, 4, 420, 40);
        page.add(search);
        DialogButton keyword = new DialogButton("我不难过", Color.WHITE, html);
        keyword.setBounds(9, 51, 160, 44);
        page.add(keyword);
        DialogButton english = new DialogButton("Time machine", new Color(164, 176, 193), html);
        english.setBounds(180, 51, 225, 44);
        page.add(english);
        int[] direct = searchPixels(page, scale);
        ComponentChangeFadingAnimation transition = new ComponentChangeFadingAnimation(page, new Page(), null, null);
        transition.transition();
        try {
            int[] cached = searchPixels(page, scale);
            for (int i = 0; i < direct.length; i++)
                for (int shift = 0; shift < 24; shift += 8)
                    if (Math.abs((direct[i] >> shift & 255) - (cached[i] >> shift & 255)) > 2)
                        throw new AssertionError("Search text fringe at scale " + scale + ", HTML " + html + ", pixel " + i);
        } finally {
            transition.force();
        }
    }

    // 在非黑底色上比较实际合成结果，白字和灰色提示文字都要覆盖。
    private static int[] searchPixels(JComponent page, double scale) {
        int w = (int) (page.getWidth() * scale), h = (int) (page.getHeight() * scale);
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(new Color(90, 65, 45));
            g.fillRect(0, 0, w, h);
            g.scale(scale, scale);
            page.paint(g);
        } finally {
            g.dispose();
        }
        return image.getRGB(0, 0, w, h, null, 0, w);
    }

    private static void checkHover() {
        DialogButton button = new DialogButton("test", Color.WHITE) {
            @Override
            public boolean isShowing() {
                return isVisible();
            }
        };
        button.setSize(130, 42);
        int resting = pixel(button);
        button.setHighlightBg(true);
        if (pixel(button) == resting) throw new AssertionError("No hover");
        button.setVisible(false);
        button.dispatchEvent(new HierarchyEvent(button, HierarchyEvent.HIERARCHY_CHANGED, button, null,
                HierarchyEvent.SHOWING_CHANGED));
        button.setVisible(true);
        if (pixel(button) != resting) throw new AssertionError("Stale hover");
        button.setHighlightBg(true);
        button.setEnabled(false);
        button.dispatchEvent(new MouseEvent(button, MouseEvent.MOUSE_ENTERED, 0, 0, 2, 2, 0, false));
        button.setEnabled(true);
        if (pixel(button) != resting) throw new AssertionError("Disabled hover");
    }

    private static int pixel(DialogButton button) {
        BufferedImage image = new BufferedImage(130, 42, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        button.paint(g);
        g.dispose();
        return image.getRGB(12, 20);
    }
}
