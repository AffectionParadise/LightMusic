package net.doge.ui.widget.panel;

import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.event.ContainerAdapter;
import java.awt.event.ContainerEvent;

/**
 * 根据可见的标题行和关键词按钮计算高度的滚动面板
 */
public class KeywordsPanel extends CustomPanel implements Scrollable {
    private static final KeywordFlowLayout ROW_LAYOUT = new KeywordFlowLayout();

    public KeywordsPanel() {
        super(null);
    }

    public void addSection(CustomPanel section, CustomPanel heading, CustomPanel buttons) {
        section.setLayout(null);
        heading.setLayout(ROW_LAYOUT);
        buttons.setLayout(ROW_LAYOUT);
        section.add(heading);
        section.add(buttons);
        add(section);
        buttons.addContainerListener(new ContainerAdapter() {
            @Override
            public void componentAdded(ContainerEvent e) {
                revalidate();
                repaint();
            }

            @Override
            public void componentRemoved(ContainerEvent e) {
                revalidate();
                repaint();
            }
        });
    }

    @Override
    public Dimension getPreferredSize() {
        Container parent = getParent();
        if (parent instanceof JViewport && parent.getParent() instanceof JScrollPane) {
            JScrollPane scrollPane = (JScrollPane) parent.getParent();
            if (scrollPane.getWidth() > 0) {
                Insets insets = scrollPane.getInsets();
                Border viewportBorder = scrollPane.getViewportBorder();
                Insets viewportInsets = viewportBorder == null ? new Insets(0, 0, 0, 0)
                        : viewportBorder.getBorderInsets(scrollPane);
                int width = Math.max(0, scrollPane.getWidth() - insets.left - insets.right
                        - viewportInsets.left - viewportInsets.right);
                int height = layoutSections(width, false).height;
                int extentHeight = scrollPane.getHeight() - insets.top - insets.bottom
                        - viewportInsets.top - viewportInsets.bottom;
                // 先以无滚动条的宽度判断是否溢出，再按滚动条出现后的宽度计算换行
                if (height > extentHeight) {
                    width = Math.max(0, width - scrollPane.getVerticalScrollBar().getPreferredSize().width);
                    height = layoutSections(width, false).height;
                }
                return new Dimension(width, height);
            }
        }
        return layoutSections(getWidth() > 0 ? getWidth() : Integer.MAX_VALUE, false);
    }

    @Override
    public void doLayout() {
        layoutSections(getWidth(), true);
    }

    private Dimension layoutSections(int width, boolean position) {
        synchronized (getTreeLock()) {
            int y = 0, preferredWidth = 0;
            for (Component component : getComponents()) {
                if (!component.isVisible()) continue;
                Container section = (Container) component;
                int sectionHeight = 0;
                for (Component row : section.getComponents()) {
                    if (!row.isVisible()) continue;
                    Dimension size = ROW_LAYOUT.layoutRows((Container) row, width, false);
                    if (position) row.setBounds(0, sectionHeight, width, size.height);
                    sectionHeight += size.height;
                    preferredWidth = Math.max(preferredWidth, size.width);
                }
                if (position) section.setBounds(0, y, width, sectionHeight);
                y += sectionHeight;
            }
            return new Dimension(preferredWidth, y);
        }
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return ScaleUtil.scale(30);
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return Math.max(getScrollableUnitIncrement(visibleRect, orientation, direction), visibleRect.height);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }

    private static class KeywordFlowLayout extends HDFlowLayout {
        private KeywordFlowLayout() {
            super(LEFT);
        }

        @Override
        public void layoutContainer(Container target) {
            synchronized (target.getTreeLock()) {
                layoutRows(target, target.getWidth(), true);
            }
        }

        private Dimension layoutRows(Container target, int width, boolean position) {
            Insets insets = target.getInsets();
            int hGap = getHgap(), vGap = getVgap();
            int horizontalPadding = insets.left + insets.right + 2 * hGap;
            int maxWidth = Math.max(0, width - horizontalPadding);
            int rowWidth = 0, rowHeight = 0, preferredWidth = 0, y = insets.top + vGap;
            Component[] components = target.getComponents();
            int rowStart = 0;
            for (int i = 0; i < components.length; i++) {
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
            if (position) centerRow(components, rowStart, components.length, y, rowHeight);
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
}
