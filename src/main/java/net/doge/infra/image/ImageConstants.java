package net.doge.infra.image;

import net.doge.infra.resources.manager.LMIconManager;

import java.awt.image.BufferedImage;

/**
 * @author Doge
 * @description 图片参数
 * @date 2020/12/7
 */
public class ImageConstants {
    // 缩略图用于多块屏幕，保留最高两倍的物理采样密度，避免重复缓存大图。
    private static double thumbnailScale() {
        double factor = 1;
        if (!java.awt.GraphicsEnvironment.isHeadless())
            for (var device : java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices())
                factor = Math.max(factor, device.getDefaultConfiguration().getDefaultTransform().getScaleX());
        return Math.min(2, factor);
    }

    private static final double THUMBNAIL_SCALE = thumbnailScale();
    public static final int PROFILE_WIDTH = ImageSampling.pixels(ScaleUtil.scale(70), THUMBNAIL_SCALE);
    // 预留封面悬停放大的采样空间，避免在列表渲染时放大低分辨率缩略图。
    public static final int COVER_WIDTH = ImageSampling.pixels(ScaleUtil.scale(208), THUMBNAIL_SCALE);
    public static final int MV_COVER_WIDTH = ImageSampling.pixels(ScaleUtil.scale(288), THUMBNAIL_SCALE);

    // 默认图片
    public static final BufferedImage DEFAULT_IMG = LMIconManager.getImage("brand.cover");
}
