package net.doge.infra.image;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

// 在目标屏幕的像素网格上合成透明层，保留分数缩放时文字基线的亚像素位置。
public final class DeviceLayer {
    private BufferedImage image;
    private double sx, sy, phaseX, phaseY;

    // 不复用其它屏幕的像素尺寸，避免动画结束后字形或线宽突然变化。
    public void render(Graphics2D target, int width, int height, Consumer<Graphics2D> painter) {
        AffineTransform transform = target.getTransform();
        double x = transform.getTranslateX(), y = transform.getTranslateY();
        phaseX = x - Math.floor(x);
        phaseY = y - Math.floor(y);
        render(target, transform, width, height, painter);
    }

    // 关闭弹层时组件即将移除，此时仅有窗口的设备变换。
    public void capture(Component owner, Consumer<Graphics2D> painter) {
        GraphicsConfiguration config = owner.getGraphicsConfiguration();
        phaseX = phaseY = 0;
        render(null, config == null ? new AffineTransform() : config.getDefaultTransform(),
                owner.getWidth(), owner.getHeight(), painter);
    }

    private void render(Graphics2D target, AffineTransform transform, int width, int height, Consumer<Graphics2D> painter) {
        sx = Math.max(1, Math.abs(transform.getScaleX()));
        sy = Math.max(1, Math.abs(transform.getScaleY()));
        int w = (int) Math.ceil(width * sx + phaseX), h = (int) Math.ceil(height * sy + phaseY);
        if (image == null || image.getWidth() != w || image.getHeight() != h)
            image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        try {
            g.setComposite(AlphaComposite.Clear);
            g.fillRect(0, 0, w, h);
            g.setComposite(AlphaComposite.SrcOver);
            g.translate(phaseX, phaseY);
            g.scale(sx, sy);
            g.clipRect(0, 0, width, height);
            if (target != null) {
                g.setRenderingHints(target.getRenderingHints());
                g.setFont(target.getFont());
                g.setColor(target.getColor());
            }
            GraphicsUtil.prepareTextLayer(g);
            painter.accept(g);
        } finally {
            g.dispose();
        }
    }

    // 位移取整到设备像素，避免对文字和图标再次插值。
    public void draw(Graphics2D g, int dx, int dy) {
        AffineTransform placement = AffineTransform.getScaleInstance(1 / sx, 1 / sy);
        placement.translate(Math.round(dx * sx) - phaseX, Math.round(dy * sy) - phaseY);
        g.drawImage(image, placement, null);
    }
}
