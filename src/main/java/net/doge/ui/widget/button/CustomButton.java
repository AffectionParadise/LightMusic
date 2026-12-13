package net.doge.ui.widget.button;

import lombok.Getter;
import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.button.base.BaseButton;
import net.doge.ui.widget.button.listener.CustomButtonMouseAdapter;

import java.awt.*;
import javax.swing.*;

public class CustomButton extends BaseButton implements ExtendedOpacitySupported {
    private boolean drawBg;
    private boolean drawBgIncreasing;
    private Timer drawBgTimer;
    private float bgAlpha;
    private final float destBgAlpha = 0.2f;
    @Getter
    private float extendedOpacity = 1f;


    // 创建带本地化说明和无障碍名称的方形图标按钮。
    public static CustomButton icon(String icon, String label, int size) {
        CustomButton button = new CustomButton(ThemeIcon.load(icon));
        button.setPreferredSize(new HDDimension(size, size));
        String name = I18n.getText(label);
        button.setToolTipText(name);
        button.getAccessibleContext().setAccessibleName(name);
        return button;
    }

    public CustomButton() {
        this(null, null);
    }

    public CustomButton(String text) {
        this(text, null);
    }

    public CustomButton(Icon icon) {
        this(null, icon);
    }

    public CustomButton(String text, Icon icon) {
        super(text, icon);
        init();
    }

    private void init() {
        addMouseListener(new CustomButtonMouseAdapter(this));

        drawBgTimer = new Timer(2, e -> {
            if (drawBgIncreasing) bgAlpha = Math.min(destBgAlpha, bgAlpha + 0.005f);
            else bgAlpha = Math.max(0f, bgAlpha - 0.005f);
            if (bgAlpha >= destBgAlpha) drawBgTimer.stop();
            else if (bgAlpha <= 0f) {
                drawBg = false;
                drawBgTimer.stop();
            }
            repaint();
        });
    }

    public void transitionDrawBg(boolean drawBgIncreasing) {
        this.drawBg = true;
        this.drawBgIncreasing = drawBgIncreasing;
        if (drawBgTimer.isRunning()) return;
        drawBgTimer.start();
    }

    @Override
    public void setEnabled(boolean b) {
        super.setEnabled(b);
        if (!b) transitionDrawBg(false);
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

    // 允许布局与缩放产生一像素舍入误差，长按钮仍使用圆角矩形。
    static void paintMask(Graphics2D canvas, int width, int height, int radius) {
        if (width <= 0 || height <= 0) return;
        int edge = Math.min(width, height);
        if (Math.abs(width - height) <= 1) canvas.fillOval((width - edge) / 2, (height - edge) / 2, edge, edge);
        else canvas.fillRoundRect(0, 0, width, height, Math.min(radius, edge), Math.min(radius, edge));
    }

    @Override
    public void paintComponent(Graphics g) {
        // 画背景
        if (drawBg) {
            Graphics2D g2d = GraphicsUtil.setup(g);
            int w = getWidth(), h = getHeight();
            GraphicsUtil.srcOver(g2d, extendedOpacity * bgAlpha);
            Color hoverColor = getModel().isPressed() ? ThemeManager.colors().pressedAccent : ThemeManager.colors().hoverAccent;
            g2d.setColor(hoverColor);
            paintMask(g2d, w, h, ScaleUtil.scale(12));
        }
        GraphicsUtil.srcOver(g, extendedOpacity);
        super.paintComponent(g);
    }
}
