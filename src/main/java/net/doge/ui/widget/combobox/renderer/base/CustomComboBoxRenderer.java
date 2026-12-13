package net.doge.ui.widget.combobox.renderer.base;

import net.doge.infra.image.ScaleUtil;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.renderer.base.CustomListCellRenderer;

import javax.swing.*;
import java.awt.*;

public abstract class CustomComboBoxRenderer extends CustomListCellRenderer {
    private final CustomComboBox<?> comboBox;
    private final CustomLabel popupLabel = new PopupLabel();
    private final CustomLabel currentValueLabel = createLabel();

    private static final HDEmptyBorder BORDER = new HDEmptyBorder(5, 12, 5, 6);

    public CustomComboBoxRenderer(CustomComboBox<?> comboBox) {
        this.comboBox = comboBox;
        popupLabel.setHorizontalAlignment(CustomLabel.LEADING);
        popupLabel.setBorder(new HDEmptyBorder(4, 30, 4, 10));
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
            PopupLabel row = (PopupLabel) label;
            row.current = index == comboBox.getSelectedIndex();
            if (row.current && comboBox.isEnabled()) row.setForeground(ThemeManager.colors().accent);
            return label;
        }
        // 当前值使用下拉框本身的透明度，独立于弹层动画
        float opacity = comboBox.getExtendedOpacity();
        if (label.getExtendedOpacity() != opacity) label.setExtendedOpacity(opacity);
        return label;
    }

    // 独立保留勾选列，当前项改变不会引起文字移位。
    private static class PopupLabel extends CustomLabel {
        private final ThemeIcon check = ThemeIcon.load("action.apply", 16);
        private boolean current;

        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            size.height = Math.max(ScaleUtil.scale(36), size.height);
            return size;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (!current) return;
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setComposite(AlphaComposite.SrcOver.derive(getExtendedOpacity()));
                check.tint(getForeground()).paintIcon(this, g, ScaleUtil.scale(7), (getHeight() - check.getIconHeight()) / 2);
            } finally {
                g.dispose();
            }
        }
    }

    @Override
    public Component getRootComponent() {
        return popupLabel;
    }
}
