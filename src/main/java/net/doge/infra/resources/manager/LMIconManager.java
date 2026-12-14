package net.doge.infra.resources.manager;

import com.alibaba.fastjson2.JSONObject;
import net.doge.infra.image.ImageFiles;
import net.doge.infra.image.ImageUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.infra.resources.LMDataConstants;
import net.doge.infra.resources.LMDataUtil;
import net.doge.infra.resources.SvgIcon;
import net.doge.util.core.collection.MapUtil;
import net.doge.util.core.crypto.CryptoUtil;

import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 从内置 icon.lmd 加载 SVG，按目标尺寸缓存未着色的底图。
 */
public class LMIconManager {
    private static final JSONObject ICON_DATA = LMDataUtil.readResource(LMDataConstants.ICON_DATA_FILE_NAME);
    private static final Map<String, BufferedImage> IMAGES = new ConcurrentHashMap<>();

    // 限制动画和多显示器产生的临时像素尺寸，保留常用逻辑尺寸的原图。
    private static final Map<String, BufferedImage> RASTERS = Collections.synchronizedMap(MapUtil.lruCache(640));

    public static BufferedImage getImage(String key) {
        return getImage(key, 0);
    }

    // 指定最长边的逻辑尺寸，保持素材宽高比并只应用一次 DPI 缩放
    public static BufferedImage getImage(String key, int size) {
        if (size < 0) throw new IllegalArgumentException("无效的图标尺寸 " + size);
        return IMAGES.computeIfAbsent(key + ":" + size, ignored -> render(key, size));
    }

    // 由调用方传入最终像素尺寸，避免再次应用界面缩放。
    public static BufferedImage raster(String key, int pixels) {
        if (pixels <= 0) throw new IllegalArgumentException("无效的图标像素尺寸 " + pixels);
        return RASTERS.computeIfAbsent(key + ":" + pixels, ignored ->
                new SvgIcon(key, CryptoUtil.base64Decode(getBase64(key))).render(pixels, 1));
    }

    private static BufferedImage render(String key, int size) {
        String data = getBase64(key);
        if (key.startsWith("payment.")) {
            BufferedImage code = ImageFiles.toImage(data);
            double scale = size == 0 ? ScaleUtil.SCALE : (double) ScaleUtil.scale(size) / Math.max(code.getWidth(), code.getHeight());
            return scale == 1 ? code : ImageUtil.scale(code, scale);
        }
        return new SvgIcon(key, CryptoUtil.base64Decode(data)).render(size, ScaleUtil.SCALE);
    }

    // 保留资源原始字节的 Base64，供启动时校验收款码
    public static String getBase64(String key) {
        String data = ICON_DATA.getString(key);
        if (data == null) throw new IllegalArgumentException("icon.lmd 中没有资源 " + key);
        return data;
    }
}
