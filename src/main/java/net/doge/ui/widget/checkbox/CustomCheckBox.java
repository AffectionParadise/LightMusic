package net.doge.ui.widget.checkbox;

import net.doge.ui.UiAppearance;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.tooltip.CustomToolTip;

import javax.swing.*;
import java.awt.*;

public class CustomCheckBox extends JCheckBox {
    private static final HDEmptyBorder PADDING = new HDEmptyBorder(1, 3, 1, 3);
    private final AnimatedCheckBoxIcon checkIcon;

    public CustomCheckBox() {
        this(null);
    }

    public CustomCheckBox(String text) {
        super(text);
        checkIcon = new AnimatedCheckBoxIcon(this);
        init();
    }

    private void init() {
        UiAppearance.track(this);
        setOpaque(false);
        setFocusPainted(false);
        setBorder(PADDING);
        setFont(Fonts.NORMAL);
        setForeground(ThemeManager.target().text);
        setHorizontalTextPosition(SwingConstants.LEADING);
        setIconTextGap(ScaleUtil.scale(6));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setIcon(checkIcon);
        setSelectedIcon(checkIcon);
        setDisabledIcon(checkIcon);
        setDisabledSelectedIcon(checkIcon);
    }

    public void updateIconTheme() {
        checkIcon.updateTheme();
        repaint();
    }

    // 开关的交互区域与同一行的其他输入控件等高
    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        if (!isPreferredSizeSet())
            size.height = Math.max(size.height, HDDimension.inputHeight(getFontMetrics(getFont())));
        return size;
    }

    @Override
    public JToolTip createToolTip() {
        return CustomToolTip.forComponent(this);
    }
}
