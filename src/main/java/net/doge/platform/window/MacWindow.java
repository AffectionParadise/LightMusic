package net.doge.platform.window;

import com.sun.jna.Callback;
import com.sun.jna.Function;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;

import java.awt.*;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.LongConsumer;

// 只在 AppKit 主队列和 AWT 的引用保护期间使用 NSWindow，窗口销毁后不缓存裸指针。
final class MacWindow {
    private static final NativeLibrary SYSTEM = NativeLibrary.getInstance("System");
    private static final NativeLibrary OBJC = NativeLibrary.getInstance("objc");
    private static final Function SEND_MESSAGE = OBJC.getFunction("objc_msgSend");
    private static final Function REGISTER_SELECTOR = OBJC.getFunction("sel_registerName");

    private MacWindow() {
    }

    static Pointer type(String name) {
        return OBJC.getFunction("objc_getClass").invokePointer(new Object[]{name});
    }

    static Pointer selector(String name) {
        return REGISTER_SELECTOR.invokePointer(new Object[]{name});
    }

    static Pointer get(Pointer object, String name, Object... args) {
        return SEND_MESSAGE.invokePointer(arguments(object, name, args));
    }

    static boolean flag(Pointer object, String name, Object... args) {
        return (Byte) SEND_MESSAGE.invoke(Byte.TYPE, arguments(object, name, args)) != 0;
    }

    static void send(Pointer object, String name, Object... args) {
        SEND_MESSAGE.invokeVoid(arguments(object, name, args));
    }

    private static Object[] arguments(Pointer object, String name, Object[] args) {
        Object[] values = new Object[2 + args.length];
        values[0] = object;
        values[1] = selector(name);
        System.arraycopy(args, 0, values, 2, args.length);
        return values;
    }

    static void use(Object peer, Consumer<Pointer> operation) {
        run(() -> withHandle(peer, value -> {
            Pointer window = new Pointer(value);
            if (value == 0 || !flag(window, "isKindOfClass:", type("NSWindow")))
                throw new UnsupportedOperationException("The AWT peer does not own an NSWindow");
            operation.accept(window);
        }));
    }

    static Object getPlatformWindow(Window window) {
        try {
            Class<?> accessorClass = Class.forName("sun.awt.AWTAccessor");
            Object accessor = accessorClass.getMethod("getComponentAccessor").invoke(null);
            Class<?> componentAccessor = Class.forName("sun.awt.AWTAccessor$ComponentAccessor");
            Object peer = componentAccessor.getMethod("getPeer", Component.class).invoke(accessor, window);
            Class<?> windowPeer = Class.forName("sun.lwawt.LWWindowPeer");
            if (!windowPeer.isInstance(peer)) {
                throw new UnsupportedOperationException("The window does not have an OpenJDK Cocoa peer");
            }
            return windowPeer.getMethod("getPlatformWindow").invoke(peer);
        } catch (ReflectiveOperationException failure) {
            throw new UnsupportedOperationException("Cannot access the macOS AWT peer. See the macOS JVM options in README.",
                    failure);
        }
    }

    private static void withHandle(Object platformWindow, LongConsumer operation) {
        try {
            Class<?> resource = Class.forName("sun.lwawt.macosx.CFRetainedResource");
            Class<?> action = Class.forName("sun.lwawt.macosx.CFRetainedResource$CFNativeAction");
            AtomicBoolean called = new AtomicBoolean();
            Object callback = Proxy.newProxyInstance(action.getClassLoader(), new Class<?>[]{action}, (proxy, method, args) -> {
                operation.accept((Long) args[0]);
                called.set(true);
                return null;
            });
            resource.getMethod("execute", action).invoke(platformWindow, callback);
            if (!called.get()) {
                throw new IllegalStateException("The Cocoa window no longer has a native handle");
            }
        } catch (ReflectiveOperationException failure) {
            throw new UnsupportedOperationException("Cannot access the Cocoa window. See the macOS JVM options in README.",
                    failure);
        }
    }

    private static void run(Runnable action) {
        if (SYSTEM.getFunction("pthread_main_np").invokeInt(new Object[0]) != 0) {
            action.run();
            return;
        }
        AtomicReference<Throwable> failure = new AtomicReference<>();
        DispatchCallback callback = context -> {
            try {
                action.run();
            } catch (RuntimeException | Error error) {
                failure.set(error);
            }
        };
        // dispatch_get_main_queue() 是内联函数，返回这个主队列对象的地址
        Pointer queue = SYSTEM.getGlobalVariableAddress("_dispatch_main_q");
        SYSTEM.getFunction("dispatch_sync_f").invokeVoid(new Object[]{queue, null, callback});
        Throwable error = failure.get();
        if (error instanceof RuntimeException) {
            throw (RuntimeException) error;
        }
        if (error instanceof Error) {
            throw (Error) error;
        }
    }

    private interface DispatchCallback extends Callback {
        void run(Pointer context);
    }
}
