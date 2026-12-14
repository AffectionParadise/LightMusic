package net.doge.infra.image;

import cn.hutool.core.img.ImgUtil;
import net.coobird.thumbnailator.Thumbnails;
import net.doge.infra.http.HttpRequest;
import net.doge.infra.http.RequestCancellation;
import net.doge.infra.log.LogUtil;
import net.doge.util.core.text.StringUtil;

import java.awt.image.BufferedImage;
import java.io.*;

// 图片文件、远程资源与编码转换。
public final class ImageFiles {
    /**
     * 从文件路径读取图片
     *
     * @param source 图片路径
     * @return
     */
    public static BufferedImage read(String source) {
        return source == null ? null : read(new File(source));
    }

    /**
     * 从 File 读取图片
     *
     * @param f 图片文件
     * @return
     */
    public static BufferedImage read(File f) {
        try {
            return read(new FileInputStream(f));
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
        try (DataInputStream input = new DataInputStream(new BufferedInputStream(in))) {
            // CDN 返回的内容可能与扩展名不同，先检查文件头。
            if (AnimatedWebp.matches(input)) return AnimatedWebp.firstFrame(input);
            return Thumbnails.of(input).scale(1).asBufferedImage();
        } catch (Exception e) {
            RequestCancellation.check();
            LogUtil.error(e);
            return null;
        }
    }

    /**
     * 兼容原有 WebP 入口，使用统一的图片格式检测。
     *
     * @param imgUrl 图片 url
     * @return
     */
    public static BufferedImage readWebp(String imgUrl) {
        return readFromUrl(imgUrl);
    }

    /**
     * 从 url 读取图片
     *
     * @param imgUrl 图片 url
     * @return
     */
    public static BufferedImage readFromUrl(String imgUrl) {
        RequestCancellation.check();
        BufferedImage image = read(getStream(imgUrl));
        RequestCancellation.check();
        return image;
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
            RequestCancellation.check();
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
}
