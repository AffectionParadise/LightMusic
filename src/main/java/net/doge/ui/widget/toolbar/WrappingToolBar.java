package net.doge.ui.widget.toolbar;

import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.layout.KeywordFlowLayout;
import net.doge.ui.widget.base.SlidingUnderline;
import net.doge.ui.widget.button.NavigationButton;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.function.IntSupplier;

/**
 * 按按钮自身宽度向左排列的多行工具栏。
 */
public final class WrappingToolBar extends CustomToolBar {
    private final KeywordFlowLayout wrappingLayout = new KeywordFlowLayout();
    private final SlidingUnderline underline = new SlidingUnderline(this);

    private final IntSupplier availableWidth;

    public WrappingToolBar() {
        this(null);
    }

    // 设置页在父容器首次布局前即可按已知的内容区宽度测量锚点。
    public WrappingToolBar(IntSupplier availableWidth) {
        this.availableWidth = availableWidth;
        wrappingLayout.setHgap(ScaleUtil.scale(availableWidth == null ? 6 : 8));
        wrappingLayout.setVgap(ScaleUtil.scale(availableWidth == null ? 4 : 6));
        setLayout(wrappingLayout);
        bindArrow(KeyEvent.VK_LEFT, -1);
        bindArrow(KeyEvent.VK_RIGHT, 1);
    }

    // 列布局分配高度前，按容器当前宽度计算所需行数
    @Override
    public Dimension getPreferredSize() {
        Container parent = getParent();
        int width = availableWidth == null ? 0 : availableWidth.getAsInt();
        if (width <= 0 && parent != null) {
            Insets insets = parent.getInsets();
            width = parent.getWidth() - insets.left - insets.right;
        }
        if (width <= 0) return super.getPreferredSize();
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

    // 页面、按钮亮度与下划线只通过同一入口切换，普通 JButton 不会由 ButtonGroup 自动互斥。
    public void addPage(Container pages, String key, String title, JComponent page) {
        CardLayout cards = (CardLayout) pages.getLayout();
        pages.add(page, key);
        NavigationButton tab = new NavigationButton(title, null, true);
        add(tab);
        tab.addActionListener(event -> {
            if (tab.isSelected()) return;
            select(tab);
            cards.show(pages, key);
        });
        if (getComponentCount() == 1) select(tab);
    }

    // 当前页的滚动位置也能驱动导航，始终只点亮一个可见按钮。
    public void select(NavigationButton active) {
        for (int i = 0; i < getComponentCount(); i++) {
            Component child = getComponent(i);
            if (!(child instanceof NavigationButton)) continue;
            NavigationButton tab = (NavigationButton) child;
            if (tab.isSelected() != (tab == active)) tab.setSelected(tab == active);
        }
        setUnderlineTarget(active);
    }

    // 左右键沿显示顺序跨行导航，跳过隐藏或禁用的入口。
    private void bindArrow(int key, int direction) {
        String action = "navigation." + direction;
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key, 0), action);
        getActionMap().put(action, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                Component focus = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
                if (focus == null || focus.getParent() != WrappingToolBar.this) return;
                int start = getComponentZOrder(focus), count = getComponentCount();
                for (int step = 1; step < count; step++) {
                    Component child = getComponent(Math.floorMod(start + direction * step, count));
                    if (!(child instanceof NavigationButton) || !child.isVisible() || !child.isEnabled()) continue;
                    child.requestFocusInWindow();
                    ((NavigationButton) child).doClick(0);
                    break;
                }
            }
        });
    }

    public void setUnderlineTarget(NavigationButton button) {
        underline.select(button);
    }

    // 子按钮悬停重绘时也重画父层的指示线。
    @Override
    protected boolean isPaintingOrigin() {
        return true;
    }

    @Override
    protected void paintChildren(Graphics g) {
        super.paintChildren(g);
        underline.paint(g);
    }
}
