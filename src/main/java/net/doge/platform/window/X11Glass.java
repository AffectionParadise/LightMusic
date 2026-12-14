package net.doge.platform.window;

import com.sun.jna.*;
import net.doge.infra.image.ScaleUtil;
import com.sun.jna.ptr.IntByReference;

import java.awt.*;
import java.util.Arrays;

// 仅供 XToolkit 使用。XWayland 和原生 X11 使用相同的窗口属性。
final class X11Glass {
    private static final String BLUR = "_KDE_NET_WM_BLUR_BEHIND_REGION";
    private static final NativeLong CARDINAL = new NativeLong(6);

    private X11Glass() {
    }

    enum Request {COMPOSITOR, BLUR_SUPPORT, INSTALL, REMOVE}

    private interface Xlib extends Library {
        Xlib INSTANCE = Native.load("X11", Xlib.class);

        Pointer XOpenDisplay(String name);

        int XCloseDisplay(Pointer display);

        int XDefaultScreen(Pointer display);

        NativeLong XDefaultRootWindow(Pointer display);

        NativeLong XInternAtom(Pointer display, String name, int onlyIfExists);

        NativeLong XGetSelectionOwner(Pointer display, NativeLong selection);

        Pointer XListProperties(Pointer display, NativeLong window, IntByReference count);

        int XFree(Pointer data);

        int XChangeProperty(Pointer display, NativeLong window, NativeLong property, NativeLong type,
                            int format, int mode, Pointer data, int count);

        int XDeleteProperty(Pointer display, NativeLong window, NativeLong property);
    }

    // 探测、安装和删除时才打开连接。未启用合成时也要允许删除旧属性。
    static boolean probe(Request request) {
        return request(request, null, 0, 0);
    }

    static boolean apply(Window window, boolean enable, int inset, int radius) {
        return request(enable ? Request.INSTALL : Request.REMOVE, window, inset, radius);
    }

    private static boolean request(Request request, Window window, int inset, int radius) {
        Xlib x = Xlib.INSTANCE;
        Pointer display = x.XOpenDisplay(null);
        if (display == null) return false;
        try {
            if (request != Request.REMOVE) {
                NativeLong selection = x.XInternAtom(display, "_NET_WM_CM_S" + x.XDefaultScreen(display), 1);
                if (selection.longValue() == 0 || x.XGetSelectionOwner(display, selection).longValue() == 0)
                    return false;
                if (request == Request.COMPOSITOR) return true;
            }
            NativeLong property = x.XInternAtom(display, BLUR, 1);
            if (property.longValue() == 0) return false;
            if (request != Request.REMOVE && !advertised(x, display, property)) return false;
            if (request == Request.BLUR_SUPPORT) return true;
            NativeLong handle = new NativeLong(Native.getWindowID(window));
            if (handle.longValue() == 0) return false;
            if (request == Request.REMOVE) return x.XDeleteProperty(display, handle, property) != 0;

            double scale = ScaleUtil.deviceScale(window);
            int[] data = region((int) Math.round(window.getWidth() * scale), (int) Math.round(window.getHeight() * scale),
                    (int) Math.round(inset * scale), (int) Math.round(radius * scale));
            if (data.length == 0) return false;
            // 属性格式为 32 位，但 Xlib 要求传入本机 long 数组。
            try (Memory values = new Memory((long) data.length * NativeLong.SIZE)) {
                for (int i = 0; i < data.length; i++)
                    values.setNativeLong((long) i * NativeLong.SIZE, new NativeLong(data[i]));
                return x.XChangeProperty(display, handle, property, CARDINAL, 32, 0, values, data.length) != 0;
            }
        } finally {
            x.XCloseDisplay(display);
        }
    }

    // 仅有同名原子不能说明合成器启用了模糊，必须检查根窗口声明。
    private static boolean advertised(Xlib x, Pointer display, NativeLong property) {
        IntByReference count = new IntByReference();
        Pointer list = x.XListProperties(display, x.XDefaultRootWindow(display), count);
        if (list == null) return false;
        try {
            for (int i = 0; i < count.getValue(); i++)
                if (property.equals(list.getNativeLong((long) i * NativeLong.SIZE))) return true;
            return false;
        } finally {
            x.XFree(list);
        }
    }

    // 合成器接收一组物理像素矩形。圆角逐行收窄，透明留白和投影不参与模糊。
    static int[] region(int width, int height, int inset, int radius) {
        int w = width - 2 * inset, h = height - 2 * inset;
        if (w <= 0 || h <= 0) return new int[0];
        int r = Math.min(radius, Math.min(w, h) / 2);
        int[] values = new int[4 * (2 * r + 1)];
        int count = 0;
        for (int y = 0; y < h; ) {
            int row = Math.min(y, h - 1 - y);
            int rows = row >= r ? h - 2 * r : 1;
            double dy = r - row - .5;
            int cut = row >= r ? 0 : (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            if (count > 0 && values[count - 4] == inset + cut) values[count - 1] += rows;
            else {
                values[count++] = inset + cut;
                values[count++] = inset + y;
                values[count++] = w - 2 * cut;
                values[count++] = rows;
            }
            y += rows;
        }
        return Arrays.copyOf(values, count);
    }
}
