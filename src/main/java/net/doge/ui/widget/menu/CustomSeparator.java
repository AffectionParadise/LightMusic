package net.doge.ui.widget.menu;

import net.doge.ui.theme.ThemeManager;

import lombok.Getter;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;

import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description 自定义菜单分隔符
 * @date 2020/12/13
 */
public class CustomSeparator extends JSeparator implements ExtendedOpacitySupported {
    private final int HORIZONTAL_INSET = ScaleUtil.scale(8);
    @Getter
    private float extendedOpacity = 1f;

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
        Graphics2D g2d = GraphicsUtil.setup(g);
        GraphicsUtil.srcOver(g2d, extendedOpacity);
        g2d.setColor(ThemeManager.colors().divider);
        g2d.fillRect(HORIZONTAL_INSET, 0, getWidth() - 2 * HORIZONTAL_INSET, getHeight());
    }
}
