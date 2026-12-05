package net.doge.ui.core.layout;

import java.awt.*;

/**
 * 关键词面板流式布局
 */
public class KeywordFlowLayout extends HDFlowLayout {
    public KeywordFlowLayout() {
        super(LEFT);
    }

    @Override
    public void layoutContainer(Container target) {
        synchronized (target.getTreeLock()) {
            layoutRows(target, target.getWidth(), true);
        }
    }

    public Dimension layoutRows(Container target, int width, boolean position) {
        Insets insets = target.getInsets();
        int hGap = getHgap(), vGap = getVgap();
        int horizontalPadding = insets.left + insets.right + 2 * hGap;
        int maxWidth = Math.max(0, width - horizontalPadding);
        int rowWidth = 0, rowHeight = 0, preferredWidth = 0, y = insets.top + vGap;
        Component[] components = target.getComponents();
        int rowStart = 0, len = components.length;
        for (int i = 0; i < len; i++) {
            Component component = components[i];
            if (!component.isVisible()) continue;
            Dimension size = component.getPreferredSize();
            int componentWidth = Math.min(size.width, maxWidth);
            if (rowWidth > 0 && rowWidth + hGap + componentWidth > maxWidth) {
                if (position) centerRow(components, rowStart, i, y, rowHeight);
                preferredWidth = Math.max(preferredWidth, rowWidth);
                y += rowHeight + vGap;
                rowWidth = rowHeight = 0;
                rowStart = i;
            }
            if (rowWidth > 0) rowWidth += hGap;
            if (position) component.setBounds(insets.left + hGap + rowWidth, y, componentWidth, size.height);
            rowWidth += componentWidth;
            rowHeight = Math.max(rowHeight, size.height);
        }
        if (position) centerRow(components, rowStart, len, y, rowHeight);
        if (rowHeight == 0) return new Dimension();
        preferredWidth = Math.max(preferredWidth, rowWidth) + horizontalPadding;
        return new Dimension(preferredWidth, y + rowHeight + vGap + insets.bottom);
    }

    private void centerRow(Component[] components, int start, int end, int y, int height) {
        for (int i = start; i < end; i++) {
            Component component = components[i];
            if (component.isVisible())
                component.setLocation(component.getX(), y + (height - component.getHeight()) / 2);
        }
    }
}
