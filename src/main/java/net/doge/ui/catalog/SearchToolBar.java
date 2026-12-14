package net.doge.ui.catalog;

import net.doge.ui.widget.toolbar.CustomToolBar;

import javax.swing.*;
import java.awt.*;

// 搜索结果共用顶栏，只有从关联资源进入时才在列表上方保留标题。
public final class SearchToolBar extends CustomToolBar {
    public void showTitle(JComponent title) {
        removeAll();
        appendTitle(this, title);
        revalidate();
        repaint();
    }

    // 评论和乐谱已有返回按钮，只补充居中标题。
    public static void appendTitle(CustomToolBar bar, JComponent title) {
        bar.add(Box.createHorizontalGlue());
        bar.add(title);
        bar.add(Box.createHorizontalGlue());
    }

    @Override
    public Dimension getPreferredSize() {
        return getComponentCount() == 0 ? new Dimension() : super.getPreferredSize();
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }
}
