package net.doge.ui.settings;

import net.doge.i18n.I18n;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.theme.ThemeAware;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.button.CustomToggleButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;

import javax.swing.*;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.View;
import java.awt.*;
import java.util.function.IntSupplier;

// 按内容宽度换行，过渡时同步改变说明的显示高度和透明度
public final class SettingExplanation extends CustomPanel implements ThemeAware {
    private final CustomLabel description;
    private final IntSupplier rowWidth;
    private final ExplanationButton button;
    private final OpacityTransition reveal = new OpacityTransition(this, this::updateReveal);
    private final int bottomGap = ScaleUtil.scale(7);

    public SettingExplanation(String title, String text, Color textColor, IntSupplier rowWidth) {
        super(null);
        this.rowWidth = rowWidth;
        description = new CustomLabel();
        description.setLocalizedHtml("", text);
        description.setFont(Fonts.NORMAL_TINY);
        description.setForeground(ColorUtil.deriveAlpha(textColor, 0.8f));
        description.setHorizontalAlignment(SwingConstants.LEADING);
        description.setVerticalAlignment(SwingConstants.TOP);
        add(description);
        setVisible(false);
        button = new ExplanationButton(title, this, textColor);
        button.getAccessibleContext().setAccessibleDescription(text);
    }

    @Override
    public void applyTheme(ThemeColors colors) {
        description.setForeground(colors.secondary);
    }

    // 说明的无障碍文案随语言和展开状态一起更新
    public void refreshAccessibility() {
        button.updateName();
        String text = button.getAccessibleContext().getAccessibleDescription();
        button.getAccessibleContext().setAccessibleDescription(I18n.localize(text));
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
        private final String title;

        ExplanationButton(String title, SettingExplanation explanation, Color textColor) {
            setIcon(ThemeIcon.dye(ThemeIcon.load("app.info", 17), textColor));
            this.explanation = explanation;
            setPreferredSize(new HDDimension(22, 22));
            this.title = title;
            updateName();
            addItemListener(e -> {
                updateName();
                explanation.setExpanded(isSelected());
            });
            addChangeListener(e -> hover.transitionTo(isShowing() && getModel().isRollover()));
        }

        private void updateName() {
            String name = I18n.localize(title).replaceFirst("[：:\\s]+$", "");
            String key = isSelected() ? "settings.hideExplanation" : "settings.showExplanation";
            getAccessibleContext().setAccessibleName(String.format(I18n.getText(key), name));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D canvas = GraphicsUtil.setup(g.create());
            float idle = 0.48f + 0.30f * hover.getProgress();
            GraphicsUtil.srcOver(canvas, idle + (1f - idle) * explanation.reveal.getProgress());
            Icon icon = getIcon();
            icon.paintIcon(this, canvas, (getWidth() - icon.getIconWidth()) / 2, (getHeight() - icon.getIconHeight()) / 2);
            canvas.dispose();
        }
    }
}
