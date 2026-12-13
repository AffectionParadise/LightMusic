package net.doge.platform.window;

import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.win32.StdCallLibrary;

import java.awt.*;

// 无边框窗口仍可由 Windows 11 的桌面合成器绘制抗锯齿圆角和窗口外投影。
public final class WindowsFrame {
    private static final int DWMWA_NCRENDERING_POLICY = 2;
    private static final int DWMNCRP_USEWINDOWSTYLE = 0, DWMNCRP_DISABLED = 1, DWMNCRP_ENABLED = 2;
    private static final int DWMWA_WINDOW_CORNER_PREFERENCE = 33;
    private static final int DWMWA_BORDER_COLOR = 34;
    private static final int DWMWCP_DONOTROUND = 1, DWMWCP_ROUND = 2, DWMWCP_ROUNDSMALL = 3;
    private static final int DWMWA_COLOR_NONE = 0xFFFFFFFE;

    private WindowsFrame() {
    }

    private interface DwmApi extends StdCallLibrary {
        DwmApi INSTANCE = Native.load("dwmapi", DwmApi.class);

        int DwmSetWindowAttribute(Pointer window, int attribute, int[] value, int size);

        int DwmExtendFrameIntoClientArea(Pointer window, int[] margins);
    }

    public static boolean applyOutline(Frame frame, boolean maximized) {
        return applyOutline(frame, maximized, true, false);
    }

    public static boolean applyOutline(Frame frame, boolean maximized, boolean shadow, boolean small) {
        if (!Platform.isWindows() || !frame.isDisplayable() || !frame.isUndecorated()) return false;
        try {
            Pointer handle = Native.getWindowPointer(frame);
            int preference = maximized ? DWMWCP_DONOTROUND : small ? DWMWCP_ROUNDSMALL : DWMWCP_ROUND;
            if (DwmApi.INSTANCE.DwmSetWindowAttribute(handle, DWMWA_WINDOW_CORNER_PREFERENCE,
                    new int[]{preference}, Integer.BYTES) != 0) return false;
            DwmApi.INSTANCE.DwmSetWindowAttribute(handle, DWMWA_NCRENDERING_POLICY,
                    new int[]{shadow ? DWMNCRP_USEWINDOWSTYLE : DWMNCRP_DISABLED}, Integer.BYTES);
            // 去掉系统额外描绘的一像素边线，保留窗口外部的渐变阴影。
            DwmApi.INSTANCE.DwmSetWindowAttribute(handle, DWMWA_BORDER_COLOR,
                    new int[]{DWMWA_COLOR_NONE}, Integer.BYTES);
            return true;
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    // 较早的 DWM 可借用一像素的非客户区投影。AWT 设置窗口区域会重置投影，需在其后调用。
    public static void applyLegacyShadow(Frame frame, boolean maximized) {
        if (!Platform.isWindows() || !frame.isDisplayable() || !frame.isUndecorated()) return;
        try {
            Pointer handle = Native.getWindowPointer(frame);
            int policy = maximized ? DWMNCRP_USEWINDOWSTYLE : DWMNCRP_ENABLED;
            if (DwmApi.INSTANCE.DwmSetWindowAttribute(handle, DWMWA_NCRENDERING_POLICY,
                    new int[]{policy}, Integer.BYTES) != 0) return;
            int inset = maximized ? 0 : 1;
            DwmApi.INSTANCE.DwmExtendFrameIntoClientArea(handle, new int[]{inset, inset, inset, inset});
        } catch (RuntimeException | LinkageError unavailable) {
            // 桌面合成不可用时仍保留 AWT 圆角。
        }
    }
}
