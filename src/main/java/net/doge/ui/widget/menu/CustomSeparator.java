package net.doge.ui.widget.menu;

import lombok.Getter;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.base.ExtendedOpacitySupported;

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
    public Dimension getPreferredSize() {
        return getOrientation() == VERTICAL ? new Dimension(ScaleUtil.scale(9), ScaleUtil.scale(32))
                : new Dimension(0, ScaleUtil.scale(9));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2d = GraphicsUtil.setup(g);
        GraphicsUtil.srcOver(g2d, extendedOpacity);
        g2d.setColor(ThemeManager.colors().divider);
        if (getOrientation() == VERTICAL) {
            g2d.fillRect(getWidth() / 2, ScaleUtil.scale(5), 1, getHeight() - ScaleUtil.scale(10));
        } else g2d.fillRect(HORIZONTAL_INSET, getHeight() / 2, getWidth() - 2 * HORIZONTAL_INSET, 1);
    }
}
