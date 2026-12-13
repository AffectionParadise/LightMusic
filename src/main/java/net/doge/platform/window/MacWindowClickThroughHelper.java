package net.doge.platform.window;

import java.awt.*;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 适用于 MacOS 的窗口穿透
 */
public class MacWindowClickThroughHelper {
    private static final Map<Window, MouseState> CHANGES = new WeakHashMap<>();

    public static void setEnabled(Window window, boolean enabled) {
        MouseState previous = CHANGES.get(window);
        if (!window.isDisplayable()) {
            CHANGES.remove(window);
            return;
        }
        if (!enabled && previous == null) return;

        Object platformWindow = MacWindow.getPlatformWindow(window);
        MouseState saved = previous != null && previous.peer.get() == platformWindow ? previous : null;
        if (!enabled && saved == null) {
            CHANGES.remove(window);
            return;
        }

        AtomicBoolean original = new AtomicBoolean();
        MacWindow.use(platformWindow, handle -> {
            if (enabled && saved == null) original.set(MacWindow.flag(handle, "ignoresMouseEvents"));
            MacWindow.send(handle, "setIgnoresMouseEvents:", (byte) (enabled || saved.ignoresMouse ? 1 : 0));
        });

        if (!enabled) {
            CHANGES.remove(window);
        } else if (saved == null) {
            CHANGES.put(window, new MouseState(platformWindow, original.get()));
        }
    }

    private static final class MouseState {
        private final WeakReference<Object> peer;
        private final boolean ignoresMouse;

        private MouseState(Object peer, boolean ignoresMouse) {
            this.peer = new WeakReference<>(peer);
            this.ignoresMouse = ignoresMouse;
        }
    }
}
