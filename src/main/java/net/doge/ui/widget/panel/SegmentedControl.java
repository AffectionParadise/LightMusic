package net.doge.ui.widget.panel;

import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.theme.ThemeAware;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.CustomToggleButton;

import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.View;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * 用等高的圆角分段显示少量固定选项。
 */
public final class SegmentedControl extends CustomPanel implements ThemeAware {
    private static final long SLIDE_NANOS = 220_000_000L;
    private static final float OUTLINE_OPACITY = .34f;
    private final int padding = ScaleUtil.scale(3);
    private final ButtonGroup group = new ButtonGroup();
    private final Timer slide = new Timer(15, event -> advanceSelection());
    private final Segment[] segments;
    private Color trackColor, textColor, selectedColor;
    private int selectedIndex = -1;
    private SelectionFrame selectionStart;
    private long slideStarted;

    @Override
    public void applyTheme(ThemeColors colors) {
        trackColor = colors.text;
        textColor = colors.text;
        selectedColor = colors.accent;
        if (segments != null) for (Segment segment : segments) segment.setForeground(textColor);
        repaint();
    }

    public SegmentedControl(String... options) {
        super(null);
        applyTheme(ThemeManager.target());
        segments = new Segment[options.length];
        if (options.length == 0) throw new IllegalArgumentException("options");
        for (int i = 0; i < options.length; i++) {
            Segment segment = segments[i] = new Segment(options[i], i);
            group.add(segment);
            add(segment);
        }
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing()) finishSelection();
        });
        setSelectedIndex(0);
    }

    // 保留选中状态，按新文案重新计算各分段宽度
    public void refreshOptions() {
        finishSelection();
        for (Segment segment : segments) segment.refreshText();
        revalidate();
        repaint();
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    // 保留原选项索引，程序载入已保存的选项时同步更新高亮
    public void setSelectedIndex(int index) {
        if (index == selectedIndex) return;
        SelectionFrame previous = selectionFrame();
        group.setSelected(segments[index].getModel(), true);
        selectedIndex = index;
        if (previous != null && isShowing()) {
            selectionStart = previous;
            slideStarted = System.nanoTime();
            slide.restart();
        } else finishSelection();
        repaint();
        ChangeEvent event = new ChangeEvent(this);
        for (ChangeListener listener : listenerList.getListeners(ChangeListener.class)) listener.stateChanged(event);
    }

    public void addChangeListener(ChangeListener listener) {
        listenerList.add(ChangeListener.class, listener);
    }

    // 只禁用当前设备或插件不支持的选项
    public void setOptionEnabled(int index, boolean enabled, String reason) {
        Segment segment = segments[index];
        segment.setEnabled(enabled);
        segment.getAccessibleContext().setAccessibleDescription(enabled ? null : reason);
        if (index == selectedIndex) repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        int width = 2 * padding;
        for (Segment segment : segments) width += segment.naturalWidth;
        // 对话框顶部的整行导航需按实际可用宽度预留换行高度。
        Container parent = getParent();
        if (parent != null && parent.getLayout() instanceof BorderLayout
                && BorderLayout.NORTH.equals(((BorderLayout) parent.getLayout()).getConstraints(this))) {
            Insets insets = parent.getInsets();
            int available = parent.getWidth() - insets.left - insets.right;
            if (available > 0) width = Math.min(width, available);
        }
        return new Dimension(width, heightForWidth(width));
    }

    // 窄窗保留完整选项，较长文案可以在自己的分段内换行
    public int heightForWidth(int width) {
        int height = HDDimension.inputHeight(getFontMetrics(Fonts.NORMAL));
        int[] widths = segmentWidths(width);
        for (int i = 0; i < segments.length; i++) {
            Segment segment = segments[i];
            Insets insets = segment.getInsets();
            View html = (View) segment.getClientProperty(BasicHTML.propertyKey);
            if (html != null) {
                html.setSize(Math.max(1, widths[i] - insets.left - insets.right), 0);
                height = Math.max(height, (int) Math.ceil(html.getPreferredSpan(View.Y_AXIS)) + 2 * padding + insets.top + insets.bottom);
            }
        }
        return height;
    }

    @Override
    public void doLayout() {
        int x = padding;
        int[] widths = segmentWidths(getWidth());
        for (int i = 0; i < segments.length; i++) {
            if (slide.isRunning() && (segments[i].getX() != x || segments[i].getWidth() != widths[i]))
                finishSelection();
            segments[i].setBounds(x, padding, widths[i], Math.max(0, getHeight() - 2 * padding));
            x += widths[i];
        }
    }

    // 按标签宽度分配紧缺空间，额外空间均匀填充
    private int[] segmentWidths(int width) {
        int room = Math.max(0, width - 2 * padding), natural = 0;
        for (Segment segment : segments) natural += segment.naturalWidth;
        int[] widths = new int[segments.length];
        int x = 0;
        for (int i = 0; i < segments.length; i++) {
            int size = segments[i].naturalWidth;
            widths[i] = i == segments.length - 1 ? room - x
                    : room >= natural ? size + (room - natural) / segments.length : (int) ((long) room * size / natural);
            x += widths[i];
        }
        return widths;
    }

    @Override
    public void paintComponent(Graphics g) {
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        canvas.setColor(trackColor);
        GraphicsUtil.srcOver(canvas, .12f);
        int arc = ScaleUtil.scale(11);
        canvas.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
        SelectionFrame frame = selectionFrame();
        if (frame != null) {
            float strength = segments[selectedIndex].isEnabled() ? 1f : .46f;
            int selectionArc = ScaleUtil.scale(8);
            RoundRectangle2D shape = new RoundRectangle2D.Double(frame.x + .5, padding + .5,
                    frame.width - 1, getHeight() - 2 * padding - 1, selectionArc, selectionArc);
            canvas.setColor(selectedColor);
            GraphicsUtil.srcOver(canvas, .27f * strength);
            canvas.fill(shape);
            canvas.setColor(textColor);
            GraphicsUtil.srcOver(canvas, frame.outline * strength);
            canvas.draw(shape);
        }
        canvas.dispose();
    }

    // 从当前绘制位置移向新选项，移动前半程淡出边框，后半程恢复
    private SelectionFrame selectionFrame() {
        if (selectedIndex < 0) return null;
        Segment target = segments[selectedIndex];
        if (target.getWidth() <= 1 || target.getHeight() <= 1) return null;
        if (!slide.isRunning()) return new SelectionFrame(target.getX(), target.getWidth(), OUTLINE_OPACITY);
        float progress = slideProgress();
        float eased = smoothStep(progress);
        float outline = progress < .5f
                ? selectionStart.outline * (1 - smoothStep(progress * 2))
                : OUTLINE_OPACITY * smoothStep(progress * 2 - 1);
        return new SelectionFrame(selectionStart.x + (target.getX() - selectionStart.x) * eased,
                selectionStart.width + (target.getWidth() - selectionStart.width) * eased, outline);
    }

    private float slideProgress() {
        return Math.min(1f, (float) (System.nanoTime() - slideStarted) / SLIDE_NANOS);
    }

    private static float smoothStep(float fraction) {
        return fraction * fraction * (3f - 2f * fraction);
    }

    private void advanceSelection() {
        if (slideProgress() >= 1f) finishSelection();
        repaint();
    }

    private void finishSelection() {
        slide.stop();
        selectionStart = null;
    }

    private static final class SelectionFrame {
        final float x, width, outline;

        SelectionFrame(float x, float width, float outline) {
            this.x = x;
            this.width = width;
            this.outline = outline;
        }
    }

    // 方向键移动到下一个可用分段，并同步选中
    private void selectAdjacent(int index, int direction) {
        for (int offset = 1; offset < segments.length; offset++) {
            int next = Math.floorMod(index + direction * offset, segments.length);
            if (segments[next].isEnabled()) {
                segments[next].requestFocusInWindow();
                setSelectedIndex(next);
                return;
            }
        }
    }

    private final class Segment extends CustomToggleButton {
        private int naturalWidth;
        private final String option;
        private final OpacityTransition selection = new OpacityTransition(this);
        private final OpacityTransition hover = new OpacityTransition(this);

        Segment(String text, int index) {
            option = text;
            setForeground(textColor);
            setBorder(new HDEmptyBorder(2, 10, 2, 10));
            refreshText();
            addActionListener(e -> setSelectedIndex(index));
            addItemListener(e -> selection.transitionTo(isSelected()));
            addChangeListener(e -> hover.transitionTo(isEnabled() && getModel().isRollover()));
            bindArrow(index, KeyEvent.VK_LEFT, -1);
            bindArrow(index, KeyEvent.VK_RIGHT, 1);
        }

        private void refreshText() {
            setFont(Fonts.NORMAL);
            String text = I18n.localize(option);
            setText(SwingText.renderFontFallback(text));
            getAccessibleContext().setAccessibleName(text);
            naturalWidth = Math.max(ScaleUtil.scale(44), super.getPreferredSize().width);
        }

        private void bindArrow(int index, int key, int direction) {
            String action = "segment." + key;
            getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key, 0), action);
            getActionMap().put(action, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    selectAdjacent(index, direction);
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D canvas = GraphicsUtil.setup(g.create());
            float active = selection.getProgress();
            float hot = hover.getProgress();
            float enabled = isEnabled() ? 1f : .46f;
            int arc = ScaleUtil.scale(8);
            canvas.setColor(selectedColor);
            GraphicsUtil.srcOver(canvas, enabled * .10f * hot * (1 - active));
            canvas.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            if (isFocusOwner() && !isSelected() && !slide.isRunning()) {
                canvas.setColor(textColor);
                GraphicsUtil.srcOver(canvas, .36f);
                canvas.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
            GraphicsUtil.srcOver(canvas, enabled * (.72f + .28f * Math.max(active, hot)));
            super.paintComponent(canvas);
            canvas.dispose();
        }
    }
}
