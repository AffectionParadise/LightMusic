package net.doge.ui.background.filter;

import java.awt.image.BufferedImage;

// 滤镜只处理渲染器生成的独立图像。
@FunctionalInterface
public interface BackgroundFilter {
    BufferedImage apply(BufferedImage frame);
}
