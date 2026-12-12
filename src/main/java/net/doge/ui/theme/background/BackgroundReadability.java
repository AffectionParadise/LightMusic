package net.doge.ui.theme.background;

import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.color.ColorContrast;

import java.awt.*;
import java.awt.image.BufferedImage;

// 低分辨率采样后平滑插值，仅遮罩与正文对比不足的区域
public final class BackgroundReadability {
    public static BufferedImage apply(BufferedImage image, ThemeColors colors) {
        int w = image.getWidth(), h = image.getHeight();
        int nx = Math.max(1, w / 72), ny = Math.max(1, h / 72);
        BufferedImage mask = new BufferedImage(nx, ny, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < ny; y++)
            for (int x = 0; x < nx; x++) {
                double strength = 0;
                for (int i = 0; i < 3; i++)
                    for (int j = 0; j < 3; j++) {
                        Color sample = new Color(image.getRGB((6 * x + 2 * i + 1) * w / (6 * nx), (6 * y + 2 * j + 1) * h / (6 * ny)));
                        double a = 0;
                        while (a < .90 && ColorContrast.ratio(colors.text, ColorContrast.mix(sample, colors.background, a)) < 5.5)
                            a += .06;
                        strength = Math.max(strength, a);
                    }
                mask.setRGB(x, y, ColorContrast.alpha(colors.background, strength).getRGB());
            }
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D canvas = result.createGraphics();
        canvas.drawImage(image, 0, 0, null);
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        canvas.drawImage(mask, 0, 0, w, h, null);
        canvas.dispose();
        return result;
    }
}
