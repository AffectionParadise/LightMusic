package net.doge.ui.widget.base;

import net.doge.constant.core.ui.Colors;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * 对实际发生裁切的上下边缘进行透明度渐隐，只合成受影响的窄条。
 */
public final class VerticalEdgeFade {
    private BufferedImage strip;

    public void paint(Graphics graphics, int width, int height, int top, int bottom, Consumer<Graphics> painter) {
        int max = height / 2;
        top = Math.min(top, max);
        bottom = Math.min(bottom, max);
        Rectangle clip = graphics.getClipBounds();
        if (width <= 0 || max <= 0 || top == 0 && bottom == 0
                || clip != null && clip.y >= top && clip.y + clip.height <= height - bottom) {
            painter.accept(graphics);
            return;
        }
        Graphics interior = graphics.create();
        interior.clipRect(0, top, width, height - top - bottom);
        if (!interior.getClipBounds().isEmpty()) painter.accept(interior);
        interior.dispose();
        paintStrip(graphics, clip, width, 0, top, true, painter);
        paintStrip(graphics, clip, width, height - bottom, bottom, false, painter);
    }

    // 将裁切方向对应的一条边缘绘制到可复用缓冲后应用透明度遮罩
    private void paintStrip(Graphics graphics, Rectangle clip, int width, int y, int height, boolean top,
                            Consumer<Graphics> painter) {
        if (height <= 0 || clip != null && !clip.intersects(0, y, width, height)) return;
        if (strip == null || strip.getWidth() != width || strip.getHeight() < height)
            strip = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D canvas = strip.createGraphics();
        canvas.setComposite(AlphaComposite.Clear);
        canvas.fillRect(0, 0, width, height);
        canvas.setComposite(AlphaComposite.SrcOver);
        canvas.clipRect(0, 0, width, height);
        Graphics view = canvas.create();
        view.translate(0, -y);
        view.setFont(graphics.getFont());
        view.setColor(graphics.getColor());
        painter.accept(view);
        view.dispose();
        canvas.setComposite(AlphaComposite.DstIn);
        canvas.setPaint(new GradientPaint(0, 0, top ? Colors.TRANSPARENT : Colors.WHITE,
                0, height, top ? Colors.WHITE : Colors.TRANSPARENT));
        canvas.fillRect(0, 0, width, height);
        canvas.dispose();
        graphics.drawImage(strip, 0, y, width, y + height, 0, 0, width, height, null);
    }
}
