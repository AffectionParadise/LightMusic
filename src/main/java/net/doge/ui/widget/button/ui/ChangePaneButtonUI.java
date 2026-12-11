package net.doge.ui.widget.button.ui;

import net.doge.constant.core.ui.Colors;
import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.ui.widget.button.ChangePaneButton;
import net.doge.util.core.img.ImageUtil;
import net.doge.util.lmdata.manager.LMIconManager;
import net.doge.util.ui.GraphicsUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * @author Doge
 * @description 为 ChangePaneButton 设定的自定义 UI，图标添加遮罩
 * @date 2020/12/13
 */
public class ChangePaneButtonUI extends BasicButtonUI {
    private boolean drawMask;
    private boolean drawMaskIncreasing;
    private final Timer drawMaskTimer;
    private float maskAlpha;
    private final float destMaskAlpha = 0.3f;
    private final BufferedImage frameImg;

    public ChangePaneButtonUI(ChangePaneButton button) {
        frameImg = ImageUtil.dye(LMIconManager.getImage("control.frame"), UIStyleStorage.currUIStyle.getIconColor());

        drawMaskTimer = new Timer(2, e -> {
            Timer timer = (Timer) e.getSource();
            if (drawMaskIncreasing) maskAlpha = Math.min(destMaskAlpha, maskAlpha + 0.005f);
            else maskAlpha = Math.max(0f, maskAlpha - 0.005f);
            if (maskAlpha >= destMaskAlpha) timer.stop();
            else if (maskAlpha <= 0f) {
                drawMask = false;
                timer.stop();
            }
            button.repaint();
        });
    }

    public void transitionDrawMask(boolean drawMaskIncreasing) {
        this.drawMask = true;
        this.drawMaskIncreasing = drawMaskIncreasing;
        if (drawMaskTimer.isRunning()) return;
        drawMaskTimer.start();
    }

    @Override
    protected void paintIcon(Graphics g, JComponent c, Rectangle iconRect) {
        super.paintIcon(g, c, iconRect);
        // 画遮罩
        if (drawMask) {
            Graphics2D g2d = GraphicsUtil.setup(g.create());
            int w = iconRect.width, h = iconRect.height;
            int arc = (int) (w * ScaleUtil.scale(0.2));
            Shape cover = new RoundRectangle2D.Float(iconRect.x, iconRect.y, w, h, arc, arc);
            GraphicsUtil.srcOver(g2d, maskAlpha);
            g2d.setColor(Colors.BLACK);
            g2d.fill(cover);
            g2d.clip(cover);
            double scale = Math.min(w / (double) frameImg.getWidth(), h / (double) frameImg.getHeight());
            int frameWidth = (int) Math.round(frameImg.getWidth() * scale);
            int frameHeight = (int) Math.round(frameImg.getHeight() * scale);
            GraphicsUtil.srcOver(g2d, Math.min(1f, maskAlpha * 3));
            g2d.drawImage(frameImg, iconRect.x + (w - frameWidth) / 2, iconRect.y + (h - frameHeight) / 2,
                    frameWidth, frameHeight, null);
            g2d.dispose();
        }
    }
}
