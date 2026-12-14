package net.doge.ui.widget.tabbedpane;

import net.doge.ui.core.animation.ComponentChangeFadingAnimation;

import lombok.Getter;
import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.SlidingSelection;
import net.doge.ui.widget.button.NavigationButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;

/**
 * @author Doge
 * @description 自定义标签页面板
 * @date 2020/12/13
 */
public class CustomTabbedPane extends JTabbedPane implements ExtendedOpacitySupported {
    private final SlidingSelection selection = new SlidingSelection(this);
    @Getter
    private float extendedOpacity = 1f;

    @Getter
    private boolean tabStripVisible = true;

    // 内容占满标签页时保留原选区、组件和导航历史。
    public void setTabStripVisible(boolean visible) {
        if (tabStripVisible == visible) return;
        tabStripVisible = visible;
        revalidate();
        repaint();
    }

    public CustomTabbedPane(int tabPlacement) {
        super(tabPlacement, SCROLL_TAB_LAYOUT);
        init();
    }

    private void init() {
        setFocusable(false);
        addChangeListener(e -> updateSelection());
    }

    @Override
    public void setTabComponentAt(int index, Component component) {
        super.setTabComponentAt(index, component);
        updateSelection();
        if (component == null) return;
        // 设置标签卡鼠标指针
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        // 注册鼠标事件
        if (!(component instanceof CustomPanel)) return;
        CustomPanel panel = (CustomPanel) component;
        // 第一个 Tab 默认选中样式
        if (index == 0) {
            panel.setForeground(ThemeManager.target().accent);
            panel.setDrawBg(true);
            CustomLabel label = (CustomLabel) panel.getComponent(0);
            label.setOpacity(0.5f);
        }
        panel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (getSelectedIndex() == index) return;
                panel.setForeground(ThemeManager.target().text);
                panel.transitionDrawBg(true);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (getSelectedIndex() == index) return;
                panel.transitionDrawBg(false);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (getSelectedIndex() == index) return;
                // Panel 本身的鼠标事件会覆盖 TabbedPane 的，因此手动触发选择
                setSelectedIndex(index);
            }
        });
    }

    // 一级导航使用背景标记，横向分类由标签容器绘制移动指示线
    private void updateSelection() {
        int index = getSelectedIndex();
        Component header = index < 0 || index >= getTabCount() ? null : getTabComponentAt(index);
        selection.select(header instanceof NavigationButton button ? button : null);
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

    @Override
    protected void paintComponent(Graphics g) {
        GraphicsUtil.srcOver(g, extendedOpacity);
        super.paintComponent(GraphicsUtil.text(g));
    }

    @Override
    protected void paintChildren(Graphics g) {
        if (tabStripVisible && selection.isBackground()) selection.paint(g);
        super.paintChildren(g);
        if (tabStripVisible && !selection.isBackground()) selection.paint(g);
    }

    @Override
    protected boolean isPaintingOrigin() {
        return ComponentChangeFadingAnimation.active(this) || selection != null && tabStripVisible;
    }

    @Override
    public void paint(Graphics g) {
        if (!ComponentChangeFadingAnimation.paintFrame(this, g)) super.paint(g);
    }
}
