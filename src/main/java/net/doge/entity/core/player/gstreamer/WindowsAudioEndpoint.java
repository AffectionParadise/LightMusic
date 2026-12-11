package net.doge.entity.core.player.gstreamer;

import com.sun.jna.Function;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.PointerByReference;
import com.sun.jna.win32.StdCallLibrary;

import java.util.UUID;

/**
 * 读取 Windows 当前默认的播放端点 ID。
 */
final class WindowsAudioEndpoint {
    private static final int RPC_E_CHANGED_MODE = 0x80010106;
    private static final Pointer ENUMERATOR_CLASS = guid("BCDE0395-E52F-467C-8E3D-C4579291692E");
    private static final Pointer ENUMERATOR_INTERFACE = guid("A95664D2-9614-4F35-A746-DE8DB63617E6");

    private interface Ole32 extends StdCallLibrary {
        Ole32 INSTANCE = Native.load("ole32", Ole32.class);

        int CoInitializeEx(Pointer reserved, int flags);

        int CoCreateInstance(Pointer clsid, Pointer outer, int context, Pointer iid, PointerByReference result);

        void CoTaskMemFree(Pointer memory);

        void CoUninitialize();
    }

    static String defaultId() {
        Ole32 ole = Ole32.INSTANCE;
        int initialized = ole.CoInitializeEx(null, 0);
        if (initialized < 0 && initialized != RPC_E_CHANGED_MODE) return "";
        PointerByReference result = new PointerByReference();
        try {
            if (ole.CoCreateInstance(ENUMERATOR_CLASS, null, 1, ENUMERATOR_INTERFACE, result) < 0) return "";
            Pointer enumerator = result.getValue();
            try {
                // IMMDeviceEnumerator::GetDefaultAudioEndpoint(eRender, eConsole)
                if (method(enumerator, 4).invokeInt(new Object[]{enumerator, 0, 0, result}) < 0) return "";
                Pointer endpoint = result.getValue();
                try {
                    if (method(endpoint, 5).invokeInt(new Object[]{endpoint, result}) < 0) return "";
                    Pointer id = result.getValue();
                    try {
                        return id.getWideString(0);
                    } finally {
                        ole.CoTaskMemFree(id);
                    }
                } finally {
                    method(endpoint, 2).invokeInt(new Object[]{endpoint});
                }
            } finally {
                method(enumerator, 2).invokeInt(new Object[]{enumerator});
            }
        } finally {
            if (initialized >= 0) ole.CoUninitialize();
        }
    }

    private static Function method(Pointer object, int slot) {
        return Function.getFunction(object.getPointer(0).getPointer((long) slot * Native.POINTER_SIZE), Function.ALT_CONVENTION);
    }

    private static Pointer guid(String value) {
        UUID uuid = UUID.fromString(value);
        long first = uuid.getMostSignificantBits(), last = uuid.getLeastSignificantBits();
        Memory data = new Memory(16);
        data.setInt(0, (int) (first >>> 32));
        data.setShort(4, (short) (first >>> 16));
        data.setShort(6, (short) first);
        for (int i = 0; i < 8; i++) data.setByte(8L + i, (byte) (last >>> (56 - 8 * i)));
        return data;
    }
}
