package net.doge.infra.image;


import com.jhlabs.image.ShadowFilter;
import net.coobird.thumbnailator.Thumbnails;
import net.doge.infra.log.LogUtil;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * @author Doge
 * @description
 * @date 2020/12/9
 */
public class ImageUtil {
    // 阴影过滤器
    private static final int SHADOW_RADIUS = 30;

    // 滤镜包含可变的颜色、半径等状态，每次绘制使用独立实例。
    private static ShadowFilter shadowFilter(float radius, float distance, float opacity) {
        ShadowFilter filter = new ShadowFilter();
        filter.setRadius(radius);
        filter.setDistance(distance);
        filter.setOpacity(opacity);
        return filter;
    }

    /**
     * 将图片转为一维像素数组
     *
     * @param img
     * @param x
     * @param y
     * @param w
     * @param h
     * @return
     */
    public static int[] toPixels(BufferedImage img, int x, int y, int w, int h) {
        if (w == 0 || h == 0) return new int[0];
        return img.getRGB(x, y, w, h, null, 0, w);
    }

    /**
     * 创建指定宽高的透明图片
     *
     * @param w
     * @param h
     * @return
     */
    public static BufferedImage createTransparentImage(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    /**
     * 创建指定宽高的不透明图片
     *
     * @param w
     * @param h
     * @return
     */
    public static BufferedImage createOpaqueImage(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
    }

    /**
     * 移除图片的透明通道
     *
     * @param img
     * @return
     */
    public static BufferedImage removeAlphaChannel(BufferedImage img) {
        if (img == null) return null;
        // 没有透明通道直接返回
        if (!img.getColorModel().hasAlpha()) return img;
        int w = img.getWidth(), h = img.getHeight();
        BufferedImage result = createOpaqueImage(w, h);
        Graphics2D g2d = GraphicsUtil.setup(result.createGraphics());
        g2d.drawImage(img, 0, 0, null);
        g2d.dispose();
        return result;
    }

    /**
     * 给图像着色，保留透明部分
     *
     * @param img
     * @return
     */
    public static BufferedImage dye(Image img, Color color) {
        if (img == null || color == null) return null;
        int w = img.getWidth(null), h = img.getHeight(null);
        if (w <= 0 || h <= 0) return null;
        BufferedImage result = createTransparentImage(w, h);
        Graphics2D g2d = GraphicsUtil.setup(result.createGraphics());
        g2d.drawImage(img, 0, 0, null);
        g2d.setComposite(AlphaComposite.SrcAtop);
        g2d.setColor(color);
        g2d.fillRect(0, 0, w, h);
        g2d.dispose();
        return result;
    }

    /**
     * 返回纯色指定宽高的矩形图片
     *
     * @param w
     * @param h
     * @param color
     * @return
     */
    public static BufferedImage dyeRect(int w, int h, Color color) {
        if (color == null) return null;
        BufferedImage img = createTransparentImage(w, h);
        Graphics2D g2d = GraphicsUtil.setup(img.createGraphics());
        g2d.setColor(color);
        g2d.fillRect(0, 0, w, h);
        g2d.dispose();
        return img;
    }

    /**
     * 为图像设置圆角边框，保留透明度
     *
     * @param img
     * @param arc
     * @return
     */
    public static BufferedImage radius(BufferedImage img, double arc) {
        if (img == null) return null;
        return radius(img, (int) (img.getWidth() * arc));
    }

    /**
     * 为图像设置圆角边框，保留透明度
     *
     * @param img
     * @param radius
     * @return
     */
    public static BufferedImage radius(BufferedImage img, int radius) {
        if (img == null) return null;
        int w = img.getWidth(), h = img.getHeight();
        BufferedImage result = createTransparentImage(w, h);
        Graphics2D g2d = GraphicsUtil.setup(result.createGraphics());
        g2d.fillRoundRect(0, 0, w, h, radius, radius);
        g2d.setComposite(AlphaComposite.SrcIn);
        g2d.drawImage(img, 0, 0, null);
        g2d.dispose();
        return result;
    }

    /**
     * 改变图像质量
     *
     * @param img
     * @param q
     * @return
     */
    public static BufferedImage quality(BufferedImage img, double q) {
        if (img == null) return null;
        try {
            return Thumbnails.of(img).scale(1).outputQuality(q).asBufferedImage();
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
    }

    /**
     * 等比例设置图片宽度，返回新的 BufferedImage
     *
     * @param img
     * @param width
     * @return
     */
    public static BufferedImage width(BufferedImage img, int width) {
        if (img == null) return null;
        try {
            return Thumbnails.of(img).width(width).asBufferedImage();
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
    }

    /**
     * 等比例设置图片高度，返回新的 BufferedImage
     *
     * @param img
     * @param height
     * @return
     */
    public static BufferedImage height(BufferedImage img, int height) {
        if (img == null) return null;
        try {
            return Thumbnails.of(img).height(height).asBufferedImage();
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
    }

    /**
     * 设置图片宽度和高度，返回新的 BufferedImage
     *
     * @param img
     * @param width
     * @param height
     * @return
     */
    public static BufferedImage forceSize(BufferedImage img, int width, int height) {
        if (img == null) return null;
        try {
            return Thumbnails.of(img).forceSize(width, height).asBufferedImage();
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
    }

    /**
     * 将宽高不相等的图片剪成正方形，保留中间部分
     *
     * @param img
     * @return
     */
    public static BufferedImage cropCenterSquare(BufferedImage img) {
        if (img == null) return null;
        int w = img.getWidth(), h = img.getHeight();
        if (w < h) return cut(img, 0, (h - w) / 2, w, w);
        else if (w > h) return cut(img, (w - h) / 2, 0, h, h);
        return img;
    }

    /**
     * 等比例缩放图片以覆盖目标画框，再按画框大小裁剪图片的中心区域
     *
     * @param img
     * @param canvasWidth
     * @param canvasHeight
     * @return
     */
    public static BufferedImage coverCenter(BufferedImage img, int canvasWidth, int canvasHeight) {
        if (img == null || canvasWidth <= 0 || canvasHeight <= 0) return null;
        int imageWidth = img.getWidth(), imageHeight = img.getHeight();
        if (imageWidth == canvasWidth && imageHeight == canvasHeight) return img;
        if (imageWidth > canvasWidth * 2L && imageHeight > canvasHeight * 2L)
            return ImageSampling.cover(img, canvasWidth, canvasHeight);

        double scale = Math.max((double) canvasWidth / imageWidth, (double) canvasHeight / imageHeight);
        double x = (canvasWidth - imageWidth * scale) / 2;
        double y = (canvasHeight - imageHeight * scale) / 2;
        AffineTransform transform = AffineTransform.getTranslateInstance(x, y);
        transform.scale(scale, scale);

        BufferedImage result = img.getColorModel().hasAlpha()
                ? createTransparentImage(canvasWidth, canvasHeight) : createOpaqueImage(canvasWidth, canvasHeight);
        Graphics2D g2d = GraphicsUtil.setup(result.createGraphics());
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2d.drawImage(img, transform, null);
        g2d.dispose();
        return result;
    }

    /**
     * 裁剪图片
     *
     * @param img
     * @param x   左上角 x
     * @param y   左上角 y
     * @param w   宽
     * @param h   高
     * @return
     */
    public static BufferedImage cut(BufferedImage img, int x, int y, int w, int h) {
        if (img == null) return null;
        return img.getSubimage(x, y, w, h);
//        try {
//            return Thumbnails.of(img).scale(1).sourceRegion(x, y, w, h).asBufferedImage();
//        } catch (Exception e) {
//            LogUtil.error(e);
//            return null;
//        }
    }

    /**
     * 改变图像缩放比例
     *
     * @param img
     * @param scale
     * @return
     */
    public static BufferedImage scale(BufferedImage img, double scale) {
        if (img == null) return null;
        try {
            return Thumbnails.of(img).scale(scale).asBufferedImage();
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
    }

    /**
     * 旋转图像
     *
     * @param img
     * @param angle
     * @return
     */
    public static BufferedImage rotate(BufferedImage img, double angle) {
        if (img == null) return null;
        try {
            return Thumbnails.of(img).scale(1).rotate(angle).asBufferedImage();
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
    }

    /**
     * 为图片添加光辉效果
     *
     * @param img
     * @return
     */
    public static BufferedImage glowShadow(BufferedImage img, Color color) {
        if (img == null || color == null) return null;
        ShadowFilter glowShadowFilter = shadowFilter(10, 0, 1);
        glowShadowFilter.setShadowOnly(true);
        glowShadowFilter.setShadowColor(color.getRGB());
        return glowShadowFilter.filter(img, null);
    }

    /**
     * 为图片添加阴影，指定颜色
     *
     * @param img
     * @param color
     * @return
     */
    public static BufferedImage shadow(BufferedImage img, Color color) {
        if (img == null || color == null) return null;
        ShadowFilter shadowFilter = shadowFilter(20, 0, 0.65f);
        shadowFilter.setShadowColor(color.getRGB());
        return shadowFilter.filter(img, null);
    }

    /**
     * 为图片添加边框阴影
     *
     * @param img
     * @return
     */
    public static BufferedImage borderShadow(BufferedImage img) {
        return borderShadow(img, SHADOW_RADIUS);
    }

    /**
     * 为图片添加边框阴影
     *
     * @param img
     * @return
     */
    public static BufferedImage borderShadow(BufferedImage img, int radius) {
        if (img == null) return null;
        int w = img.getWidth(), h = img.getHeight();
        radius = Math.min(radius, (Math.min(w, h) - 1) / 2);
        if (radius <= 0) return img;
        return outerShadow(ImageSampling.resize(img, w - 2 * radius, h - 2 * radius), radius);
    }

    // 给已按实体尺寸取样的图片向外扩展阴影，保持内容像素一一对应。
    public static BufferedImage outerShadow(BufferedImage img, int radius) {
        if (img == null || radius <= 0) return img;
        BufferedImage result = createTransparentImage(img.getWidth() + 2 * radius, img.getHeight() + 2 * radius);
        Graphics2D g2d = result.createGraphics();
        try {
            g2d.drawImage(img, radius, radius, null);
        } finally {
            g2d.dispose();
        }
        ShadowFilter borderShadowFilter = shadowFilter(radius, 5, 0.65f);
        return borderShadowFilter.filter(result, null);
    }

    /**
     * 获取图片主要颜色
     *
     * @param img
     * @return
     */
    public static Color getDominantColor(BufferedImage img) {
        return getDominantColor(img, false);
    }

    /**
     * 获取图片主要颜色，并调节明暗
     *
     * @param img
     * @return
     */
    public static Color getDominantColorLuminanceSuitable(BufferedImage img) {
        return getDominantColor(img, true);
    }

    /**
     * 获取图片主要颜色，可调节明暗
     *
     * @param img
     * @return
     */
    public static Color getDominantColor(BufferedImage img, boolean luminanceSuitable) {
        Color color = PaletteHelper.extractPalette(img).get(0);
        return luminanceSuitable ? ColorUtil.luminanceSuitable(color) : color;
    }
}
