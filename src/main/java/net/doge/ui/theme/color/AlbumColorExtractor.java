package net.doge.ui.theme.color;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;

import static net.doge.ui.theme.color.ColorContrast.*;

// 对封面做定量采样，优先选择面积较大、饱和度适中的非极端颜色
public final class AlbumColorExtractor {
    private static final Map<BufferedImage, Color> CACHE = new WeakHashMap<>();

    public static synchronized Color extract(BufferedImage image) {
        if (image == null) return null;
        if (CACHE.containsKey(image)) return CACHE.get(image);
        int[][] bins = new int[512][4];
        for (int y = 0; y < 64; y++)
            for (int x = 0; x < 64; x++) {
                int rgb = image.getRGB(x * image.getWidth() / 64, y * image.getHeight() / 64);
                if ((rgb >>> 24) < 128) continue;
                int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
                int[] bin = bins[(r >> 5) * 64 + (g >> 5) * 8 + (b >> 5)];
                bin[0]++;
                bin[1] += r;
                bin[2] += g;
                bin[3] += b;
            }
        double best = 0;
        Color result = null;
        for (int[] bin : bins) {
            int size = bin[0];
            if (size < 8) continue;
            Color c = new Color(bin[1] / size, bin[2] / size, bin[3] / size);
            double y = luminance(c);
            float saturation = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null)[1];
            if (y < .022 || y > .88 || saturation < .1) continue;
            double score = Math.sqrt(size) * saturation * (1 - Math.abs(y - .35));
            if (score > best) {
                best = score;
                result = c;
            }
        }
        CACHE.put(image, result);
        return result;
    }

    // 中心区域权重稍大，避免边角高光决定整幅画面的明暗
    public static double brightness(BufferedImage image) {
        double value = 0, weight = 0;
        for (int y = 0; y < 24; y++)
            for (int x = 0; x < 32; x++) {
                int w = x >= 4 && x < 28 && y >= 3 && y < 21 ? 2 : 1;
                value += w * luminance(new Color(image.getRGB(x * image.getWidth() / 32, y * image.getHeight() / 24)));
                weight += w;
            }
        return value / weight;
    }
}
