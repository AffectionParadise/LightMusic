package net.doge.ui.core.layout;

import java.awt.*;

/**
 * 在普通边界布局后方放置填满容器的背景层。
 */
public final class BackgroundBorderLayout extends BorderLayout {
    public static final String BACKGROUND = "background";
    private Component background;

    @Override
    public void addLayoutComponent(Component component, Object constraints) {
        if (BACKGROUND.equals(constraints)) background = component;
        else super.addLayoutComponent(component, constraints);
    }

    @Override
    public void removeLayoutComponent(Component component) {
        if (component == background) background = null;
        else super.removeLayoutComponent(component);
    }

    @Override
    public void layoutContainer(Container parent) {
        super.layoutContainer(parent);
        if (background != null) background.setBounds(0, 0, parent.getWidth(), parent.getHeight());
    }

    public boolean isBackgroundVisible() {
        return background != null && background.isVisible();
    }
}
