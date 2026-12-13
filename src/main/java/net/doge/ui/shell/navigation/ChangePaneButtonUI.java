package net.doge.ui.shell.navigation;

import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ImageUtil;
import net.doge.infra.resources.manager.LMIconManager;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.core.animation.CoverMotion;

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
    private BufferedImage frameImg;
    private Color frameTint;

    public ChangePaneButtonUI(ChangePaneButton button) {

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
        if (CoverMotion.hidden(c, c)) return;
        super.paintIcon(g, c, iconRect);
        // 画遮罩
        if (drawMask) {
            Graphics2D g2d = GraphicsUtil.setup(g.create());
            int w = iconRect.width, h = iconRect.height;
            int arc = Math.round(Math.min(w, h) * .2f);
            Color tint = ThemeManager.target().icon;
            if (!tint.equals(frameTint)) {
                frameTint = tint;
                frameImg = ImageUtil.dye(LMIconManager.getImage("player.expandCover"), tint);
            }
            Shape cover = new RoundRectangle2D.Float(iconRect.x, iconRect.y, w, h, arc, arc);
            GraphicsUtil.srcOver(g2d, maskAlpha);
            g2d.setColor(ThemeManager.colors().overlay);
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
