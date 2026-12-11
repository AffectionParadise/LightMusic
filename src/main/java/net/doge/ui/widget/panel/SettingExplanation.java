package net.doge.ui.widget.panel;

import net.doge.constant.core.lang.I18n;
import net.doge.constant.core.ui.Fonts;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.button.CustomToggleButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.util.core.text.HtmlUtil;
import net.doge.util.ui.ColorUtil;
import net.doge.util.ui.GraphicsUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.View;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.function.IntSupplier;

// 按内容宽度换行，过渡时同步改变说明的显示高度和透明度
public final class SettingExplanation extends CustomPanel {
    private final CustomLabel description;
    private final Color textColor;
    private final IntSupplier rowWidth;
    private final ExplanationButton button;
    private final OpacityTransition reveal = new OpacityTransition(this, this::updateReveal);
    private final int bottomGap = ScaleUtil.scale(7);

    public SettingExplanation(String title, String text, Color textColor, IntSupplier rowWidth) {
        super(null);
        this.textColor = textColor;
        this.rowWidth = rowWidth;
        description = new CustomLabel(HtmlUtil.renderFontFallback(text));
        description.setFont(Fonts.NORMAL_TINY);
        description.setForeground(ColorUtil.deriveAlpha(textColor, 0.8f));
        description.setHorizontalAlignment(SwingConstants.LEADING);
        description.setVerticalAlignment(SwingConstants.TOP);
        add(description);
        setVisible(false);
        button = new ExplanationButton(title, this);
        button.getAccessibleContext().setAccessibleDescription(text);
    }

    public CustomToggleButton getButton() {
        return button;
    }

    // 展开时先恢复布局，收起动画结束后再隐藏说明
    private void setExpanded(boolean expanded) {
        if (expanded) setVisible(true);
        reveal.transitionTo(expanded);
    }

    private void updateReveal() {
        float progress = reveal.getProgress();
        description.setExtendedOpacity(progress);
        if (progress == 0f && !button.isSelected()) setVisible(false);
        revalidate();
        repaint();
        button.repaint();
    }

    private int measureTextHeight(int width) {
        View html = (View) description.getClientProperty(BasicHTML.propertyKey);
        if (html == null) return description.getPreferredSize().height;
        html.setSize(width, 0);
        return (int) Math.ceil(html.getPreferredSpan(View.Y_AXIS));
    }

    @Override
    public Dimension getPreferredSize() {
        float progress = reveal.getProgress();
        if (progress == 0f) return new Dimension();
        int width = Math.max(1, getWidth() > 0 ? getWidth() : rowWidth.getAsInt());
        return new Dimension(0, Math.round((measureTextHeight(width) + bottomGap) * progress));
    }

    @Override
    public void doLayout() {
        int width = Math.max(1, getWidth());
        int height = measureTextHeight(width);
        if (description.getWidth() != width && description.getHeight() != height) revalidate();
        description.setBounds(0, 0, width, height);
    }

    // 用主题色绘制信息图标，展开后的亮度高于普通悬停
    private final class ExplanationButton extends CustomToggleButton {
        private final OpacityTransition hover = new OpacityTransition(this);
        private final SettingExplanation explanation;

        ExplanationButton(String title, SettingExplanation explanation) {
            this.explanation = explanation;
            setPreferredSize(new HDDimension(22, 22));
            String name = title.replaceFirst("[：:\\s]+$", "");
            getAccessibleContext().setAccessibleName(String.format(I18n.getText("settingsShowExplanation"), name));
            addItemListener(e -> {
                boolean selected = isSelected();
                getAccessibleContext().setAccessibleName(String.format(
                        I18n.getText(selected ? "settingsHideExplanation" : "settingsShowExplanation"), name));
                explanation.setExpanded(selected);
            });
            addChangeListener(e -> hover.transitionTo(isShowing() && getModel().isRollover()));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D canvas = GraphicsUtil.setup(g.create());
            float idle = 0.48f + 0.30f * hover.getProgress();
            GraphicsUtil.srcOver(canvas, idle + (1f - idle) * explanation.reveal.getProgress());
            canvas.setColor(textColor);
            int size = ScaleUtil.scale(15);
            canvas.translate((getWidth() - size) / 2.0, (getHeight() - size) / 2.0);
            canvas.scale(size / 14.0, size / 14.0);
            canvas.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            canvas.draw(new Ellipse2D.Float(1, 1, 12, 12));
            canvas.fill(new Ellipse2D.Float(6.2f, 3.6f, 1.6f, 1.6f));
            canvas.draw(new Line2D.Float(7, 6.7f, 7, 10));
            canvas.dispose();
        }
    }
}
