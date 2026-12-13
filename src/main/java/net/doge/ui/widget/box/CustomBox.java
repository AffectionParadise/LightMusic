package net.doge.ui.widget.box;

import net.doge.ui.core.animation.ComponentChangeFadingAnimation;

import lombok.Getter;
import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.UiAppearance;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.list.ListLoading;

import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description 自定义 Box
 * @date 2020/12/13
 */
public class CustomBox extends Box implements ExtendedOpacitySupported {
    @Getter
    private float extendedOpacity = 1f;

    public CustomBox(int axis) {
        super(axis);
        UiAppearance.track(this);
    }

    public static CustomBox createHorizontalBox() {
        return new CustomBox(BoxLayout.X_AXIS);
    }

    public static CustomBox createVerticalBox() {
        return new CustomBox(BoxLayout.Y_AXIS);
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

    // 提示显示时子项重绘需经过容器，防止悬停或滚动将提示局部擦除。
    @Override
    protected boolean isPaintingOrigin() {
        return ComponentChangeFadingAnimation.active(this) || ListLoading.visible(this) || super.isPaintingOrigin();
    }

    @Override
    protected void paintChildren(Graphics g) {
        super.paintChildren(g);
        ListLoading.paint(this, g);
    }

    @Override
    protected void paintComponent(Graphics g) {
        GraphicsUtil.srcOver(g, extendedOpacity);
        super.paintComponent(g);
    }

    @Override
    public void paint(Graphics g) {
        if (!ComponentChangeFadingAnimation.paintFrame(this, g)) super.paint(g);
    }
}
