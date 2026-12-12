package net.doge.ui.widget.combobox.renderer.base;

import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.Theme;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.renderer.base.CustomListCellRenderer;

import java.awt.*;

import net.doge.infra.image.ScaleUtil;

public abstract class CustomComboBoxRenderer extends CustomListCellRenderer {
    private final CustomComboBox<?> comboBox;
    private final CustomLabel popupLabel = new PopupLabel();
    private final CustomLabel currentValueLabel = createLabel();

    private static final HDEmptyBorder BORDER = new HDEmptyBorder(5, 6, 5, 6);

    public CustomComboBoxRenderer(CustomComboBox<?> comboBox) {
        this.comboBox = comboBox;
        popupLabel.setBorder(new HDEmptyBorder(6, 12, 6, 6));
        popupLabel.setForeground(ThemeManager.target().text);
        popupLabel.setBgColor(ThemeManager.target().text);
    }

    private CustomLabel createLabel() {
        CustomLabel label = new CustomLabel();
        label.setBorder(BORDER);
        Theme theme = ThemeManager.displayed();
        label.setForeground(theme.getTextColor());
        label.setBgColor(theme.getForeColor());
        return label;
    }

    protected CustomLabel getLabel(int index) {
        CustomLabel label = index < 0 ? currentValueLabel : popupLabel;
        label.setForeground(ThemeManager.target().text);
        label.setBgColor(ThemeManager.target().text);
        label.setFont(comboBox.getFont());
        if (index >= 0) {
            ((PopupLabel) label).current = index == comboBox.getSelectedIndex();
            return label;
        }
        // 当前值使用下拉框本身的透明度，独立于弹层动画
        float opacity = comboBox.getExtendedOpacity();
        if (label.getExtendedOpacity() != opacity) label.setExtendedOpacity(opacity);
        return label;
    }

    // 细色条固定标记已提交的选择，悬停背景由弹出列表单独控制
    private static class PopupLabel extends CustomLabel {
        private boolean current;

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (!current) return;
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setComposite(AlphaComposite.SrcOver.derive(getExtendedOpacity()));
            g.setColor(ThemeManager.target().icon);
            int w = ScaleUtil.scale(3), h = ScaleUtil.scale(16);
            g.fillRoundRect(ScaleUtil.scale(4), (getHeight() - h) / 2, w, h, w, w);
            g.dispose();
        }
    }

    @Override
    public Component getRootComponent() {
        return popupLabel;
    }
}
