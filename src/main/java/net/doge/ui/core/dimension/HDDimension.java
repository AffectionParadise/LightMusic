package net.doge.ui.core.dimension;

import net.doge.infra.image.ScaleUtil;

import java.awt.*;

/**
 * 适配 DPI 的高清尺寸
 */
public class HDDimension extends Dimension {
    public HDDimension(int width, int height) {
        super(ScaleUtil.scale(width), ScaleUtil.scale(height));
    }

    // 单行表单控件共用高度，主题字体较高时保留足够的上下留白
    public static int inputHeight(FontMetrics metrics) {
        return Math.max(ScaleUtil.scale(30), metrics.getHeight() + 2 * ScaleUtil.scale(5));
    }
}
