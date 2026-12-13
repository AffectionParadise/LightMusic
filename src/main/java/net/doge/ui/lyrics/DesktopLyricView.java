package net.doge.ui.lyrics;

import net.doge.infra.image.GraphicsUtil;
import net.doge.lyrics.Statement;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.ui.typography.Fonts;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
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
    private int firstHeight, secondHeight, rows, inset;
    private Color accent, text, backing;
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
        primary = Fonts.NORMAL.deriveFont(Font.BOLD, (float) size);
        secondary = Fonts.NORMAL.deriveFont(size * .68f);
        inset = Math.max(scale(8), size / 5);
        firstHeight = getFontMetrics(primary).getHeight() + Math.max(scale(12), size / 3);
        FontMetrics metrics = getFontMetrics(secondary);
        secondHeight = metrics.getHeight() + Math.max(scale(7), size / 6);
        rows = options.layout == SING_ALONG ? 1 : 0;
        if (options.layout == BILINGUAL && song != null) {
            for (Statement line : song) {
                if (!line.hasSubLyric()) continue;
                rows = 1;
                if (metrics.stringWidth(line.getSubLyric()) > width - inset * 2 - size / 4) {
                    rows = 2;
                    break;
                }
            }
        }
        refreshColors();
        return firstHeight + secondHeight * rows + scale(6);
    }

    // 主题切换时仅替换颜色，字形和滚动进度保持不变。
    public void refreshColors() {
        accent = ThemeManager.desktopIndependent ? ThemeManager.desktopAccent : ThemeManager.target().highlight;
        text = ThemeManager.desktopIndependent ? ThemeManager.desktopText : ThemeManager.target().lyric;
        backing = ThemeManager.target().elevated;
        if (options.background == CONTRAST) {
            backing = ColorContrast.readable(text);
            text = ColorContrast.ensure(text, backing, 7);
            accent = ColorContrast.ensure(accent, backing, 5);
        }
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
                        : new LyricTextLayout(sub, secondary).subtitleLines(Math.max(1, getWidth() - 2 * inset - primary.getSize() / 4));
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
        Font font = primary;
        Color active = accent, normal = text;
        boolean strong = options.background == CONTRAST, reduced = ThemeManager.reduceMotion;
        PREPARE.execute(() -> {
            Statement snapshot = new Statement(lyric);
            DesktopLyricLine line = new DesktopLyricLine(snapshot.getPlainLyric(), font, snapshot);
            line.warm(active, normal, strong, reduced);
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
    private void compose() {
        int width = getWidth() - 2 * inset;
        if (layer == null || layer.getWidth() != getWidth() || layer.getHeight() != getHeight())
            layer = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = layer.createGraphics();
        try {
            g.setComposite(AlphaComposite.Clear);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setComposite(AlphaComposite.SrcOver);
            g.translate(inset, scale(3));
            boolean strong = options.background == CONTRAST;
            boolean reduced = ThemeManager.reduceMotion;
            double pos = frame.ratio(main.timing, true, 0);
            double ahead = frame.ratio(main.timing, true, .12);
            int center = firstHeight / 2;
            main.paint(g, center, width, options.alignment, accent, text, strong, frame.ratio(main.timing, options.simulate, 0),
                    pos, ahead, frame.elapsed, snap, reduced);
            center += (firstHeight + secondHeight) / 2;
            g.setComposite(AlphaComposite.SrcOver.derive(strong ? 1f : .8f));
            for (DesktopLyricLine line : subtitles) {
                line.paint(g, center, width, options.alignment, accent, text, strong, 0,
                        frame.fraction(frame.elapsed), frame.fraction(frame.elapsed + .12), frame.elapsed, snap, reduced);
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
            compose();
            float blend = previous == null ? 1 : Math.min(1f, (System.nanoTime() - changed) / 140_000_000f);
            if (blend < 1) {
                g.setComposite(AlphaComposite.SrcOver.derive((1 - blend) * opacity));
                g.drawImage(previous, 0, 0, null);
            }
            g.setComposite(AlphaComposite.SrcOver.derive(blend * opacity));
            g.drawImage(layer, 0, 0, null);
        } finally {
            g.dispose();
        }
    }
}
