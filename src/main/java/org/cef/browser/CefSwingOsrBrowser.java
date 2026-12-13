package org.cef.browser;

import net.doge.ui.widget.panel.CustomPanel;
import org.cef.CefBrowserSettings;
import org.cef.CefClient;
import org.cef.handler.CefRenderHandler;
import org.cef.handler.CefRenderHandlerAdapter;
import org.cef.handler.CefScreenInfo;

import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.image.BufferedImage;
import javax.swing.SwingUtilities;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * 在 Swing 中合成 CEF 的离屏图像，保留浏览器画面的 Alpha 通道
 */
public final class CefSwingOsrBrowser extends CefBrowser_N {
    private final OsrFrameBuffer frames = new OsrFrameBuffer();
    private volatile Rectangle viewport = new Rectangle(1, 1);
    private volatile double scale = 1;

    // 用 Swing 面板显示最近一帧透明位图
    private final CustomPanel view = new CustomPanel(null) {
        // 将离屏位图缩放至组件尺寸并应用组件透明度
        @Override
        public void paintComponent(Graphics graphics) {
            BufferedImage image = frames.present();
            if (image == null || getExtendedOpacity() <= 0) return;
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                if (getExtendedOpacity() < 1f) g.setComposite(AlphaComposite.SrcOver.derive(getExtendedOpacity()));
                if (image.getWidth() != getWidth() || image.getHeight() != getHeight())
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(image, 0, 0, getWidth(), getHeight(), null);
            } finally {
                g.dispose();
            }
        }
    };

    // 接收 CEF 的视口查询和离屏绘制回调
    private final CefRenderHandler renderer = new CefRenderHandlerAdapter() {
        // 返回以 Swing 逻辑像素表示的浏览器视口
        @Override
        public Rectangle getViewRect(CefBrowser browser) {
            return viewport;
        }

        // 将屏幕信息查询委托给浏览器的原生回调实现
        @Override
        public boolean getScreenInfo(CefBrowser browser, CefScreenInfo info) {
            return CefSwingOsrBrowser.this.getScreenInfo(browser, info);
        }

        // 保留浏览器像素及其透明度，并请求 Swing 重绘
        @Override
        public void onPaint(CefBrowser browser, boolean popup, Rectangle[] dirtyRects,
                            ByteBuffer buffer, int width, int height) {
            if (popup || width <= 0 || height <= 0 || isClosed()) return;
            Rectangle changed = frames.submit(buffer, width, height, dirtyRects);
            if (changed == null) return;
            Rectangle bounds = viewport;
            double sx = (double) bounds.width / width, sy = (double) bounds.height / height;
            view.repaint((int) (changed.x * sx) - 1, (int) (changed.y * sy) - 1,
                    (int) Math.ceil(changed.width * sx) + 3, (int) Math.ceil(changed.height * sy) + 3);
        }

        // 为 JCEF 的追加帧监听器接口保留空实现，绘制直接交给 Swing
        @Override
        public void addOnPaintListener(Consumer<CefPaintEvent> listener) {
        }

        // 为 JCEF 的替换帧监听器接口保留空实现
        @Override
        public void setOnPaintListener(Consumer<CefPaintEvent> listener) {
        }

        // 为 JCEF 的移除帧监听器接口保留空实现
        @Override
        public void removeOnPaintListener(Consumer<CefPaintEvent> listener) {
        }
    };

    // 使用指定地址和设置初始化主浏览器实例
    public CefSwingOsrBrowser(CefClient client, String url, CefBrowserSettings settings) {
        this(client, url, null, null, null, settings);
    }

    // 初始化离屏浏览器并监听 Swing 组件的尺寸与显示器配置
    private CefSwingOsrBrowser(CefClient client, String url, CefRequestContext context,
                               CefBrowser_N parent, Point inspectAt, CefBrowserSettings settings) {
        super(client, url, context, parent, inspectAt, settings);
        view.addComponentListener(new ComponentAdapter() {
            // 组件调整尺寸时同步 CEF 的渲染视口
            @Override
            public void componentResized(ComponentEvent e) {
                updateViewport();
            }
        });
        view.addPropertyChangeListener("graphicsConfiguration", e -> updateViewport());
    }

    // 应用当前视口尺寸后立即创建主浏览器或开发者工具画布
    @Override
    public void createImmediately() {
        updateViewport();
        if (getParentBrowser() == null)
            createBrowser(getClient(), 0, getUrl(), true, true, null, getRequestContext());
        else
            createDevTools(getParentBrowser(), getClient(), 0, true, true, null, getInspectAt());
    }

    // 保持布局尺寸，以有限的超采样提高小窗口上的文字和线条清晰度
    private void updateViewport() {
        GraphicsConfiguration configuration = view.getGraphicsConfiguration();
        double screenScale = configuration == null ? 1 : configuration.getDefaultTransform().getScaleX();
        Rectangle bounds = new Rectangle(Math.max(1, view.getWidth()), Math.max(1, view.getHeight()));
        // 按显示器的实际像素比渲染，避免先超采样再逐帧缩小。
        double renderScale = Math.max(1, screenScale);
        if (viewport.equals(bounds) && scale == renderScale) return;
        scale = renderScale;
        viewport = bounds;
        wasResized(bounds.width, bounds.height);
    }

    // 提供可嵌入歌词界面的 Swing 组件
    @Override
    public Component getUIComponent() {
        return view;
    }

    // 提供用于接收 CEF 离屏绘制事件的处理器
    @Override
    public CefRenderHandler getRenderHandler() {
        return renderer;
    }

    // 歌词画布只负责绘制，避免 JCEF 在焦点回调中再次请求焦点
    @Override
    public void setFocus(boolean enable) {
        if (!enable) super.setFocus(false);
    }

    // JCEF 的原生代码直接在浏览器对象上查找此回调
    public boolean getScreenInfo(CefBrowser browser, CefScreenInfo info) {
        Rectangle bounds = viewport;
        info.Set(scale, 32, 8, false, bounds, bounds);
        return true;
    }

    // 创建与父浏览器关联的离屏开发者工具实例
    @Override
    protected CefBrowser_N createDevToolsBrowser(CefClient client, String url,
                                                 CefRequestContext context, CefBrowser_N parent, Point inspectAt) {
        return new CefSwingOsrBrowser(client, url, context, parent, inspectAt, null);
    }

    // 按原始渲染尺寸或逻辑视口尺寸复制当前帧作为截图
    @Override
    public CompletableFuture<BufferedImage> createScreenshot(boolean nativeResolution) {
        CompletableFuture<BufferedImage> result = new CompletableFuture<>();
        Runnable capture = () -> {
            try {
                BufferedImage image = frames.present();
                if (image == null) {
                    result.complete(null);
                    return;
                }
                Rectangle bounds = viewport;
                int width = nativeResolution ? image.getWidth() : bounds.width;
                int height = nativeResolution ? image.getHeight() : bounds.height;
                BufferedImage snapshot = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D g = snapshot.createGraphics();
                try {
                    g.drawImage(image, 0, 0, width, height, null);
                } finally {
                    g.dispose();
                }
                result.complete(snapshot);
            } catch (RuntimeException ex) {
                result.completeExceptionally(ex);
            }
        };
        if (SwingUtilities.isEventDispatchThread()) capture.run();
        else SwingUtilities.invokeLater(capture);
        return result;
    }
}
