package net.doge.ui.widget.base;

import net.doge.ui.UIPreProcessor;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.button.NavigationButton;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.toolbar.WrappingToolBar;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import static net.doge.infra.image.ScaleUtil.scale;

// 覆盖对话框的互斥选页、换行、快速反向切换和分段键盘导航。
public final class NavigationChecks {
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(() -> {
            checkUnderline();
            checkPages();
            checkSegments();
        });
    }

    // 动画每一帧都应位于起始或目标行，不能穿过中间行文字。
    private static void checkUnderline() {
        Rectangle first = new Rectangle(10, 24, 60, 2);
        Rectangle last = new Rectangle(150, 24, 80, 2);
        Rectangle middle = SlidingUnderline.frame(first, last, .5f);
        require(middle.equals(new Rectangle(80, 24, 70, 2)), "horizontal midpoint");
        require(SlidingUnderline.frame(middle, first, 0).equals(middle), "reverse continuity");
        last.y = 96;
        for (int i = 0; i <= 100; i++) {
            Rectangle frame = SlidingUnderline.frame(first, last, i / 100f);
            require(frame.y == first.y || frame.y == last.y, "wrong row");
            require(frame.width >= 0 && frame.width <= (i < 50 ? first.width : last.width), "width");
        }
        require(SlidingUnderline.frame(first, last, .5f).width == 0, "row change");
        require(SlidingUnderline.frame(first, last, 1).equals(last), "destination");
    }

    // 通过真实按钮模型与 CardLayout 验证每次点击后只选中当前页。
    private static void checkPages() {
        JPanel host = new JPanel(new BorderLayout());
        JPanel pages = new JPanel(new CardLayout());
        WrappingToolBar tabs = new WrappingToolBar();
        host.add(tabs, BorderLayout.NORTH);
        host.add(pages, BorderLayout.CENTER);
        for (String name : new String[]{"音调", "Equalizer", "Soundstage", "特殊音效", "Advanced"})
            tabs.addPage(pages, name, name, new JPanel());
        host.setSize(scale(210), scale(420));
        host.addNotify();
        try {
            host.doLayout();
            tabs.doLayout();
            require(tabs.getComponent(4).getY() > tabs.getComponent(0).getY(), "tabs not wrapped");
            for (int index : new int[]{0, 1, 2, 3, 4, 0, 3, 1, 1}) {
                ((NavigationButton) tabs.getComponent(index)).doClick(0);
                for (int i = 0; i < tabs.getComponentCount(); i++) {
                    NavigationButton button = (NavigationButton) tabs.getComponent(i);
                    require(button.isSelected() == (i == index), "multiple selection");
                    require(pages.getComponent(i).isVisible() == (i == index), "wrong page");
                    require(tabs.contains(button.getX() + button.getWidth() - 1,
                            button.getY() + button.getHeight() - 1), "clipped button");
                }
            }
            host.setSize(scale(900), scale(420));
            host.doLayout();
            tabs.doLayout();
            require(tabs.getComponent(4).getY() == tabs.getComponent(0).getY(), "stale row");
            NavigationButton selected = (NavigationButton) tabs.getComponent(1);
            require(lineVisible(tabs, selected), "missing underline after resize");
            tabs.select(null);
            require(!selected.isSelected() && !lineVisible(tabs, selected), "stale underline");
        } finally {
            host.removeNotify();
        }
    }

    // 检查父容器绘制的指示线是否与按钮底部对齐。
    private static boolean lineVisible(WrappingToolBar tabs, NavigationButton button) {
        BufferedImage image = new BufferedImage(tabs.getWidth(), tabs.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            tabs.paint(g);
            return (image.getRGB(button.getX() + button.getWidth() / 2, button.getY() + button.getHeight() - 1) >>> 24) > 0;
        } finally {
            g.dispose();
        }
    }

    // 检查窄窗口中分段的宽高、禁用项跳过和刷新后的选中状态。
    private static void checkSegments() {
        SegmentedControl tabs = new SegmentedControl("Get started", "Settings", "Audio effects");
        JPanel host = new JPanel(new BorderLayout());
        host.add(tabs, BorderLayout.NORTH);
        host.setSize(scale(212), scale(240));
        host.doLayout();
        tabs.doLayout();
        require(tabs.getHeight() == tabs.heightForWidth(host.getWidth()), "wrong height");
        int[] changes = {0};
        tabs.addChangeListener(e -> changes[0]++);
        tabs.setOptionEnabled(1, false, "offline");
        JComponent first = (JComponent) tabs.getComponent(0);
        Object action = first.getInputMap().get(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0));
        first.getActionMap().get(action).actionPerformed(null);
        tabs.setSelectedIndex(2);
        tabs.refreshOptions();
        first.setForeground(Color.MAGENTA);
        tabs.applyTheme(ThemeManager.target());
        require(tabs.getSelectedIndex() == 2 && changes[0] == 1, "unexpected selection event");
        int right = 0;
        for (Component child : tabs.getComponents()) {
            require(child.getX() >= right && child.getWidth() > 0, "overlapping segments");
            require(child.getForeground().equals(ThemeManager.target().text), "stale text color");
            right = child.getX() + child.getWidth();
        }
        require(right < tabs.getWidth(), "overflow");
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
