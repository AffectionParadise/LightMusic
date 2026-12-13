package net.doge.platform.window;

import com.sun.jna.*;
import com.sun.jna.win32.StdCallLibrary;
import net.doge.infra.log.LogUtil;

import java.awt.*;

// 毛玻璃只负责背景合成，窗口轮廓和投影由主窗口独立管理。
public final class WindowsAcrylic {
    private static final int WCA_ACCENT_POLICY = 19;
    private static final int ACCENT_ENABLE_ACRYLICBLURBEHIND = 4;
    private static final int ACCENT_DISABLED = 0;

    private WindowsAcrylic() {
    }

    private interface User32 extends StdCallLibrary {
        User32 INSTANCE = Native.load("user32", User32.class);

        boolean SetWindowCompositionAttribute(Pointer window, Attribute data);
    }

    private interface Advapi32 extends StdCallLibrary {
        Advapi32 INSTANCE = Native.load("advapi32", Advapi32.class);

        int RegGetValueW(Pointer key, WString path, WString name, int flags, Pointer type, int[] value, int[] size);
    }

    @Structure.FieldOrder({"attribute", "data", "size"})
    public static final class Attribute extends Structure {
        public int attribute = WCA_ACCENT_POLICY;
        public Pointer data;
        public int size;
    }

    public static boolean available(Window window) {
        if (!Platform.isWindows() || GraphicsEnvironment.isHeadless()) return false;
        try {
            if (!window.getGraphicsConfiguration().getDevice().isWindowTranslucencySupported(
                    GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT)
                    || Boolean.TRUE.equals(Toolkit.getDefaultToolkit().getDesktopProperty("win.highContrast.on")))
                return false;
            // 旧 JRE 上的 os.version 不含构建号。Windows 10 1803 起提供亚克力策略。
            try (Memory version = new Memory(276)) {
                version.setInt(0, (int) version.size());
                if (Ntdll.INSTANCE.RtlGetVersion(version) != 0 || version.getInt(12) < 17134)
                    return false;
            }
            int[] enabled = {1};
            int status = Advapi32.INSTANCE.RegGetValueW(Pointer.createConstant((long) 0x80000001),
                    new WString("Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize"),
                    new WString("EnableTransparency"), 16, null, enabled, new int[]{4});
            return status == 2 || status == 0 && enabled[0] != 0;
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    private interface Ntdll extends StdCallLibrary {
        Ntdll INSTANCE = Native.load("ntdll", Ntdll.class);

        int RtlGetVersion(Pointer version);
    }

    public static boolean apply(Window window, boolean enabled) {
        if (!Platform.isWindows() || !window.isDisplayable()) return false;
        try (Memory policy = new Memory(16)) {
            policy.clear();
            policy.setInt(0, enabled ? ACCENT_ENABLE_ACRYLICBLURBEHIND : ACCENT_DISABLED);
            // 非零的极低 ABGR 透明度保持亚克力模糊，避免按底色强制混色。
            if (enabled) policy.setInt(8, 0x01000000);
            Attribute attribute = new Attribute();
            attribute.data = policy;
            attribute.size = (int) policy.size();
            return User32.INSTANCE.SetWindowCompositionAttribute(Native.getWindowPointer(window), attribute);
        } catch (RuntimeException | LinkageError failure) {
            LogUtil.error("设置 Windows 系统毛玻璃失败", failure);
            return false;
        }
    }
}
