package net.doge.ui.playback;

import net.doge.ui.theme.ThemeManager;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.layout.KeywordFlowLayout;
import net.doge.ui.settings.SettingControlColumn;
import net.doge.ui.settings.SettingExplanation;
import net.doge.ui.settings.SettingHeading;
import net.doge.ui.settings.SettingRowLayout;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.slider.CustomSlider;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import static net.doge.i18n.I18n.getText;

// 音效页统一处理流式控件、锚点说明和随视口收缩的卡片布局。
final class EffectsLayout {
    private static final int CONTROL_GAP = ScaleUtil.scale(8);
    private final SettingControlColumn comboColumn = new SettingControlColumn();

    CustomPanel describedSetting(String key, JComponent control, JComponent adjustment,
                                 IntSupplier width) {
        String title = getText(key);
        SettingHeading heading = new SettingHeading(title, control, ThemeManager.displayed().getTextColor());
        SettingExplanation explanation = new SettingExplanation(title, getText(key + ".help"), ThemeManager.displayed().getTextColor(), width);
        heading.add(explanation.getButton(), BorderLayout.LINE_END);
        CustomPanel line = new CustomPanel(new SettingRowLayout(width, control instanceof CustomCheckBox));
        line.setBorder(new HDEmptyBorder(3, 0, 3, 0));
        line.add(heading, BorderLayout.LINE_START);
        CustomPanel controls;
        if (control instanceof SegmentedControl) {
            controls = SettingControlColumn.fitSegmented((SegmentedControl) control, width);
        } else if (control instanceof CustomComboBox) {
            controls = comboColumn.add(control, width);
        } else {
            controls = new CustomPanel(new FlowLayout(FlowLayout.TRAILING, CONTROL_GAP, 0));
            controls.add(adjustment);
        }
        line.add(controls, BorderLayout.CENTER);
        CustomPanel row = new CustomPanel(new BorderLayout());
        row.add(line, BorderLayout.NORTH);
        row.add(explanation, BorderLayout.CENTER);
        return row;
    }

    /**
     * 垂直滚动，卡片始终跟随视口宽度。
     */
    final class EffectsPage extends CustomPanel implements Scrollable {
        private final HDEmptyBorder padding = new HDEmptyBorder(12, 20, 4, 18);
        private final HDEmptyBorder compactPadding = new HDEmptyBorder(9, 12, 4, 11);
        private int viewportWidth;

        EffectsPage() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(padding);
        }

        EffectCard addCard(String title) {
            EffectCard card = new EffectCard(title);
            add(card);
            return card;
        }

        void fitWidth(int width) {
            if (width <= 0 || viewportWidth == width) return;
            viewportWidth = width;
            setBorder(width < ScaleUtil.scale(380) ? compactPadding : padding);
            Insets insets = getInsets();
            for (Component card : getComponents())
                ((EffectCard) card).fitWidth(width - insets.left - insets.right);
            revalidate();
        }

        @Override
        public void doLayout() {
            fitWidth(getWidth());
            super.doLayout();
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return ScaleUtil.scale(24);
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(ScaleUtil.scale(24), visibleRect.height - ScaleUtil.scale(24));
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /**
     * 沿用设置页卡片配色、标题和内边距，控件行按内容决定高度。
     */
    final class EffectCard extends CustomPanel {
        private final RoundedCard surface = new RoundedCard(0.1f, true, new BorderLayout(0, ScaleUtil.scale(6)));
        private final CustomBox rows = CustomBox.createVerticalBox();
        private final List<IntConsumer> widthUpdates = new ArrayList<>();
        private final HDEmptyBorder padding = new HDEmptyBorder(13, 15, 12, 15);
        private final HDEmptyBorder compactPadding = new HDEmptyBorder(10, 11, 10, 11);
        private int rowWidth = ScaleUtil.scale(560);

        private EffectCard(String titleKey) {
            super(new BorderLayout());
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setBorder(new HDEmptyBorder(0, 0, 12, 0));
            surface.setBorder(padding);
            WrappedLabel heading = new WrappedLabel(getText(titleKey), Fonts.NORMAL_TITLE2);
            onWidth(heading::fitWidth);
            surface.add(heading, BorderLayout.NORTH);
            surface.add(rows, BorderLayout.CENTER);
            add(surface, BorderLayout.CENTER);
        }

        // 控件从左侧紧凑排列，整体放不下时换到下一行
        void addFlow(JComponent... components) {
            KeywordFlowLayout layout = new KeywordFlowLayout();
            layout.setHgap(ScaleUtil.scale(7));
            layout.setVgap(ScaleUtil.scale(2));
            CustomPanel line = new CustomPanel(layout);
            for (JComponent component : components) line.add(component);
            addContent(line);
            onWidth(width -> {
                for (JComponent component : components)
                    if (component instanceof WrappedLabel)
                        ((WrappedLabel) component).fitWidth(width - 2 * layout.getHgap());
                line.setPreferredSize(layout.layoutRows(line, width, false));
            });
        }

        // 将卡片自己的恢复按钮放在其控件下方的右侧
        void addTrailingAction(JComponent action) {
            CustomPanel line = new CustomPanel(new FlowLayout(FlowLayout.TRAILING, CONTROL_GAP, 0));
            line.add(action);
            addContent(line);
        }

        void addSetting(String title, JComponent control) {
            addSetting(title, control, control);
        }

        void addSetting(String title, JComponent control, JComponent adjustment) {
            addContent(describedSetting(title, control, adjustment, () -> rowWidth));
        }

        // 窄窗口中缩短滑块，保留数值的完整宽度和右侧对齐
        void addSliderLine(String title, CustomSlider slider, CustomPanel adjustment, JComponent readout) {
            CustomPanel sized = new CustomPanel(new BorderLayout()) {
                @Override
                public Dimension getPreferredSize() {
                    Dimension track = slider.getPreferredSize();
                    Dimension value = readout.getPreferredSize();
                    int available = rowWidth - 2 * CONTROL_GAP;
                    int room = Math.min(available, Math.max(value.width + ScaleUtil.scale(76), rowWidth / 2));
                    return new Dimension(Math.max(1, Math.min(room, track.width + value.width + ScaleUtil.scale(4))),
                            Math.max(track.height, value.height));
                }
            };
            sized.add(adjustment, BorderLayout.CENTER);
            addSetting(title, slider, sized);
        }

        void addNote(WrappedLabel note) {
            addContent(note);
            onWidth(note::fitWidth);
        }

        void addContent(JComponent content) {
            // 让 BoxLayout 伸展行宽，同时保留内容换行后的自然高度
            CustomPanel row = new CustomPanel(new BorderLayout()) {
                @Override
                public Dimension getMaximumSize() {
                    return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
                }
            };
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.setBorder(new HDEmptyBorder(2, 0, 2, 0));
            row.add(content, BorderLayout.CENTER);
            rows.add(row);
        }

        void onWidth(IntConsumer update) {
            widthUpdates.add(update);
            update.accept(rowWidth);
        }

        void fitWidth(int width) {
            surface.setBorder(width < ScaleUtil.scale(360) ? compactPadding : padding);
            Insets insets = surface.getInsets();
            rowWidth = Math.max(1, width - insets.left - insets.right);
            widthUpdates.forEach(update -> update.accept(rowWidth));
            // 失效旧的 BoxLayout 高度缓存，确保同一帧容纳新增的换行
            for (Component row : rows.getComponents()) row.invalidate();
            rows.invalidate();
            surface.invalidate();
            invalidate();
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    /**
     * 长标签和状态文案按实际可用宽度及字体度量换行。
     */
    static final class WrappedLabel extends CustomLabel {
        private String message;
        private int availableWidth = ScaleUtil.scale(560);

        WrappedLabel(String text) {
            this(text, Fonts.NORMAL_TINY);
        }

        WrappedLabel(String text, Font font) {
            setFont(font);
            setForeground(ThemeManager.displayed().getTextColor());
            setHorizontalAlignment(SwingConstants.LEADING);
            setMessage(text);
        }

        void setMessage(String text) {
            message = text;
            setVisible(!text.isEmpty());
            updateText();
        }

        void fitWidth(int width) {
            if (availableWidth == width) return;
            availableWidth = width;
            updateText();
        }

        private void updateText() {
            // 给 HTML 字体回退的测宽差异留少量余量
            int width = Math.max(1, availableWidth - ScaleUtil.scale(5));
            setText(SwingText.renderFontFallback(SwingText.wrapLineByWidth(message, width, getFont().getSize())));
        }
    }
}
