package net.doge.platform.window;

import com.sun.jna.Platform;

import java.awt.*;

// 原生库按平台延迟加载。无图形桌面、权限受限或缺少依赖时继续使用普通背景。
public final class WindowEffects {
    private WindowEffects() {
    }

    public static boolean mac() {
        return Platform.isMac();
    }

    public static boolean linux() {
        return Platform.isLinux();
    }

    private static boolean x11() {
        return linux() && "sun.awt.X11.XToolkit".equals(Toolkit.getDefaultToolkit().getClass().getName());
    }

    // X11 必须先确认有合成器，否则透明边缘可能显示成黑色。
    public static boolean supportsEdges(Window window) {
        if (GraphicsEnvironment.isHeadless() || (!mac() && !linux())) return false;
        try {
            if (!window.getGraphicsConfiguration().getDevice().isWindowTranslucencySupported(
                    GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT)) return false;
            if (mac()) return true;
            if (x11()) return X11Glass.probe(X11Glass.Request.COMPOSITOR);
            return Toolkit.getDefaultToolkit().getClass().getName().endsWith(".WLToolkit");
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    public static boolean glassAvailable(Window window) {
        if (GraphicsEnvironment.isHeadless()) return false;
        try {
            if (Platform.isWindows()) return WindowsAcrylic.available(window);
            if (window.isOpaque() || !window.isDisplayable()) return false;
            if (mac()) return MacGlass.available(window);
            return x11() && X11Glass.probe(X11Glass.Request.BLUR_SUPPORT);
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    // X11 写入属性时会在同一连接中检查合成器和模糊声明，无需预先打开第二条连接。
    public static boolean canRequestGlass(Window window) {
        if (linux()) return window.isDisplayable() && !window.isOpaque() && x11();
        return glassAvailable(window);
    }

    public static boolean applyGlass(Window window, boolean enable, int inset, int radius) {
        if (!window.isDisplayable()) return false;
        try {
            if (Platform.isWindows()) return WindowsAcrylic.apply(window, enable);
            if (mac()) return MacGlass.apply(window, enable, radius);
            return x11() && X11Glass.apply(window, enable, inset, radius);
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }
}
