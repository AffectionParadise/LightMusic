package net.doge.infra.image;

import net.doge.infra.resources.manager.LMIconManager;

import java.awt.image.BufferedImage;

/**
 * @author Doge
 * @description 图片参数
 * @date 2020/12/7
 */
public class ImageConstants {
    // 头像图标
    public static final int PROFILE_WIDTH = ScaleUtil.scale(70);
    // 预留封面悬停放大的采样空间，避免在列表渲染时放大低分辨率缩略图。
    public static final int COVER_WIDTH = ScaleUtil.scale(208);
    public static final int MV_COVER_WIDTH = ScaleUtil.scale(288);

    // 默认图片
    public static final BufferedImage DEFAULT_IMG = LMIconManager.getImage("brand.cover");
}
