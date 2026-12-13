package net.doge.ui.widget.slider;

import net.doge.ui.UiAppearance;
import lombok.Getter;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.slider.ui.FocuslessSliderUI;
import net.doge.ui.widget.tooltip.CustomToolTip;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;

public class CustomSlider extends JSlider implements ExtendedOpacitySupported {
    private CustomToolTip toolTip;
    @Getter
    private float extendedOpacity = 1f;

    public CustomSlider() {
        init();
    }

    @Override
    public void updateUI() {
        setUI(new FocuslessSliderUI(this));
    }

    private void init() {
        UiAppearance.track(this);
        setOpaque(false);
        setFocusable(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    // 与按钮共用主题、字体、圆角和阴影。
    @Override
    public CustomToolTip createToolTip() {
        if (toolTip == null) {
            toolTip = new CustomToolTip();
            toolTip.setComponent(this);
            toolTip.setBorder(BorderFactory.createCompoundBorder(toolTip.getBorder(), new HDEmptyBorder(4, 7, 4, 7)));
        }
        return toolTip;
    }

    // 时间预览对准鼠标，首选滑道上方，空间不足时翻到下方。
    @Override
    public Point getToolTipLocation(MouseEvent event) {
        JRootPane root = getRootPane();
        String text = getToolTipText(event);
        if (root == null || text == null || event == null) return null;
        Rectangle anchor = SwingUtilities.convertRectangle(this, getVisibleRect(), root);
        Point pointer = SwingUtilities.convertPoint(this, event.getPoint(), root);
        anchor.x = pointer.x;
        anchor.width = 1;
        Rectangle bounds = CustomToolTip.availableBounds(this, root, anchor);
        if (bounds.isEmpty()) return null;
        CustomToolTip tip = createToolTip();
        tip.fitToWidth(bounds.width);
        tip.setTipText(text);
        Dimension size = tip.getPreferredSize();
        int gap = ScaleUtil.scale(3);
        int x = Math.max(bounds.x, Math.min(pointer.x - size.width / 2, bounds.x + bounds.width - size.width));
        int y = anchor.y - gap - size.height;
        if (y < bounds.y)
            y = Math.max(bounds.y, Math.min(anchor.y + anchor.height + gap, bounds.y + bounds.height - size.height));
        if (!getComponentOrientation().isLeftToRight()) x += size.width;
        return SwingUtilities.convertPoint(root, x, y, this);
    }

    @Override
    public void setExtendedOpacity(float extendedOpacity) {
        this.extendedOpacity = extendedOpacity;
        repaint();
    }

    @Override
    public void setTreeExtendedOpacity(float extendedOpacity) {
        SwingUtil.setTreeExtendedOpacity(this, extendedOpacity);
    }
}
