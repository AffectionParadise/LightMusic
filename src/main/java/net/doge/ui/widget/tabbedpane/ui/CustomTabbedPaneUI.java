package net.doge.ui.widget.tabbedpane.ui;

import net.doge.ui.widget.tabbedpane.CustomTabbedPane;

import javax.swing.*;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import java.awt.*;

/**
 * @author Doge
 * @description 选项卡面板自定义 UI
 * @date 2020/12/13
 */
public class CustomTabbedPaneUI extends BasicTabbedPaneUI {
    // 隐藏标签头时，在对应的导航方向上收起它占用的位置
    private boolean stripHidden() {
        return tabPane instanceof CustomTabbedPane && !((CustomTabbedPane) tabPane).isTabStripVisible();
    }

    @Override
    protected int calculateTabAreaHeight(int placement, int runs, int height) {
        return stripHidden() ? 0 : super.calculateTabAreaHeight(placement, runs, height);
    }

    private boolean isHiddenTab(int index) {
        if (stripHidden()) return true;
        if (index < 0) return false;
        Component header = tabPane.getTabComponentAt(index);
        return header != null && !header.isVisible();
    }

    @Override
    protected int calculateTabHeight(int tabPlacement, int tabIndex, int fontHeight) {
        if ((tabPlacement == LEFT || tabPlacement == RIGHT) && isHiddenTab(tabIndex)) return 0;
        return super.calculateTabHeight(tabPlacement, tabIndex, fontHeight);
    }

    @Override
    protected int calculateTabWidth(int tabPlacement, int tabIndex, FontMetrics metrics) {
        if ((tabPlacement == TOP || tabPlacement == BOTTOM) && isHiddenTab(tabIndex)) return 0;
        return super.calculateTabWidth(tabPlacement, tabIndex, metrics);
    }

    // 纵向选中背景只沿侧栏移动，取消 Swing 对选中标签额外施加的横向偏移。
    @Override
    protected int getTabLabelShiftX(int tabPlacement, int tabIndex, boolean isSelected) {
        if (tabPlacement == LEFT || tabPlacement == RIGHT) return 0;
        return super.getTabLabelShiftX(tabPlacement, tabIndex, isSelected);
    }

    @Override
    protected Insets getSelectedTabPadInsets(int tabPlacement) {
        if (isHiddenTab(tabPane.getSelectedIndex())) return new Insets(0, 0, 0, 0);
        return super.getSelectedTabPadInsets(tabPlacement);
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        try {
            super.paint(g, c);
        } catch (Exception e) {

        }
    }

    @Override
    protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex, int x, int y, int w, int h, boolean isSelected) {
        // 不绘制标签边框
    }

    @Override
    protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex, int x, int y, int w, int h, boolean isSelected) {
        // 不绘制标签背景
    }

    @Override
    protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
        // 不绘制内容背景
    }
}
