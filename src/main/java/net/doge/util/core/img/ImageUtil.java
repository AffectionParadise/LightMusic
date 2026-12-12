package net.doge.util.core.img;

import net.doge.infra.image.PaletteHelper;


import cn.hutool.core.img.ImgUtil;
import com.jhlabs.image.ShadowFilter;
import com.luciad.imageio.webp.WebPReadParam;
import net.coobird.thumbnailator.Thumbnails;
import net.doge.platform.Format;
import net.doge.util.core.StringUtil;
import net.doge.infra.http.HttpRequest;
import net.doge.infra.log.LogUtil;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.GraphicsUtil;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

/**
 * @author Doge
 * @description
 * @date 2020/12/9
 */
public class ImageUtil {
    // 阴影过滤器
    private static final ShadowFilter shadowFilter = new ShadowFilter();
    // 光辉阴影过滤器
    private static final ShadowFilter glowShadowFilter = new ShadowFilter();
    // 边框阴影过滤器
    private static final ShadowFilter borderShadowFilter = new ShadowFilter();
    // 阴影厚度
    private static final int SHADOW_RADIUS = 30;

    static {
        shadowFilter.setRadius(20f);
        shadowFilter.setDistance(0f);
        shadowFilter.setOpacity(0.65f);

        glowShadowFilter.setRadius(10f);
        glowShadowFilter.setDistance(0f);
        glowShadowFilter.setOpacity(1f);
        glowShadowFilter.setShadowOnly(true);

        borderShadowFilter.setDistance(5f);
        borderShadowFilter.setOpacity(0.65f);
    }

    /**
     * 从文件路径读取图片
     *
     * @param source 图片路径
     * @return
     */
    public static BufferedImage read(String source) {
        try {
            return Thumbnails.of(source).scale(1).asBufferedImage();
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
    }

    /**
     * 从 File 读取图片
     *
     * @param f 图片文件
     * @return
     */
    public static BufferedImage read(File f) {
        try {
            return Thumbnails.of(f).scale(1).asBufferedImage();
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
    }

    /**
     * 从流读取图片
     *
     * @param in 图片输入流
     * @return
     */
    public static BufferedImage read(InputStream in) {
        if (in == null) return null;
        try (InputStream _in = in) {
            return Thumbnails.of(_in).scale(1).asBufferedImage();
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
    }

    /**
     * 从 url 读取 Webp 图像
     *
     * @param imgUrl 图片 url
     * @return
     */
    public static BufferedImage readWebp(String imgUrl) {
        if (StringUtil.isEmpty(imgUrl)) return null;
        try (InputStream in = getStream(imgUrl)) {
            if (in == null) return null;
            // Obtain a WebP ImageReader instance
            ImageReader reader = ImageIO.getImageReadersByMIMEType("image/webp").next();
            // Configure decoding parameters
            WebPReadParam readParam = new WebPReadParam();
            readParam.setBypassFiltering(true);
            // Configure the input on the ImageReader
            // 读取网络流用 MemoryCacheImageInputStream
            reader.setInput(new MemoryCacheImageInputStream(in));
            // Decode the image
            return reader.read(0, readParam);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 从 url 读取图片
     *
     * @param imgUrl 图片 url
     * @return
     */
    public static BufferedImage readFromUrl(String imgUrl) {
        if (StringUtil.isEmpty(imgUrl)) return null;
        if (imgUrl.endsWith(Format.WEBP)) return readWebp(imgUrl);
        return read(getStream(imgUrl));
    }

    /**
     * 从 url 获取图片流
     *
     * @param imgUrl 图片 url
     * @return
     */
    private static InputStream getStream(String imgUrl) {
        if (StringUtil.isEmpty(imgUrl)) return null;
        try {
            return HttpRequest.get(imgUrl)
                    .timeout(20)
                    .executeAsStream();
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
    }

    /**
     * 导出为图片文件
     *
     * @param imgUrl 图像 url
     * @param dest   导出文件路径
     * @return
     */
    public static void toFile(String imgUrl, String dest) {
        toFile(imgUrl, new File(dest));
    }

    /**
     * 导出为图片文件
     *
     * @param imgUrl     图像 url
     * @param outputFile 导出文件
     * @return
     */
    public static void toFile(String imgUrl, File outputFile) {
        toFile(readFromUrl(imgUrl), outputFile);
    }

    /**
     * 导出为图片文件
     *
     * @param img  图像
     * @param dest 导出文件路径
     * @return
     */
    public static void toFile(BufferedImage img, String dest) {
        try {
            Thumbnails.of(img).scale(1).toFile(dest);
        } catch (Exception e) {
            LogUtil.error(e);
        }
    }

    /**
     * 导出为图片文件
     *
     * @param img        图像
     * @param outputFile 导出文件
     * @return
     */
    public static void toFile(BufferedImage img, File outputFile) {
        try {
            Thumbnails.of(img).scale(1).toFile(outputFile);
        } catch (Exception e) {
            LogUtil.error(e);
        }
    }

    /**
     * 将图片转为 bytes
     *
     * @param img 图片
     * @return
     */
    public static byte[] toBytes(BufferedImage img) {
        return ImgUtil.toBytes(img, ImgUtil.IMAGE_TYPE_PNG);
    }

    /**
     * 将 Base64 转为图片
     *
     * @param base64
     * @return
     */
    public static BufferedImage toImage(String base64) {
        try {
            return ImgUtil.toImage(base64);
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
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
        int[] pixels = new int[w * h];
        for (int idx = 0, i = x; i < h; i++)
            for (int j = y; j < w; j++)
                pixels[idx++] = img.getRGB(i, j);
        return pixels;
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
        int w = img.getWidth(null), h = img.getHeight(null);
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
        if (img == null) return null;
        int imageWidth = img.getWidth(), imageHeight = img.getHeight();
        if (imageWidth == canvasWidth && imageHeight == canvasHeight) return img;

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
        if (img == null) return null;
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
        if (img == null) return null;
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
        BufferedImage result = createTransparentImage(w, h);
        Graphics2D g2d = GraphicsUtil.setup(result.createGraphics());
        g2d.drawImage(img, radius, radius, w - 2 * radius, h - 2 * radius, null);
        g2d.dispose();
        borderShadowFilter.setRadius(radius);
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
