package net.doge.ui.settings;

import net.doge.ui.widget.panel.CustomPanel;

import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.i18n.I18n;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.View;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * 带说明入口的设置标题，窄窗口中可以换行。
 */
public final class SettingHeading extends CustomPanel {
    private static final HDEmptyBorder SWITCH_PADDING = new HDEmptyBorder(1, 3, 1, 0);
    private final String title;
    private final CustomLabel label;
    private int titleWidth;

    public SettingHeading(String title, JComponent control, Color textColor) {
        super(new BorderLayout(ScaleUtil.scale(4), 0));
        this.title = title;
        label = new CustomLabel();
        label.setLocalizedHtml("", title);
        label.setForeground(textColor);
        label.setHorizontalAlignment(SwingConstants.LEADING);
        label.setLabelFor(control);
        if (control instanceof CustomCheckBox) bindToggle((CustomCheckBox) control);
        titleWidth = label.getPreferredSize().width;
        add(label, BorderLayout.CENTER);
    }

    // 标题和胶囊控制同一个开关，说明按钮保持独立
    private void bindToggle(CustomCheckBox checkBox) {
        checkBox.setText(null);
        checkBox.getAccessibleContext().setAccessibleName(title);
        checkBox.setBorder(SWITCH_PADDING);
        label.setCursor(checkBox.getCursor());
        label.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event) && checkBox.isEnabled()) checkBox.doClick(0);
            }
        });
    }

    @Override
    public Dimension getPreferredSize() {
        return sizeWithin(Integer.MAX_VALUE);
    }

    public String getTitle() {
        return I18n.localize(title);
    }

    // 标签刷新后重新计算折行的临界宽度
    public void refreshTitleWidth() {
        titleWidth = label.getPreferredSize().width;
        if (label.getLabelFor() instanceof CustomCheckBox)
            label.getLabelFor().getAccessibleContext().setAccessibleName(getTitle());
    }

    public Dimension sizeWithin(int availableWidth) {
        BorderLayout layout = (BorderLayout) getLayout();
        Component note = layout.getLayoutComponent(BorderLayout.LINE_END);
        Dimension noteSize = note == null ? new Dimension() : note.getPreferredSize();
        int extraWidth = note == null ? 0 : noteSize.width + layout.getHgap();
        int width = Math.min(titleWidth, Math.max(0, availableWidth - extraWidth));
        View html = (View) label.getClientProperty(BasicHTML.propertyKey);
        int height = label.getFontMetrics(label.getFont()).getHeight();
        if (html != null && width > 0) {
            html.setSize(width, 0);
            height = (int) Math.ceil(html.getPreferredSpan(View.Y_AXIS));
        }
        return new Dimension(Math.min(availableWidth, width + extraWidth), Math.max(height, noteSize.height));
    }
}
