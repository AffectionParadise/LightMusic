package net.doge.infra.image;

import java.awt.*;

/**
 * @author Doge
 * @description 缩放工具类
 * @date 2020/12/15
 */
public class ScaleUtil {
    // Swing 的尺寸和事件均为逻辑坐标。用户缩放仅应用一次，与操作系统 DPI 无关。
    public static final float SCALE = userScale();

    private static float userScale() {
        try {
            float scale = Float.parseFloat(System.getProperty("lightmusic.uiScale", "1"));
            return Float.isFinite(scale) && scale >= .75f && scale <= 3f ? scale : 1f;
        } catch (NumberFormatException ignored) {
            return 1f;
        }
    }

    // 每次使用组件当前屏幕的变换，不能长期缓存主屏的像素比例。
    public static double deviceScale(Component component) {
        GraphicsConfiguration config = component == null ? null : component.getGraphicsConfiguration();
        if (config == null) return 1;
        var transform = config.getDefaultTransform();
        return Math.max(transform.getScaleX(), transform.getScaleY());
    }

    /**
     * 缩放一个值
     *
     * @param value
     * @return
     */
    public static int scale(int value) {
        if (value > Integer.MAX_VALUE / SCALE) return value;
        return Math.round(value * SCALE);
    }

    public static double scale(double value) {
        if (value > Double.MAX_VALUE / SCALE) return value;
        return value * SCALE;
    }
}