package net.doge.ui.widget.panel;

import net.doge.ui.core.layout.KeywordFlowLayout;
import net.doge.infra.image.ScaleUtil;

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
            Insets insets = getInsets();
            int contentWidth = Math.max(0, width - insets.left - insets.right);
            int y = insets.top, preferredWidth = 0;
            for (Component component : getComponents()) {
                if (!component.isVisible()) continue;
                Container section = (Container) component;
                int sectionHeight = 0;
                for (Component row : section.getComponents()) {
                    if (!row.isVisible()) continue;
                    Dimension size = ROW_LAYOUT.layoutRows((Container) row, contentWidth, false);
                    if (position) row.setBounds(0, sectionHeight, contentWidth, size.height);
                    sectionHeight += size.height;
                    preferredWidth = Math.max(preferredWidth, size.width);
                }
                if (position) section.setBounds(insets.left, y, contentWidth, sectionHeight);
                y += sectionHeight;
            }
            return new Dimension(preferredWidth + insets.left + insets.right, y + insets.bottom);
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
}
