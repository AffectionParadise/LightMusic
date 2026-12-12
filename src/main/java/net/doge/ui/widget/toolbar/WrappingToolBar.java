package net.doge.ui.widget.toolbar;

import net.doge.ui.core.layout.KeywordFlowLayout;
import net.doge.ui.widget.base.SlidingUnderline;
import net.doge.ui.widget.button.NavigationButton;
import net.doge.infra.image.ScaleUtil;

import java.awt.*;

/**
 * 按按钮自身宽度向左排列的多行工具栏。
 */
public final class WrappingToolBar extends CustomToolBar {
    private final KeywordFlowLayout wrappingLayout = new KeywordFlowLayout();
    private final SlidingUnderline underline = new SlidingUnderline(this);

    public WrappingToolBar() {
        wrappingLayout.setHgap(ScaleUtil.scale(6));
        wrappingLayout.setVgap(ScaleUtil.scale(4));
        setLayout(wrappingLayout);
    }

    // 列布局分配高度前，按容器当前宽度计算所需行数
    @Override
    public Dimension getPreferredSize() {
        Container parent = getParent();
        if (parent == null || parent.getWidth() <= 0) return super.getPreferredSize();
        Insets insets = parent.getInsets();
        int width = Math.max(0, parent.getWidth() - insets.left - insets.right);
        synchronized (getTreeLock()) {
            return wrappingLayout.layoutRows(this, width, false);
        }
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(0, getPreferredSize().height);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    public void setUnderlineTarget(NavigationButton button) {
        underline.select(button);
    }

    @Override
    protected void paintChildren(Graphics g) {
        super.paintChildren(g);
        underline.paint(g);
    }
}
