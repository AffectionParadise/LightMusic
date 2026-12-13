package net.doge.ui.lyrics;

import lombok.Data;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ImageUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.lyrics.Statement;
import net.doge.ui.theme.Colors;
import net.doge.ui.theme.ThemeManager;
import net.doge.util.core.math.MathUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;
import java.text.Bidi;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Data
public class HighlightLyric {
    private static final Pattern WORD_TIMING_PATTERN = Pattern.compile("<(-?\\d+),(-?\\d+)>");
    private static final int[] EMPTY_INTS = new int[0];
    private static final long[] EMPTY_LONGS = new long[0];
    private static final float[] EMPTY_FLOATS = new float[0];

    // 共享的阴影滤镜串行工作，快速定位时只保留最近两条待处理的歌词。
    private static final ThreadPoolExecutor EFFECTS = new ThreadPoolExecutor(0, 1, 10, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(2), HighlightLyric::effectsThread, new ThreadPoolExecutor.DiscardOldestPolicy());

    // 空闲时释放线程，退出播放器时不等待滤镜计算。
    private static Thread effectsThread(Runnable task) {
        Thread worker = new Thread(task, "lyric-effects");
        worker.setDaemon(true);
        return worker;
    }

    // 尺寸
    private int width;
    private int height;
    private int iconHeight;
    // 歌词
    private double time;
    private String lyric;
    private String plainLyric;
    // 字体
    private Font labelFont;
    // 是否为桌面歌词
    private boolean isDesktopLyric;
    // 颜色
    private Color c1;
    private Color c2;
    // 比率
    private double ratio;
    // 宽度限制
    private int widthThreshold;
    // 阴影水平偏移
    private int shadowHOffset;
    // 是否逐字
    private boolean isByWord;
    // 渐隐宽度
    private int fadeWidth;

    // 输出的歌词图像
    private BufferedImage img;
    // 走过的歌词图像
    private BufferedImage imgL;
    // 歌词的光辉效果图像
    private BufferedImage imgGlow;
    // 每段歌词带两侧渐隐的光辉图像
    private BufferedImage[] wordGlowImages;
    // 未走过的歌词图像
    private BufferedImage imgR;
    private ImageIcon imgIcon;

    private boolean rightToLeft;
    private boolean mixedDirections;

    // 最小上浮动画时间
    private final long minDropDuration = 100;
    // 最大简单上浮动画时间
    private final long maxSimpleDropDuration = 1000;
    // 起始/经过/结束位移
    private final int startDrop = ScaleUtil.scale(3);
    private final double interpolarX = 0.5;
    private final int topDrop = ScaleUtil.scale(-2);
    private final int destDrop = ScaleUtil.scale(0);
    // 每个字(也有可能是一段)的下坠高度
    public int[] wordDrops = EMPTY_INTS;
    public int[] wordDropOrigins = EMPTY_INTS;
    public int[] wordDropGaps = EMPTY_INTS;

    // 光辉效果出现要求的字(段)最小持续时间
    private final long glowOccurrenceDemand = 1000;
    // 光辉效果透明度变化函数参数(在 x 点达到最大，然后在 y 点开始减小)
    private final double glowX = 0.3;
    private final double glowY = 0.8;
    // 每个字(也有可能是一段)的光辉透明度
    private float[] wordGlowOpacities = EMPTY_FLOATS;

    // 每个字(也有可能是一段)的宽度
    private int[] wordWidths = EMPTY_INTS;
    // 字(也有可能是一段)宽度前缀和
    private int[] wordWidthPrefixSums = EMPTY_INTS;
    // 每个字(也有可能是一段)相对当行的起始时间
    private long[] wordStarts = EMPTY_LONGS;
    // 每个字(也有可能是一段)的持续时间
    private long[] wordDurations = EMPTY_LONGS;

    /**
     * @param label          显示字体的标签
     * @param c1             颜色1(走过的颜色)
     * @param c2             颜色2(未走过的颜色)
     * @param ratio          颜色1所占全部的比值
     * @param isDesktopLyric 是否是桌面歌词
     * @param widthThreshold 文字最大宽度
     * @param glowRequired   是否生成光辉效果文字(此项防止歌词文字字体动画导致的性能损耗)
     */
    public HighlightLyric(JLabel label, Statement stmt, Color c1, Color c2, double ratio, boolean isDesktopLyric, int widthThreshold, boolean glowRequired) {
        this(label, stmt, c1, c2, ratio, isDesktopLyric, widthThreshold, glowRequired, null);
    }

    // 高亮时复用列表已经测量过的字素和排版。
    HighlightLyric(JLabel label, Statement stmt, Color c1, Color c2, double ratio, boolean isDesktopLyric,
                   int widthThreshold, boolean glowRequired, LyricTextLayout layout) {
        this.c1 = c1;
        this.c2 = c2;
        this.isDesktopLyric = isDesktopLyric;
        this.widthThreshold = Math.max(1, widthThreshold);
        this.shadowHOffset = ScaleUtil.scale(isDesktopLyric ? 3 : 0);

        TextLayout shaped = initTiming(stmt, label.getFont(), layout, false);
        if (shaped == null) return;
        FontMetrics labelMetrics = label.getFontMetrics(labelFont);
        height = getImageHeight(labelMetrics);
        int dy = Math.max((int) Math.ceil(shaped.getAscent()),
                height - labelFont.getSize() + (isDesktopLyric ? 0 : ScaleUtil.scale(5)));
        height = Math.max(height, dy + (int) Math.ceil(shaped.getDescent()) + startDrop);
        iconHeight = height;
        // 渐隐宽度根据字体大小决定
        fadeWidth = height / 2;

        // 构造一个具有指定尺寸及类型为预定义图像类型之一的 BufferedImage
        imgL = ImageUtil.createTransparentImage(width, height);
        imgR = ImageUtil.createTransparentImage(width, height);

        // 通过 BufferedImage 创建 Graphics2D 对象
        Graphics2D g1 = GraphicsUtil.setup(imgL.createGraphics());
        Graphics2D g2 = GraphicsUtil.setup(imgR.createGraphics());

        g1.setColor(c1);
        g2.setColor(ColorUtil.deriveAlpha(c2, 0.45f));
        drawShapedText(g1, shaped, dy);
        drawShapedText(g2, shaped, dy);
        g1.dispose();
        g2.dispose();
        if (isDesktopLyric || glowRequired && !mixedDirections) prepareEffects(glowRequired && !mixedDirections);
        if (ratio <= 1 && ratio >= 0) setRatio(ratio);
    }

    // 隐藏的桌面歌词只提供逐字时间轴，普通歌词连字形测量也可以跳过。
    HighlightLyric(Statement stmt, Font font) {
        this(stmt, font, null);
    }

    // 独立视图复用已排版的文本，只提取时间和字宽，不生成整行图片。
    HighlightLyric(Statement stmt, Font font, LyricTextLayout layout) {
        initTiming(stmt, font, layout, true);
    }

    // 计时和绘制使用同一份字素边界与实际字宽。
    private TextLayout initTiming(Statement stmt, Font font, LyricTextLayout layout, boolean timingOnly) {
        this.time = stmt.getTime();
        this.lyric = stmt.getLyric();
        this.plainLyric = stmt.getPlainLyric();
        labelFont = font;
        if (stmt.isEmpty() || timingOnly && lyric.equals(plainLyric)) return null;

        // 整行只排版一次，组合音标、代理对和 Emoji 序列共用字形边界
        String singleLine = plainLyric.replace('\r', ' ').replace('\n', ' ');
        LyricTextLayout text = layout != null && singleLine.equals(plainLyric) ? layout : new LyricTextLayout(singleLine, font);
        TextLayout shaped = text.singleLine();
        rightToLeft = !shaped.isLeftToRight();
        mixedDirections = new Bidi(singleLine, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT).isMixed();
        int[] caret = text.caretPositions(shaped);
        int contentWidth = Math.max(1, Math.max((int) Math.ceil(shaped.getAdvance()), (int) Math.ceil(shaped.getBounds().getMaxX())));
        caret[caret.length - 1] = contentWidth;
        initWordPositions(text, caret);

        width = contentWidth + 2 * shadowHOffset;
        return shaped;
    }

    // 先显示清晰文字，再在事件线程接收本行的阴影和光辉，异步结果不会覆盖其他行。
    private void prepareEffects(boolean glow) {
        BufferedImage source = imgL;
        boolean desktop = isDesktopLyric;
        Color textColor = c1;
        Color glowColor = desktop ? c1 : ThemeManager.target().glow;
        EFFECTS.execute(() -> {
            BufferedImage foreground = desktop ? ImageUtil.shadow(source, textColor) : source;
            BufferedImage halo = glow ? ImageUtil.glowShadow(foreground, glowColor) : null;
            SwingUtilities.invokeLater(() -> {
                imgL = foreground;
                imgGlow = halo;
                if (halo != null) wordGlowImages = new BufferedImage[wordWidths.length];
            });
        });
    }

    // 计算歌词总高度
    public static int getImageHeight(FontMetrics metrics) {
        return metrics.getHeight() + metrics.getFont().getSize();
    }

    private void drawShapedText(Graphics2D g, TextLayout shaped, int y) {
        if (rightToLeft) {
            g.translate(width, 0);
            g.scale(-1, 1);
        }
        shaped.draw(g, shadowHOffset, y);
    }

    // 逐字标记映射到字素边界，宽度与绘制使用同一次排版的光标位置
    private void initWordPositions(LyricTextLayout text, int[] caret) {
        int clusters = text.clusterCount();
        List<TimedSpan> timings = new ArrayList<>();
        Matcher matcher = WORD_TIMING_PATTERN.matcher(lyric);
        int offset = 0, previousEnd = 0;
        while (matcher.find()) {
            offset += matcher.start() - previousEnd;
            previousEnd = matcher.end();
            int index = text.clusterAtOrAfter(offset);
            if (index >= clusters || !timings.isEmpty() && index <= timings.get(timings.size() - 1).cluster) continue;
            try {
                long start = Long.parseLong(matcher.group(1));
                long duration = Math.max(0L, Long.parseLong(matcher.group(2)));
                if (timings.isEmpty() && index > 0)
                    timings.add(new TimedSpan(0, Math.min(0, start), Math.max(0, start)));
                if (!timings.isEmpty()) start = Math.max(start, timings.get(timings.size() - 1).start);
                timings.add(new TimedSpan(index, start, duration));
            } catch (NumberFormatException ignored) {
                // 超出时间范围的标记不参与染色
            }
        }
        isByWord = !timings.isEmpty();
        int partCount = isByWord ? timings.size() : clusters;
        if (isByWord) {
            wordStarts = new long[partCount];
            wordDurations = new long[partCount];
        }
        wordWidths = new int[partCount];
        wordWidthPrefixSums = new int[partCount];
        wordDrops = new int[partCount];
        wordDropOrigins = new int[partCount];
        wordDropGaps = new int[partCount];
        wordGlowOpacities = new float[partCount];

        Arrays.fill(wordDrops, startDrop);
        Arrays.fill(wordDropOrigins, startDrop);

        for (int part = 0; part < partCount; part++) {
            int from = part, to = part + 1;
            if (isByWord) {
                TimedSpan span = timings.get(part);
                from = span.cluster;
                to = part + 1 < partCount ? timings.get(part + 1).cluster : clusters;
                wordStarts[part] = span.start;
                wordDurations[part] = span.duration;
            }
            wordWidthPrefixSums[part] = caret[from];
            wordWidths[part] = caret[to] - caret[from];
        }
    }

    private static final class TimedSpan {
        final int cluster;
        final long start, duration;

        TimedSpan(int cluster, long start, long duration) {
            this.cluster = cluster;
            this.start = start;
            this.duration = duration;
        }
    }

    /**
     * 根据歌词时间计算比率
     *
     * @param currTime      当前播放时间
     * @param lineStartTime 当行歌词起始时间
     * @return
     */
    public double computeRatio(double currTime, double lineStartTime) {
        long currTimeMs = (long) (currTime * 1000), lineStartTimeMs = (long) (lineStartTime * 1000);
        long lineCurrTimeMs = currTimeMs - lineStartTimeMs;

        int wordStartIndex = binarySearchWordStartIndex(lineCurrTimeMs);
        if (wordStartIndex < 0) return 0;
        long wordStart = wordStarts[wordStartIndex];
        // 防止单字比率超出
        double wordRatio = Math.min(1, ((double) lineCurrTimeMs - wordStart) / wordDurations[wordStartIndex]);
        // 部分情况有 NAN 值
        if (Double.isNaN(wordRatio)) wordRatio = 1;
        double currWidth = wordWidthPrefixSums[wordStartIndex] + wordWidths[wordStartIndex] * wordRatio;
        int totalWidth = width - 2 * shadowHOffset;
        // 防止整句比率超出
        double ratio = Math.min(1, currWidth / totalWidth);
        return ratio;
    }

    // 查找起始时间不晚于当前时间的最后一段
    private int binarySearchWordStartIndex(long timeMs) {
        int left = 0, right = wordStarts.length;
        while (left < right) {
            int mid = left + (right - left) / 2;
            if (wordStarts[mid] <= timeMs) left = mid + 1;
            else right = mid;
        }
        return left - 1;
    }

    // 更新普通歌词特效参数
    public void updateNormalWordEffects(double currTime, double lineStartTime, double lineEndTime) {
        int wordWidthsLen = wordWidths.length;
        // 针对非逐字歌词，必须初始化每段起始/持续时间以后续计算特效参数
        if (wordStarts.length == 0 && wordWidthsLen > 0) {
            long lineStartTimeMs = (long) (lineStartTime * 1000), lineEndTimeMs = (long) (lineEndTime * 1000);
            long lineDurationMs = lineEndTimeMs - lineStartTimeMs;

            int totalWidth = width - 2 * shadowHOffset;
            long[] starts = new long[wordWidthsLen], durations = new long[wordWidthsLen];
            for (int i = 0; i < wordWidthsLen; i++) {
                starts[i] = lineDurationMs * wordWidthPrefixSums[i] / totalWidth;
                durations[i] = lineDurationMs * wordWidths[i] / totalWidth;
            }
            wordDurations = durations;
            wordStarts = starts;
        }
        updateWordEffects(currTime, lineStartTime);
    }

    // 更新逐字歌词特效参数
    public void updateWordEffects(double currTime, double lineStartTime) {
        long currTimeMs = (long) (currTime * 1000), lineStartTimeMs = (long) (lineStartTime * 1000);
        long lineCurrTimeMs = currTimeMs - lineStartTimeMs;
        for (int i = 0, len = wordStarts.length; i < len; i++) {
            long wordStart = wordStarts[i];
            long wordDuration = wordDurations[i];
            // Drop 动画进度，控制在 0-1 之间
            double wordElapsed = (double) lineCurrTimeMs - wordStart;
            double progress = MathUtil.clamp(wordElapsed / Math.max(minDropDuration, wordDuration), 0, 1);
            // 超出最大简单动画时间，使用曲线动画
            int wordDropOrigin = computeWordDrop(progress, wordDuration >= maxSimpleDropDuration);
            wordDropOrigins[i] = wordDropOrigin;
            wordDropGaps[i] = Math.abs(wordDropOrigin - wordDrops[i]);
            // 更新光辉透明度
            float glowOpacity = wordDuration < glowOccurrenceDemand ? 0f : computeGlowOpacity(progress);
            wordGlowOpacities[i] = glowOpacity;
        }
    }

    // 根据进度计算 Drop
    private int computeWordDrop(double progress, boolean useCurve) {
        if (useCurve)
            return (int) curveWordDrop(progress, startDrop, interpolarX, topDrop, destDrop);
        // 线性匀速
        return (int) (startDrop + (destDrop - startDrop) * progress);
    }

    // 下坠高度计算曲线：过 (0, a) 和 (1, b)，在中间插入 (t1, c) 的曲线，计算 t 处的值
    private double curveWordDrop(double t, double a, double t1, double c, double b) {
        // 使用正弦函数实现平滑的缓入缓出
        if (t <= t1) {
            // 第一段：正弦缓入
            double u = t / t1;
            double sinFactor = Math.sin(u * Math.PI / 2);
            return a + (c - a) * sinFactor;
        } else {
            // 第二段：正弦缓出
            double v = (t - t1) / (1 - t1);
            double sinFactor = Math.sin((1 - v) * Math.PI / 2);
            return b + (c - b) * sinFactor;
        }
    }

    // 根据进度计算光辉透明度
    private float computeGlowOpacity(double progress) {
        return (float) curveGlowOpacity(progress, glowX, glowY);
    }

    // 光辉透明度计算函数：过 (0, 0) 和 (1, 0)，在中间插入 (x, 1) 和 (y, 1) 的曲线，计算 t 处的值
    private double curveGlowOpacity(double t, double x, double y) {
        // 上升段：从 (0,0) 到 (x,1)，斜率为 1/x
        if (t <= x) return t / x;
            // 水平段：恒为 1
        else if (t <= y) return 1;
            // 下降段：从 (y,1) 到 (1,0)，斜率为 -1/(1-y)
        else return (1 - t) / (1 - y);
    }

    // 二分定位与可视范围相交的第一个字，保留在左边缘只露出一部分的字。
    private int firstVisibleWord(int left) {
        int low = 0, high = wordWidths.length;
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (shadowHOffset + wordWidthPrefixSums[mid] + wordWidths[mid] <= left) low = mid + 1;
            else high = mid;
        }
        return low;
    }

    // 只绘制可见片段，垂直偏移相同的连续文字合成一次图像拷贝。
    private void paintWords(Graphics2D g, BufferedImage layer, int left, int right) {
        if (left >= right) return;
        if (mixedDirections) {
            g.drawImage(layer, left, 0, right, height, left, 0, right, height, null);
            return;
        }
        int i = firstVisibleWord(left);
        while (i < wordWidths.length) {
            int start = Math.max(left, shadowHOffset + wordWidthPrefixSums[i]);
            if (start >= right) break;
            int drop = wordDrops[i], end;
            do {
                end = shadowHOffset + wordWidthPrefixSums[i] + wordWidths[i];
                i++;
            } while (i < wordWidths.length && end < right && wordDrops[i] == drop);
            end = Math.min(end, right);
            if (start < end) g.drawImage(layer, start, drop, end, height + drop, start, 0, end, height, null);
        }
    }

    // 在高亮与未唱部分的交界处渐隐。
    private void paintImgLFade(Graphics2D g2d, int t) {
        // 创建渐变覆盖层（使用透明到黑色的渐变，然后使用 DST_IN）
        GradientPaint fadeOverlay = new GradientPaint(t, 0, Colors.BLACK, t + fadeWidth, 0, Colors.TRANSPARENT, false);
        // 使用 DST_IN：目标在源内（移除透明覆盖的部分）
        g2d.setComposite(AlphaComposite.DstIn);
        g2d.setPaint(fadeOverlay);
        g2d.fillRect(t, 0, fadeWidth, height);
    }

    // 叠加左右渐隐的光辉，并限制在逐字高亮的绘制范围内
    private void paintWordGlows(Graphics2D g2d, int left, int paintEnd) {
        if (wordGlowImages == null) return;
        int fadeDistance = Math.max(1, height / 6);
        for (int i = firstVisibleWord(left - fadeDistance), len = wordWidths.length; i < len; i++) {
            int wordLeft = shadowHOffset + wordWidthPrefixSums[i];
            int glowLeft = Math.max(0, wordLeft - fadeDistance);
            if (glowLeft >= paintEnd) break;
            float glowOpacity = wordGlowOpacities[i];
            if (glowOpacity <= 0f || wordWidths[i] == 0) continue;

            BufferedImage glow = wordGlowImages[i];
            if (glow == null) {
                int glowRight = Math.min(width, wordLeft + wordWidths[i] + fadeDistance);
                if (glowRight <= glowLeft) continue;
                glow = wordGlowImages[i] = createWordGlow(glowLeft, glowRight, fadeDistance);
            }

            int drawWidth = Math.min(glow.getWidth(), paintEnd - glowLeft);
            int wordDrop = wordDrops[i];
            GraphicsUtil.srcOver(g2d, glowOpacity);
            g2d.drawImage(glow, glowLeft, wordDrop, glowLeft + drawWidth, wordDrop + height,
                    0, 0, drawWidth, height, null);
        }
        GraphicsUtil.srcOver(g2d);
    }

    // 缓存渐隐后的光辉图像，避免在播放时每帧重复生成
    private BufferedImage createWordGlow(int left, int right, int fadeDistance) {
        int glowWidth = right - left;
        BufferedImage glow = ImageUtil.createTransparentImage(glowWidth, height);
        Graphics2D g2d = glow.createGraphics();
        g2d.drawImage(imgGlow, 0, 0, glowWidth, height, left, 0, right, height, null);

        // 靠近行首或行尾时，给缩窄的光辉范围保留中心亮度
        int fade = Math.min(fadeDistance, (glowWidth - 1) / 2);
        if (fade > 0) {
            g2d.setComposite(AlphaComposite.DstIn);
            g2d.setPaint(new GradientPaint(0, 0, Colors.TRANSPARENT, fade, 0, Colors.BLACK));
            g2d.fillRect(0, 0, fade, height);
            int last = glowWidth - 1;
            g2d.setPaint(new GradientPaint(last - fade, 0, Colors.BLACK, last, 0, Colors.TRANSPARENT));
            g2d.fillRect(glowWidth - fade, 0, fade, height);
        }
        g2d.dispose();
        return glow;
    }

    // 复用可视窗口缓冲，长句滚动时只改变绘制范围。
    public void setRatio(double ratio) {
        if (width == 0 || height == 0) return;
        int pw = width - 2 * shadowHOffset, t = (int) Math.round(shadowHOffset + pw * ratio);
        int viewWidth = Math.min(width, widthThreshold);
        int viewStart = Math.max(0, Math.min((int) Math.round(width * ratio) - viewWidth / 2, width - viewWidth));
        // 合成与绘制都在事件线程执行，只有视口宽度变化时才重建帧缓冲。
        if (img == null || img.getWidth() != viewWidth) {
            img = ImageUtil.createTransparentImage(viewWidth, iconHeight);
            imgIcon = new ImageIcon(img);
        }
        Graphics2D g2d = GraphicsUtil.setup(img.createGraphics());
        g2d.setComposite(AlphaComposite.Clear);
        g2d.fillRect(0, 0, viewWidth, iconHeight);
        GraphicsUtil.srcOver(g2d);
        if (rightToLeft) {
            g2d.translate(viewWidth, 0);
            g2d.scale(-1, 1);
        }
        g2d.translate(-viewStart, 0);
        if (ratio > 0) {
            int end = Math.min(viewStart + viewWidth, t + fadeWidth);
            paintWords(g2d, imgL, viewStart, end);
            paintWordGlows(g2d, viewStart, end);
            paintImgLFade(g2d, t);
            // 背景覆盖前景的模式
            g2d.setComposite(AlphaComposite.DstOver);
        }
        // 绘制 imgR 右半部分
        paintWords(g2d, imgR, Math.max(viewStart, t), viewStart + viewWidth);
        if (isDesktopLyric && width > viewWidth) {
            // 在镜像坐标内一次遮罩已唱、未唱与光辉层，首尾完整露出。
            int end = viewStart + viewWidth;
            int fade = Math.min(fadeWidth, viewWidth / 2);
            paintScrollFade(g2d, viewStart, Math.min(fade, viewStart));
            paintScrollFade(g2d, end - 1, -Math.min(fade, width - end));
        }
        g2d.dispose();

        this.ratio = ratio;
    }

    // 按裁掉的距离渐入遮罩，正值表示左边缘，负值表示右边缘。
    private void paintScrollFade(Graphics2D g, int edge, int distance) {
        if (distance == 0) return;
        g.setComposite(AlphaComposite.DstIn);
        g.setPaint(new GradientPaint(edge, 0, Colors.TRANSPARENT, edge + distance, 0, Colors.BLACK));
        g.fillRect(distance > 0 ? edge : edge + distance + 1, 0, Math.abs(distance), iconHeight);
    }
}
