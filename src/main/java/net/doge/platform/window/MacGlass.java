package net.doge.platform.window;

import com.sun.jna.Function;
import com.sun.jna.Native;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;

import java.awt.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static net.doge.platform.window.MacWindow.*;

// 将系统材质放在 AWT 视图下方，保留原有 contentView、焦点链和鼠标事件。
final class MacGlass {
    private static final NativeLibrary OBJC = NativeLibrary.getInstance("objc");
    private static final Function GET = OBJC.getFunction("objc_getAssociatedObject");
    private static final Function SET = OBJC.getFunction("objc_setAssociatedObject");
    private static final Pointer KEY = selector("lightMusicWindowMaterial");
    private static final long BELOW = -1, WIDTH_HEIGHT_SIZABLE = 2 | 16;
    private static final long BEHIND_WINDOW = 0, ACTIVE = 1, TITLEBAR = 3;

    private MacGlass() {
    }

    static boolean available(Window frame) {
        if (Native.POINTER_SIZE != Long.BYTES) return false;
        AtomicBoolean supported = new AtomicBoolean();
        use(getPlatformWindow(frame), window -> {
            Pointer workspace = get(type("NSWorkspace"), "sharedWorkspace");
            supported.set(type("NSVisualEffectView") != null && workspace != null
                    && flag(workspace, "respondsToSelector:", selector("accessibilityDisplayShouldReduceTransparency"))
                    && flag(workspace, "respondsToSelector:", selector("accessibilityDisplayShouldIncreaseContrast"))
                    && !flag(workspace, "accessibilityDisplayShouldReduceTransparency")
                    && !flag(workspace, "accessibilityDisplayShouldIncreaseContrast")
                    && get(get(window, "contentView"), "superview") != null);
        });
        return supported.get();
    }

    static boolean apply(Window frame, boolean enable, int radius) {
        AtomicBoolean applied = new AtomicBoolean();
        use(getPlatformWindow(frame), window -> {
            Pointer view = GET.invokePointer(new Object[]{window, KEY});
            if (!enable) {
                if (view != null) {
                    send(view, "removeFromSuperview");
                    SET.invokeVoid(new Object[]{window, KEY, null, 0L});
                }
                applied.set(true);
            } else {
                Pointer content = get(window, "contentView");
                Pointer parent = get(content, "superview");
                if (parent == null) return;
                if (view == null) view = create(window, parent, content);
                if (view == null) return;
                Pointer layer = get(view, "layer");
                send(layer, "setCornerRadius:", (double) radius);
                send(layer, "setMasksToBounds:", (byte) 1);
                applied.set(true);
            }
            send(window, "invalidateShadow");
        });
        return applied.get();
    }

    private static Pointer create(Pointer window, Pointer parent, Pointer content) {
        Pointer view = get(type("NSVisualEffectView"), "new");
        if (view == null) return null;
        boolean installed = false;
        try {
            // 通过 NSValue 传递 NSRect，避免 Intel 和 Apple Silicon 的结构体返回约定差异。
            Pointer key = get(type("NSString"), "stringWithUTF8String:", "frame");
            send(view, "setValue:forKey:", get(content, "valueForKey:", key), key);
            send(view, "setAutoresizingMask:", WIDTH_HEIGHT_SIZABLE);
            send(view, "setBlendingMode:", BEHIND_WINDOW);
            send(view, "setMaterial:", TITLEBAR);
            send(view, "setState:", ACTIVE);
            send(view, "setWantsLayer:", (byte) 1);
            send(parent, "addSubview:positioned:relativeTo:", view, BELOW, content);
            if (!parent.equals(get(view, "superview")) || get(view, "layer") == null) return null;
            // 由 NSWindow 持有，释放窗口时不会留下跨句柄的引用。
            SET.invokeVoid(new Object[]{window, KEY, view, 1L});
            installed = true;
            return view;
        } finally {
            if (!installed) send(view, "removeFromSuperview");
            send(view, "release");
        }
    }
}
