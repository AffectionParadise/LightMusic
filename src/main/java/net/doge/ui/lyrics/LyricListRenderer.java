package net.doge.ui.lyrics;

import net.doge.ui.theme.ThemeManager;

import lombok.Getter;
import lombok.Setter;
import net.doge.ui.typography.Fonts;
import net.doge.lyrics.Statement;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.renderer.base.CustomListCellRenderer;
import net.doge.ui.widget.list.renderer.base.StableCellHeightProvider;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * @author Doge
 * @description
 * @date 2020/12/7
 */
@Getter
@Setter
public class LyricListRenderer extends CustomListCellRenderer implements StableCellHeightProvider {
    private final Font highlightLyricTargetFont = Fonts.NORMAL_BIG;
    private final double normalScale = Fonts.NORMAL_SUPER.getSize2D() / highlightLyricTargetFont.getSize2D();
    private static final long SCALE_DURATION = 360_000_000L;
    private long scaleStartedAt;
    private final Map<Integer, Double> scaleOrigins = new HashMap<>();
    // 走过的歌词颜色
    private Color highlightColor;
    // 未走的歌词颜色
    private Color bgColor;
    private double ratio;
    private Statement timedLine;
    private HighlightLyric hl;
    private LyricWordPainter words;
    private LyricWordPainter outgoing;
    private Statement outgoingLine;

    // 单行与换行共用一个时间轴。首帧和定位帧立即计算每个字的位置。
    public void updateProgress(LyricProgress frame) {
        if (frame.seek || ThemeManager.reduceMotion) clearOutgoing();
        if (timedLine != frame.line || hl == null) {
            timedLine = frame.line;
            hl = HighlightLyric.forList(frame.line, highlightLyricTargetFont);
            words = new LyricWordPainter(hl);
        }
        ratio = frame.ratio(hl, true, 0);
        if (ThemeManager.reduceMotion) return;
        if (hl.isByWord()) hl.updateWordEffects(frame.elapsed, 0);
        else if (frame.duration > 0) hl.updateNormalWordEffects(frame.elapsed, 0, frame.duration);
    }

    // 高亮行
    private int row = -1;

    private final GridBagLayout rowGrid = new GridBagLayout();
    private final GridBagConstraints subConstraints = new GridBagConstraints();
    private final CustomPanel outerPanel = new CustomPanel(rowGrid);
    private final CustomLabel lyricLabel = new CustomLabel();
    private final CustomLabel subLyricLabel = new CustomLabel();
    private final int imageHeight = HighlightLyric.getImageHeight(lyricLabel.getFontMetrics(highlightLyricTargetFont));

    // 普通歌词最大最小不透明度
    private final float normalMaxOpacity = 0.64f;
    private final float normalMinOpacity = 0.39f;
    private JList<?> paintingList;
    private final Timer fontTimer = new Timer(16, e -> {
        if (paintingList != null && paintingList.isShowing()) paintingList.repaint();
        if (scaleProgress() == 1) {
            scaleOrigins.clear();
            clearOutgoing();
            ((Timer) e.getSource()).stop();
        }
    });
    private ListModel<?> layoutModel;
    private RowLayout[] layouts = new RowLayout[0];

    private final int LYRIC_GAP = ScaleUtil.scale(6);
    private final int HORIZONTAL_INSET = ScaleUtil.scale(90);
    private final int VERTICAL_INSET = ScaleUtil.scale(10);
    private final Border BORDER = new EmptyBorder(VERTICAL_INSET, 0, VERTICAL_INSET, HORIZONTAL_INSET);

    public LyricListRenderer() {
        init();
    }

    public void setRow(int row) {
        if (SwingUtilities.isEventDispatchThread()) changeHighlightedRow(row);
        else SwingUtilities.invokeLater(() -> changeHighlightedRow(row));
    }

    // 定位或换句完成后释放上一句的轮廓和时间轴。
    private void clearOutgoing() {
        outgoing = null;
        outgoingLine = null;
    }

    // 从各行当前的大小继续过渡，保留尚未结束的缩小动画
    private void changeHighlightedRow(int row) {
        if (row == this.row) return;
        // 连续播放换句时让尾字随整行缩小而回落。
        if (!ThemeManager.reduceMotion && this.row >= 0 && row == this.row + 1 && words != null) {
            outgoing = words;
            outgoingLine = timedLine;
        } else clearOutgoing();
        this.ratio = 0;
        hl = null;
        words = null;
        if (ThemeManager.reduceMotion || Math.abs(row - this.row) > 4) {
            this.row = row;
            scaleStartedAt = 0;
            scaleOrigins.clear();
            fontTimer.stop();
            if (paintingList != null) paintingList.repaint();
            return;
        }
        double progress = scaleProgress();
        double nextStart = emphasis(row, progress);
        double previousStart = emphasis(this.row, progress);
        scaleOrigins.replaceAll((index, origin) -> emphasis(index, progress));
        scaleOrigins.values().removeIf(origin -> origin < 0.001);
        if (this.row >= 0) scaleOrigins.put(this.row, previousStart);
        if (row >= 0) scaleOrigins.put(row, nextStart);
        this.row = row;
        scaleStartedAt = System.nanoTime();
        fontTimer.start();
    }

    // 按实际时间缓入缓出，快速来回切歌时沿用当前缩放比例
    double scaleProgress() {
        if (scaleStartedAt == 0 || ThemeManager.reduceMotion) return 1;
        double elapsed = Math.min(1, (System.nanoTime() - scaleStartedAt) / (double) SCALE_DURATION);
        return elapsed * elapsed * (3 - 2 * elapsed);
    }

    // 主歌词、子歌词与透明度共用同一个高亮进度，连续切句从上一帧继续。
    double emphasis(int index, double progress) {
        double target = index == row && index >= 0 ? 1 : 0;
        double start = scaleOrigins.getOrDefault(index, target);
        return start + (target - start) * progress;
    }

    private void init() {
        outerPanel.setBorder(BORDER);

        // 主歌词与可见的子歌词作为一组居中，共享单元格预留的垂直空间
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        outerPanel.add(lyricLabel, constraints);

        subConstraints.gridx = 0;
        subConstraints.gridy = 1;
        subConstraints.weightx = 1;
        subConstraints.fill = GridBagConstraints.HORIZONTAL;
        outerPanel.add(subLyricLabel, subConstraints);
    }

    public Component getListCellRendererComponent(JList list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        paintingList = list;
        Insets listInsets = list.getInsets();
        int maxWidth = Math.max(1, list.getWidth() - listInsets.left - listInsets.right - HORIZONTAL_INSET);

        Statement statement = (Statement) value;
        RowLayout layout = getRowLayout(list, statement, index);

        // 歌词标签
        int alignment = LyricAlignment.VALUES[LyricAlignment.lyricAlignmentIndex];
        lyricLabel.setHorizontalAlignment(alignment);
        lyricLabel.setForeground(index == row ? ThemeManager.colors().active : bgColor);
        double progress = scaleProgress();
        double focus = emphasis(index, progress);
        float dim = index < row ? normalMinOpacity : normalMaxOpacity;
        float opacity = (float) (dim + (1 - dim) * focus);
        lyricLabel.setOpacity(opacity);
        double scale = normalScale + (1 - normalScale) * focus;
        Icon line;
        if (index == row) {
            LyricWordPainter motion = !ThemeManager.reduceMotion && timedLine == statement ? words : null;
            line = layout.highlight.getHighlightedIcon(maxWidth, alignment, highlightColor,
                    ColorUtil.deriveAlpha(bgColor, 0.45f), ratio, motion);
        } else if (statement == outgoingLine && outgoing != null && progress < 1) {
            outgoing.setRemainingLift((float) (1 - progress));
            line = layout.highlight.getHighlightedIcon(maxWidth, alignment, bgColor, bgColor, 1, outgoing);
        } else line = layout.highlight.getIcon(maxWidth, alignment);
        // 主歌词始终预留一致的动画高度，切换时译文和基线不跳动。
        lyricLabel.setIcon(scaleIcon(line, scale, layout.height(maxWidth), alignment));

        // 子歌词标签
        boolean hasSubLyric = statement.hasSubLyric();
        subLyricLabel.setVisible(hasSubLyric);
        if (hasSubLyric) {
            // 光辉占位上下各有一段透明区域，计算主副歌词间距时扣掉底部这一段。
            int gap = LYRIC_GAP - Math.max(0, imageHeight - layout.highlight.getWrappedHeight(maxWidth)) / 2;
            if (gap != subConstraints.insets.top) {
                subConstraints.insets.top = gap;
                rowGrid.setConstraints(subLyricLabel, subConstraints);
            }
            subLyricLabel.setHorizontalAlignment(alignment);
            subLyricLabel.setForeground(ThemeManager.colors().subLyric);
            subLyricLabel.setOpacity(opacity);
            Icon sub = layout.sub.getIcon(maxWidth, alignment);
            subLyricLabel.setIcon(scaleIcon(sub, 0.92 + 0.08 * focus, sub.getIconHeight(), alignment));
        } else {
            subLyricLabel.setIcon(null);
        }
        return outerPanel;
    }

    // 对已排版的整段歌词缩放，动画中不逐帧调整字体或重新换行
    private static Icon scaleIcon(Icon icon, double scale, int height, int alignment) {
        if (icon == null || scale == 1 && height == icon.getIconHeight()) return icon;
        return new Icon() {
            @Override
            public int getIconWidth() {
                return icon.getIconWidth();
            }

            @Override
            public int getIconHeight() {
                return height;
            }

            @Override
            public void paintIcon(Component component, Graphics g, int x, int y) {
                Graphics2D canvas = (Graphics2D) g.create();
                double horizontalSpace = getIconWidth() - icon.getIconWidth() * scale;
                if (alignment == SwingConstants.CENTER) horizontalSpace /= 2;
                else if (alignment != SwingConstants.RIGHT) horizontalSpace = 0;
                double verticalSpace = (getIconHeight() - icon.getIconHeight() * scale) / 2;
                canvas.translate(x + horizontalSpace, y + verticalSpace);
                canvas.scale(scale, scale);
                canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                icon.paintIcon(component, canvas, 0, 0);
                canvas.dispose();
            }
        };
    }

    // 返回稳定的 Cell 高度，用于适应字体大小动画
    @Override
    public int getStableCellHeight(JList<?> list, Object value, int index, int width) {
        Statement statement = (Statement) value;
        RowLayout layout = getRowLayout(list, statement, index);
        // LyricList 传入的 width 已经扣除了 List 的 Insets
        Insets insets = outerPanel.getInsets();
        int contentWidth = Math.max(1, width - insets.left - insets.right);
        // 主歌词区域需要容纳换行文本和高亮图像，并按动画结束时的最大字号预留高度
        int lyricHeight = layout.height(contentWidth);
        // 子歌词高度
        int subLyricHeight = 0;
        int gap = 0;
        if (statement.hasSubLyric()) {
            subLyricHeight = layout.sub.getWrappedHeight(contentWidth);
            gap = LYRIC_GAP;
        }
        int height = insets.top + lyricHeight + gap + subLyricHeight + insets.bottom;
        return height;
    }

    // 模型变化后重置缓存，同一行重排时复用分段、选字和宽度测量
    private RowLayout getRowLayout(JList<?> list, Statement statement, int row) {
        ListModel<?> model = list.getModel();
        if (layoutModel != model || layouts.length != model.getSize()) {
            layoutModel = model;
            layouts = new RowLayout[model.getSize()];
        }
        RowLayout layout = row >= 0 && row < layouts.length ? layouts[row] : null;
        if (layout == null || !layout.text.equals(statement.getPlainLyric()) || !Objects.equals(layout.subText, statement.getSubLyric())) {
            layout = new RowLayout(statement);
            if (row >= 0 && row < layouts.length) layouts[row] = layout;
        }
        return layout;
    }

    private final class RowLayout {
        private final String text, subText;
        private final LyricTextLayout highlight, sub;

        // 统一测量和绘制高度，按最大字号确定换行点。
        private int height(int width) {
            return Math.max(highlight.getWrappedHeight(width) + ScaleUtil.scale(12), imageHeight);
        }

        private RowLayout(Statement statement) {
            text = statement.getPlainLyric();
            subText = statement.getSubLyric();
            highlight = new LyricTextLayout(text, highlightLyricTargetFont);
            sub = statement.hasSubLyric() ? new LyricTextLayout(subText, Fonts.SUB_LYRIC) : null;
        }

    }

    @Override
    public Component getRootComponent() {
        return outerPanel;
    }
}
