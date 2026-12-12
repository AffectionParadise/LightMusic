package net.doge.ui.background.renderer;

import java.awt.image.BufferedImage;

// 每个渲染器固定绑定一份素材，只接收输出尺寸和连续时间。
@FunctionalInterface
public interface BackgroundRenderer {
    BufferedImage render(int width, int height, double seconds);
}
