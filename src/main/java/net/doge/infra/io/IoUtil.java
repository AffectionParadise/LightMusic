package net.doge.infra.io;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

// 流的生命周期由调用方管理。忽略输出时仍按固定大小读取，避免缓存整段输出。
public final class IoUtil {
    public static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[8192];
        int size;
        while ((size = in.read(buffer)) != -1) {
            if (out != null) out.write(buffer, 0, size);
        }
    }
}
