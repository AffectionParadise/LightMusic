package net.doge.ui.widget.button;

import net.doge.ui.theme.ThemeManager;

import lombok.Getter;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.button.base.BaseButton;
import net.doge.ui.widget.button.listener.CustomButtonMouseAdapter;
import net.doge.util.core.img.ImageUtil;
import net.doge.infra.resources.manager.LMIconManager;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

public class CustomButton extends BaseButton implements ExtendedOpacitySupported {
    private boolean drawBg;
    private boolean drawBgIncreasing;
    private Timer drawBgTimer;
    private float bgAlpha;
    private final float destBgAlpha = 0.2f;
    @Getter
    private float extendedOpacity = 1f;

    private Color maskColor;
    private BufferedImage cachedMaskImg;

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

    @Override
    public void paintComponent(Graphics g) {
        // 画背景
        if (drawBg) {
            Graphics2D g2d = GraphicsUtil.setup(g);
            int w = getWidth(), h = getHeight();
            GraphicsUtil.srcOver(g2d, extendedOpacity * bgAlpha);
            Color hoverColor = getModel().isPressed() ? ThemeManager.colors().pressedAccent : ThemeManager.colors().hoverAccent;
            if (w - h >= ScaleUtil.scale(10)) {
                g2d.setColor(hoverColor);
                int arc = ScaleUtil.scale(10);
                g2d.fillRoundRect(0, 0, w, h, arc, arc);
            } else {
                // 各按钮独立缓存悬停遮罩，切换主题或尺寸时重新着色
                if (cachedMaskImg == null || cachedMaskImg.getWidth() != w || !hoverColor.equals(maskColor)) {
                    maskColor = hoverColor;
                    cachedMaskImg = ImageUtil.dye(ImageUtil.width(LMIconManager.getImage("form.circle"), w), maskColor);
                }
                g2d.drawImage(cachedMaskImg, 0, 0, w, h, null);
            }
        }
        GraphicsUtil.srcOver(g, extendedOpacity);
        super.paintComponent(g);
    }
}
