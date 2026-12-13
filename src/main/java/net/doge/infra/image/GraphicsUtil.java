package net.doge.infra.image;

import net.doge.util.core.math.MathUtil;

import java.awt.*;

/**
 * @author Doge
 * @description 画笔工具类
 * @date 2020/12/15
 */
public class GraphicsUtil {
    private static final RenderingHints.Key TEXT_LAYER = new RenderingHints.Key(0) {
        @Override
        public boolean isCompatibleValue(Object value) {
            return value instanceof Boolean;
        }
    };

    // JDK 8 在半透明底色上直接绘制不透明字形会损坏抗锯齿边缘。
    // 使用最接近 1 的额外透明度走通用混合路径，8 位通道仍保持 255。
    private static final AlphaComposite TRANSLUCENT_OVER = AlphaComposite.SrcOver.derive(Math.nextDown(1f));

    // 仅为透明页面快照及其子画笔启用，屏幕绘制维持原路径。
    public static void prepareTextLayer(Graphics2D canvas) {
        canvas.setRenderingHint(TEXT_LAYER, true);
    }

    // 透明图层、离屏图像也使用灰度抗锯齿，不改变 Swing 自身的字宽测量方式。
    public static Graphics2D text(Graphics g) {
        Graphics2D canvas = (Graphics2D) g;
        canvas.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return canvas;
    }

    /**
     * 设置画笔渲染参数
     *
     * @param g
     * @return
     */
    public static Graphics2D setup(Graphics g) {
        Graphics2D g2d = text(g);

        // 以下部分参数设置后会导致性能严重下降，谨慎使用！
        // 抗锯齿
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // 清晰文字
        g2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        // 清晰图像
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        // 自然阴影
        g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        // 双三次插值，图像边缘消除锯齿更加平滑
//        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
//        g2d.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
//        g2d.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
//        g2d.setRenderingHint(RenderingHints.KEY_DITHERING, RenderingHints.VALUE_DITHER_ENABLE);

        return g2d;
    }

    /**
     * 重置画笔不透明度
     *
     * @param g
     * @return
     */
    public static Graphics2D srcOver(Graphics g) {
        return srcOver(g, 1f);
    }

    /**
     * 设置画笔不透明度
     *
     * @param g
     * @return
     */
    public static Graphics2D srcOver(Graphics g, float alpha) {
        Graphics2D g2d = (Graphics2D) g;
        float opacity = Float.isNaN(alpha) ? 0 : MathUtil.clamp(alpha, 0, 1);
        g2d.setComposite(opacity == 1f && Boolean.TRUE.equals(g2d.getRenderingHint(TEXT_LAYER))
                ? TRANSLUCENT_OVER : AlphaComposite.SrcOver.derive(opacity));
        return g2d;
    }
}