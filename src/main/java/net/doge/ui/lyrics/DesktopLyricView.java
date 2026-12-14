package net.doge.ui.lyrics;

import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ImageSampling;
import net.doge.infra.image.ScaleUtil;
import net.doge.lyrics.Statement;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.ui.typography.Fonts;

import javax.swing.*;
import java.awt.*;
import java.awt.font.TextAttribute;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static net.doge.infra.image.ScaleUtil.scale;
import static net.doge.ui.lyrics.DesktopLyricOptions.*;

// 桌面窗口和设置预览共用排版、高亮与合成，帧推进完全由媒体时钟驱动。
public final class DesktopLyricView extends JComponent {
    private static final ThreadPoolExecutor PREPARE = new ThreadPoolExecutor(0, 1, 10, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(1), task -> {
        Thread thread = new Thread(task, "desktop-lyric-layout");
        thread.setDaemon(true);
        return thread;
    }, new ThreadPoolExecutor.DiscardOldestPolicy());
    private final DesktopLyricOptions options;
    private Font primary, secondary;
    private int firstHeight, secondHeight, rows, inset, overlap, subtitleInset;
    private Color accent, text, subtitle, light, backing;
    private float opacity;
    private DesktopLyricLine main, upcoming;
    private DesktopLyricLine[] subtitles = new DesktopLyricLine[0];
    private LyricProgress frame;
    private long revision, changed;
    private BufferedImage previous, layer;
    private boolean editing, interactive, snap;
    private final Timer transition = new Timer(16, e -> fade());

    // 保持窗口透明，编辑时提供轻量底衬和两侧拖拽提示。
    public DesktopLyricView(DesktopLyricOptions options) {
        this.options = options;
        setOpaque(false);
    }

    // 全曲一次估算副行高度，缺译文的单句不改变主行基线。
    public int configure(List<Statement> song, int width, int size, float opacity) {
        release();
        this.opacity = opacity;
        primary = Fonts.NORMAL.deriveFont((float) size)
                .deriveFont(Collections.singletonMap(TextAttribute.TRACKING, .045f));
        secondary = Fonts.NORMAL.deriveFont(Math.max(scale(13), size * (options.layout == SING_ALONG ? .6f : .46f)));
        inset = Math.max(scale(8), size / 5);
        subtitleInset = DesktopLyricLine.padding(size, true) - DesktopLyricLine.padding(secondary.getSize(), false);
        firstHeight = getFontMetrics(primary).getHeight() + Math.round(size * .6f);
        FontMetrics metrics = getFontMetrics(secondary);
        secondHeight = metrics.getHeight() + Math.max(scale(5), size / 10);
        // 主行下方给光辉留出的透明空间可以与副行上方留白共用。
        overlap = Math.round(size * .39f);
        rows = options.layout == SING_ALONG ? 1 : 0;
        if (options.layout == BILINGUAL && song != null) {
            for (Statement line : song) {
                if (!line.hasSubLyric()) continue;
                rows = 1;
                if (metrics.stringWidth(line.getSubLyric()) > subtitleWidth(width)) {
                    rows = 2;
                    break;
                }
            }
        }
        refreshColors();
        return firstHeight + secondHeight * rows - (rows > 0 ? overlap : 0) + scale(6);
    }

    // 换行估算与实际排版使用同一可用宽度。
    private int subtitleWidth(int width) {
        return Math.max(1, width - 2 * (inset + DesktopLyricLine.padding(primary.getSize(), true)));
    }

    // 主题切换时仅替换颜色，字形和滚动进度保持不变。
    public void refreshColors() {
        ThemeColors theme = ThemeManager.target();
        boolean independent = ThemeManager.desktopIndependent;
        accent = independent ? ThemeManager.desktopAccent : theme.highlight;
        text = independent ? ThemeManager.desktopText : theme.lyric;
        subtitle = independent ? text : theme.subLyric;
        light = independent ? accent : theme.glow;
        backing = theme.elevated;
        if (options.background == CONTRAST) {
            backing = ColorContrast.readable(text);
            text = ColorContrast.ensure(text, backing, 7);
            subtitle = ColorContrast.ensure(subtitle, backing, 7);
            accent = ColorContrast.ensure(accent, backing, 5);
        }
        transition.stop();
        previous = null;
        repaint();
    }

    // 独立调节文字透明度，不使已排版的内容失效。
    void opacity(float alpha) {
        opacity = alpha;
        repaint();
    }

    // 允许在字间空白处稳定接收悬停事件，锁定时不额外占用鼠标区域。
    void interactive(boolean enabled) {
        interactive = enabled;
        repaint();
    }

    // 编辑提示不改变文字位置。
    void edit(boolean active) {
        editing = active;
        repaint();
    }

    // 释放当前歌曲缓存并作废尚未返回的排版任务。
    void release() {
        revision++;
        transition.stop();
        previous = layer = null;
        main = upcoming = null;
        frame = null;
        subtitles = new DesktopLyricLine[0];
        repaint();
    }

    // 返回同一句已匹配的副行，跟唱只读取下一句原文。
    static String subtitle(int layout, LyricProgress value) {
        if (layout == BILINGUAL && value.line.hasSubLyric()) return value.line.getSubLyric();
        if (layout == SING_ALONG && value.next != null) return value.next.getPlainLyric();
        return "";
    }

    // 切歌和手动定位不保留旧画面，正常跟唱才交叉淡化。
    void update(LyricProgress value) {
        boolean changedLine = frame == null || frame.line != value.line || frame.next != value.next;
        if (!changedLine && !value.seek && frame.elapsed == value.elapsed && frame.duration == value.duration) return;
        if (value.seek || changedLine) {
            transition.stop();
            previous = null;
            if (changedLine) {
                boolean adjacent = frame != null && frame.next == value.line;
                if (adjacent && !value.seek && options.layout == SING_ALONG && !ThemeManager.reduceMotion && layer != null) {
                    previous = layer;
                    layer = null;
                    changed = System.nanoTime();
                    transition.start();
                }
                main = adjacent && upcoming != null ? upcoming
                        : new DesktopLyricLine(value.line.getPlainLyric(), primary, value.line);
                prepareNext(value.next);
                String sub = subtitle(options.layout, value);
                String[] lines = rows == 0 || sub.isEmpty() ? new String[0] : rows == 1 ? new String[]{sub}
                        : new LyricTextLayout(sub, secondary).subtitleLines(subtitleWidth(getWidth()));
                subtitles = new DesktopLyricLine[lines.length];
                for (int i = 0; i < lines.length; i++) subtitles[i] = new DesktopLyricLine(lines[i], secondary, null);
            }
            snap = true;
        }
        frame = value;
        repaint();
    }

    // 后台只处理下一行的文本和字体快照，按版本丢弃旧结果。
    private void prepareNext(Statement next) {
        long token = ++revision;
        upcoming = null;
        if (next == null || !isShowing()) return;
        String lyric = next.getLyric();
        double density = ScaleUtil.deviceScale(this);
        Font font = primary;
        Color active = accent, normal = text, halo = light;
        boolean strong = options.background == CONTRAST, reduced = ThemeManager.reduceMotion, simulate = options.simulate;
        PREPARE.execute(() -> {
            Statement snapshot = new Statement(lyric);
            DesktopLyricLine line = new DesktopLyricLine(snapshot.getPlainLyric(), font, snapshot);
            line.setDensity(density);
            line.warm(active, normal, halo, strong, !reduced && (simulate || line.timing.isByWord()));
            SwingUtilities.invokeLater(() -> {
                if (token == revision && isShowing()) upcoming = line;
            });
        });
    }

    // 动画结束立即停表，暂停时不持续重绘。
    private void fade() {
        if (!isShowing() || ThemeManager.reduceMotion || System.nanoTime() - changed >= 140_000_000L) {
            transition.stop();
            previous = null;
        }
        repaint();
    }

    // 主行和副行独立滚动，整层合成避免边缘渐隐擦掉背景。
    private void compose(double density) {
        int width = getWidth() - 2 * inset;
        int w = ImageSampling.pixels(getWidth(), density), h = ImageSampling.pixels(getHeight(), density);
        if (previous != null && (previous.getWidth() != w || previous.getHeight() != h)) previous = null;
        if (layer == null || layer.getWidth() != w || layer.getHeight() != h)
            layer = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = layer.createGraphics();
        try {
            g.setComposite(AlphaComposite.Clear);
            g.fillRect(0, 0, w, h);
            g.setComposite(AlphaComposite.SrcOver);
            g.scale(density, density);
            g.translate(inset, scale(3));
            boolean strong = options.background == CONTRAST;
            boolean reduced = ThemeManager.reduceMotion;
            int center = firstHeight / 2;
            main.paint(g, center, width, options, accent, text, light, frame, snap, reduced);
            center += (firstHeight + secondHeight) / 2 - overlap;
            g.translate(subtitleInset, 0);
            g.setComposite(AlphaComposite.SrcOver.derive(strong ? 1f : options.layout == SING_ALONG ? .76f : .94f));
            for (DesktopLyricLine line : subtitles) {
                line.paint(g, center, width - 2 * subtitleInset, options, accent, subtitle, light, frame, snap, reduced);
                center += secondHeight;
            }
            snap = false;
        } finally {
            g.dispose();
        }
    }

    // 浏览时透明，底衬与歌词透明度分别控制。
    @Override
    protected void paintComponent(Graphics graphics) {
        if (frame == null && !editing) return;
        Graphics2D g = GraphicsUtil.setup(graphics.create());
        try {
            if (interactive && !editing && options.background == CLEAR && main != null) {
                // Windows 逐像素透明窗口会让全透明处的鼠标事件落到下层，仅连接文字间隙。
                int width = main.width;
                for (DesktopLyricLine line : subtitles) width = Math.max(width, line.width);
                if (width > 0) {
                    int span = Math.min(width + inset * 2, getWidth());
                    int x = options.alignment == 0 ? 0 : options.alignment == 2 ? getWidth() - span : (getWidth() - span) / 2;
                    g.setColor(new Color(0, 0, 0, 1));
                    g.fillRect(x, 0, span, getHeight());
                }
            }
            if (editing || options.background != CLEAR) {
                int arc = scale(18);
                float alpha = options.background == CLEAR ? .2f : options.backingOpacity / 100f;
                g.setComposite(AlphaComposite.SrcOver.derive(alpha));
                g.setColor(backing);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                if (editing) {
                    g.setColor(ThemeManager.colors().text);
                    g.setComposite(AlphaComposite.SrcOver.derive(.7f));
                    for (int x : new int[]{scale(4), getWidth() - scale(7)})
                        g.fillRoundRect(x, getHeight() / 3, scale(3), getHeight() / 3, scale(3), scale(3));
                }
            }
            if (frame == null) return;
            compose(Math.clamp(g.getTransform().getScaleX(), 1, 4));
            float blend = previous == null ? 1 : Math.min(1f, (System.nanoTime() - changed) / 140_000_000f);
            if (blend < 1) {
                g.setComposite(AlphaComposite.SrcOver.derive((1 - blend) * opacity));
                ImageSampling.draw(g, previous, 0, 0, getWidth(), getHeight());
            }
            g.setComposite(AlphaComposite.SrcOver.derive(blend * opacity));
            ImageSampling.draw(g, layer, 0, 0, getWidth(), getHeight());
        } finally {
            g.dispose();
        }
    }
}
