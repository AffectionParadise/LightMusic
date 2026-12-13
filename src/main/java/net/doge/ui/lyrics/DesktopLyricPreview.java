package net.doge.ui.lyrics;

import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.lyrics.Statement;
import net.doge.ui.theme.ThemeManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.function.Supplier;

import static net.doge.infra.image.ScaleUtil.scale;

// 设置页使用独立的示例时钟，切换样式不改变当前播放或持久化设置。
public final class DesktopLyricPreview extends JComponent {
    private final DesktopLyricOptions options = new DesktopLyricOptions();
    private final DesktopLyricView view = new DesktopLyricView(options);
    private final Supplier<BufferedImage> background;
    private final Timer timer = new Timer(33, e -> tick());
    private Statement line, next;
    private int sample, lastWidth;
    private float opacity;
    private long start;

    // 离开设置页立即停表，不在后台刷新样例。
    public DesktopLyricPreview(Supplier<BufferedImage> background) {
        this.background = background;
        setLayout(null);
        add(view);
        setPreferredSize(new Dimension(scale(280), scale(126)));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, scale(126)));
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0) return;
            if (isShowing()) refresh();
            else {
                timer.stop();
                view.release();
                lastWidth = 0;
            }
        });
    }

    // 只更新草稿，三种背景用于检查浅底、深底和复杂图案下的可读性。
    public void sample(int layout, int backdrop, int alignment, int sample, boolean simulate, int backingOpacity, float opacity) {
        options.layout = layout;
        options.background = backdrop;
        options.alignment = alignment;
        options.simulate = simulate;
        options.backingOpacity = backingOpacity;
        this.sample = sample;
        this.opacity = Math.max(.2f, opacity);
        refresh();
    }

    // 应用主题、语言或字体后同时刷新预览，并重新检查减少动态效果选项。
    public void refresh() {
        timer.stop();
        lastWidth = 0;
        doLayout();
        if (isShowing() && !ThemeManager.reduceMotion) timer.start();
        repaint();
    }

    // 按可用宽度重排，示例语言随界面切换。
    @Override
    public void doLayout() {
        int w = getWidth() - scale(12);
        if (w <= 0 || w == lastWidth) return;
        lastWidth = w;
        line = new Statement(0, I18n.getText("lyrics.desktop.sample"), I18n.getText("lyrics.desktop.sampleSub"));
        next = new Statement(9, I18n.getText("lyrics.desktop.sampleNext"));
        int h = view.configure(Arrays.asList(line, next), w, scale(26), opacity);
        view.setBounds(scale(6), (getHeight() - h) / 2, w, h);
        start = System.nanoTime() - 3_300_000_000L;
        tick();
    }

    // 动态效果关闭时保持半句已唱的静态预览。
    private void tick() {
        if (line == null) return;
        if (ThemeManager.reduceMotion || !getVisibleRect().isEmpty()) {
            double seconds = ThemeManager.reduceMotion ? 4.5 : (System.nanoTime() - start) / 1e9 % 10;
            view.update(new LyricProgress(line, next, seconds, 9, false));
        }
        if (ThemeManager.reduceMotion) timer.stop();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = GraphicsUtil.setup(graphics.create());
        int w = getWidth(), h = getHeight();
        g.clip(new RoundRectangle2D.Double(0, 0, w, h, scale(14), scale(14)));
        g.setColor(sample == 0 ? new Color(0xF2F4F6) : new Color(0x20242D));
        g.fillRect(0, 0, w, h);
        if (sample == 2) {
            BufferedImage image = background.get();
            if (image != null) g.drawImage(image, 0, 0, w, h, null);
        }
        g.dispose();
    }
}
