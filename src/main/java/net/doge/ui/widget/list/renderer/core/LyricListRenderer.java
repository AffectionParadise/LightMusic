package net.doge.ui.widget.list.renderer.core;

import lombok.Data;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.lyric.LyricAlignment;
import net.doge.entity.core.lyric.Statement;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.renderer.base.CustomListCellRenderer;
import net.doge.ui.widget.list.renderer.base.StableCellHeightProvider;
import net.doge.ui.widget.lyric.HighlightLyric;
import net.doge.ui.widget.lyric.LyricTextLayout;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.util.ui.ColorUtil;
import net.doge.util.ui.ScaleUtil;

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
@Data
public class LyricListRenderer extends CustomListCellRenderer implements StableCellHeightProvider {
    private final Font highlightLyricTargetFont = Fonts.NORMAL_BIG;
    private final double normalScale = Fonts.NORMAL_SUPER.getSize2D() / highlightLyricTargetFont.getSize2D();
    private static final long SCALE_DURATION = 180_000_000L;
    private long scaleStartedAt;
    private final Map<Integer, Double> scaleOrigins = new HashMap<>();
    // 走过的歌词颜色
    private Color highlightColor;
    // 未走的歌词颜色
    private Color bgColor;
    // 高亮文字
    private HighlightLyric hl;
    // 比例
    private double ratio;
    // 高亮行
    private int row = -1;

    private CustomPanel outerPanel = new CustomPanel();
    private CustomLabel lyricLabel = new CustomLabel();
    private CustomLabel subLyricLabel = new CustomLabel();

    // 高亮最大不透明度
    private final float highlightMaxOpacity = 1f;
    // 普通歌词最大最小不透明度
    private final float normalMaxOpacity = 0.4f;
    private final float normalMinOpacity = 0.1f;
    private JList<?> paintingList;
    private final Timer fontTimer = new Timer(16, e -> {
        if (paintingList != null && paintingList.isShowing()) paintingList.repaint();
        if (scaleProgress() == 1) {
            scaleOrigins.clear();
            ((Timer) e.getSource()).stop();
        }
    });
    private ListModel<?> layoutModel;
    private RowLayout[] layouts = new RowLayout[0];

    private final int LYRIC_GAP = ScaleUtil.scale(10);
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

    // 从各行当前的大小继续过渡，保留尚未结束的缩小动画
    private void changeHighlightedRow(int row) {
        if (row == this.row) return;
        this.ratio = 0;
        double progress = scaleProgress();
        double nextStart = scaleFor(row, progress);
        double previousStart = scaleFor(this.row, progress);
        scaleOrigins.replaceAll((index, oldScale) -> scaleFor(index, progress));
        scaleOrigins.values().removeIf(scale -> Math.abs(scale - normalScale) < 0.001);
        if (this.row >= 0) scaleOrigins.put(this.row, previousStart);
        if (row >= 0) scaleOrigins.put(row, nextStart);
        this.row = row;
        scaleStartedAt = System.nanoTime();
        fontTimer.restart();
    }

    // 按实际时间缓入缓出，快速来回切歌时沿用当前缩放比例
    private double scaleProgress() {
        if (scaleStartedAt == 0) return 1;
        double elapsed = Math.min(1, (System.nanoTime() - scaleStartedAt) / (double) SCALE_DURATION);
        return elapsed * elapsed * (3 - 2 * elapsed);
    }

    private double scaleFor(int index, double progress) {
        double target = index == row && index >= 0 ? 1 : normalScale;
        double start = scaleOrigins.getOrDefault(index, target);
        return start + (target - start) * progress;
    }

    private void init() {
        outerPanel.setLayout(new GridBagLayout());
        outerPanel.setBorder(BORDER);

        // 主歌词与可见的子歌词作为一组居中，共享单元格预留的垂直空间
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        outerPanel.add(lyricLabel, constraints);

        constraints.gridy = 1;
        constraints.insets = new Insets(LYRIC_GAP, 0, 0, 0);
        outerPanel.add(subLyricLabel, constraints);
    }

    public Component getListCellRendererComponent(JList list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        paintingList = list;
        Insets listInsets = list.getInsets();
        int maxWidth = Math.max(1, list.getWidth() - listInsets.left - listInsets.right - HORIZONTAL_INSET);

        Statement statement = (Statement) value;
        double time = statement.getTime();
        RowLayout layout = getRowLayout(list, statement, index);

        // 歌词标签
        int alignment = LyricAlignment.VALUES[LyricAlignment.lyricAlignmentIndex];
        lyricLabel.setHorizontalAlignment(alignment);
        lyricLabel.setForeground(bgColor);
        if (index == row) lyricLabel.setOpacity(highlightMaxOpacity);
        else if (index < row) lyricLabel.setOpacity(normalMinOpacity);
        else lyricLabel.setOpacity(normalMaxOpacity);

        double scale = scaleFor(index, scaleProgress());
        boolean wraps = layout.highlight.wrapsAt(maxWidth);
        Icon line;
        if (index == row) {
            if (wraps) {
                hl = null;
                line = layout.highlight.getHighlightedIcon(maxWidth, alignment, highlightColor,
                        ColorUtil.deriveAlpha(bgColor, 0.45f), ratio);
            } else {
                lyricLabel.setFont(highlightLyricTargetFont);
                if (hl == null || hl.getTime() != time
                        || !statement.getLyric().equals(hl.getLyric())
                        || !hl.getC1().equals(highlightColor)
                        || !hl.getC2().equals(bgColor))
                    hl = new HighlightLyric(lyricLabel, statement, highlightColor, bgColor, ratio, false, maxWidth, true);
                else {
                    hl.setWidthThreshold(maxWidth);
                    hl.setRatio(ratio);
                }
                line = hl.getImgIcon();
            }
        } else line = layout.highlight.getIcon(maxWidth, alignment);
        lyricLabel.setIcon(scaleIcon(line, scale, wraps, alignment));

        // 子歌词标签
        boolean hasSubLyric = statement.hasSubLyric();
        subLyricLabel.setVisible(hasSubLyric);
        if (hasSubLyric) {
            subLyricLabel.setHorizontalAlignment(alignment);
            subLyricLabel.setForeground(bgColor);
            if (index == row) subLyricLabel.setOpacity(highlightMaxOpacity);
            else if (index < row) subLyricLabel.setOpacity(normalMinOpacity);
            else subLyricLabel.setOpacity(normalMaxOpacity);
            subLyricLabel.setIcon(layout.sub.getIcon(maxWidth, alignment));
        } else {
            subLyricLabel.setIcon(null);
        }
        return outerPanel;
    }

    // 对已排版的整段歌词缩放，动画中不逐帧调整字体或重新换行
    private static Icon scaleIcon(Icon icon, double scale, boolean fixedBounds, int alignment) {
        if (icon == null || scale == 1) return icon;
        return new Icon() {
            @Override
            public int getIconWidth() {
                return fixedBounds ? icon.getIconWidth() : (int) Math.ceil(icon.getIconWidth() * scale);
            }

            @Override
            public int getIconHeight() {
                return fixedBounds ? icon.getIconHeight() : (int) Math.ceil(icon.getIconHeight() * scale);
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
        int textHeight = layout.highlight.getWrappedHeight(contentWidth);
        int imageHeight = HighlightLyric.getImageHeight(lyricLabel.getFontMetrics(highlightLyricTargetFont));
        int lyricHeight = Math.max(textHeight, imageHeight);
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
