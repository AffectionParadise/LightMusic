package net.doge.infra.resources;

import com.github.weisj.jsvg.SVGDocument;
import com.github.weisj.jsvg.view.ViewBox;
import com.github.weisj.jsvg.parser.LoaderContext;
import com.github.weisj.jsvg.parser.resources.ResourcePolicy;
import com.github.weisj.jsvg.parser.SVGLoader;
import net.doge.infra.image.GraphicsUtil;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

/**
 * 生成资源包和运行时使用相同的 SVG 解析规则，图标不依赖外部文件或网络。
 */
public final class SvgIcon {
    private static final LoaderContext CONTEXT = LoaderContext.builder()
            .externalResourcePolicy(ResourcePolicy.DENY_ALL).build();
    private static final SVGLoader LOADER = new SVGLoader();

    private final SVGDocument document;

    public SvgIcon(String key, byte[] bytes) {
        synchronized (LOADER) {
            document = LOADER.load(new ByteArrayInputStream(bytes), null, CONTEXT);
        }
        if (document == null || document.size().width <= 0 || document.size().height <= 0)
            throw new IllegalArgumentException("无效的 SVG 图标 " + key);
    }

    // 在最终的像素尺寸渲染，避免对位图进行二次插值
    public BufferedImage render(int size, float dpiScale) {
        double w = document.size().width, h = document.size().height;
        double scale = size == 0 ? dpiScale : Math.round(size * dpiScale) / Math.max(w, h);
        int width = Math.max(1, (int) Math.round(w * scale));
        int height = Math.max(1, (int) Math.round(h * scale));
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D canvas = GraphicsUtil.setup(image.createGraphics());
        try {
            document.render((Component) null, canvas, new ViewBox(width, height));
        } finally {
            canvas.dispose();
        }
        return image;
    }
}
