package net.doge.ui.core.layout;

import net.doge.ui.widget.panel.SettingHeading;
import net.doge.util.ui.ScaleUtil;

import java.awt.*;
import java.util.function.IntSupplier;

// 开关始终与标题同排，其他控件在宽度不足时可放到标题下方
public final class SettingRowLayout extends BorderLayout {
    private final IntSupplier availableWidth;
    private final boolean keepControlInline;

    public SettingRowLayout(IntSupplier availableWidth, boolean keepControlInline) {
        super(ScaleUtil.scale(12), ScaleUtil.scale(6));
        this.availableWidth = availableWidth;
        this.keepControlInline = keepControlInline;
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        Dimension size = super.preferredLayoutSize(parent);
        Insets insets = parent.getInsets();
        Component label = getLayoutComponent(parent, WEST);
        Dimension controls = getLayoutComponent(parent, CENTER).getPreferredSize();
        int rowWidth = availableWidth.getAsInt();
        if (keepControlInline && label instanceof SettingHeading) {
            int width = Math.max(0, rowWidth - insets.left - insets.right - controls.width - getHgap());
            size.height = insets.top + Math.max(((SettingHeading) label).sizeWithin(width).height, controls.height) + insets.bottom;
        } else if (size.width > rowWidth) {
            Dimension labelSize = sizeWithin(label, Math.max(0, rowWidth - insets.left - insets.right));
            size.height = insets.top + labelSize.height + getVgap() + controls.height + insets.bottom;
        }
        return size;
    }

    @Override
    public void layoutContainer(Container parent) {
        Insets insets = parent.getInsets();
        Component label = getLayoutComponent(parent, WEST);
        Component controls = getLayoutComponent(parent, CENTER);
        int width = Math.max(0, parent.getWidth() - insets.left - insets.right);
        if (keepControlInline && label instanceof SettingHeading) {
            Dimension controlsSize = controls.getPreferredSize();
            int controlWidth = Math.min(width, controlsSize.width);
            int height = Math.max(0, parent.getHeight() - insets.top - insets.bottom);
            Dimension labelSize = ((SettingHeading) label).sizeWithin(Math.max(0, width - controlWidth - getHgap()));
            int labelHeight = Math.min(height, labelSize.height);
            label.setBounds(insets.left, insets.top + (height - labelHeight) / 2, labelSize.width, labelHeight);
            controls.setBounds(insets.left + width - controlWidth, insets.top, controlWidth, height);
            return;
        }
        if (super.preferredLayoutSize(parent).width <= parent.getWidth()) {
            super.layoutContainer(parent);
            return;
        }
        Dimension labelSize = sizeWithin(label, width);
        label.setBounds(insets.left, insets.top, Math.min(width, labelSize.width), labelSize.height);
        controls.setBounds(insets.left, insets.top + labelSize.height + getVgap(), width, controls.getPreferredSize().height);
    }

    private Dimension sizeWithin(Component label, int width) {
        return label instanceof SettingHeading ? ((SettingHeading) label).sizeWithin(width) : label.getPreferredSize();
    }
}
