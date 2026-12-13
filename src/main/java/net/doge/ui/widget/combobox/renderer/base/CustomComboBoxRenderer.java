package net.doge.ui.widget.combobox.renderer.base;

import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.renderer.base.CustomListCellRenderer;

import java.awt.*;
import javax.swing.*;

public abstract class CustomComboBoxRenderer extends CustomListCellRenderer {
    private final CustomComboBox<?> comboBox;
    private final CustomLabel popupLabel = new PopupLabel();
    private final CustomLabel currentValueLabel = createLabel();

    private static final HDEmptyBorder BORDER = new HDEmptyBorder(5, 12, 5, 6);

    public CustomComboBoxRenderer(CustomComboBox<?> comboBox) {
        this.comboBox = comboBox;
        popupLabel.setHorizontalAlignment(CustomLabel.LEADING);
        popupLabel.setBorder(new HDEmptyBorder(6, 12, 6, 6));
    }

    private CustomLabel createLabel() {
        CustomLabel label = new CustomLabel();
        label.setHorizontalAlignment(CustomLabel.LEADING);
        label.setBorder(BORDER);
        return label;
    }

    protected CustomLabel getLabel(JList<?> list, int index, boolean selected) {
        CustomLabel label = index < 0 ? currentValueLabel : popupLabel;
        label.setForeground(comboBox.isEnabled() ? ThemeManager.colors().text : ThemeManager.colors().disabled);
        label.setFont(comboBox.getFont());
        if (index >= 0) {
            float progress = list instanceof CustomList ? ((CustomList<?>) list).selection(index, selected) : selected ? 1 : 0;
            PopupLabel row = (PopupLabel) label;
            row.current = index == comboBox.getSelectedIndex();
            row.progress = progress;
            if (row.current && comboBox.isEnabled()) row.setForeground(ThemeManager.colors().accent);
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
        private float progress;

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setComposite(AlphaComposite.SrcOver.derive(getExtendedOpacity()));
            int arc = ScaleUtil.scale(8);
            if (current) {
                g.setColor(ThemeManager.colors().selection);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            }
            if (progress > 0) {
                g.setComposite(AlphaComposite.SrcOver.derive(getExtendedOpacity() * progress));
                g.setColor(ThemeManager.colors().hover);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            }
            super.paintComponent(GraphicsUtil.text(graphics));
            if (!current) {
                g.dispose();
                return;
            }
            g.setComposite(AlphaComposite.SrcOver.derive(getExtendedOpacity()));
            g.setColor(ThemeManager.colors().accent);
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
