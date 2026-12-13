package net.doge.infra.http;

import com.sun.jna.*;
import com.sun.jna.ptr.PointerByReference;
import net.doge.platform.BundledRuntime;
import okhttp3.HttpUrl;
import okhttp3.MediaType;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

// 用 libcurl-impersonate 的浏览器配置发送 GET，不启动外部进程。
public final class BrowserRequest {
    private static final int URL = 10002, WRITE_FUNCTION = 20011, TIMEOUT = 13, FOLLOW_LOCATION = 52,
            MAX_REDIRECTS = 68, NO_SIGNAL = 99, ACCEPT_ENCODING = 10102, SSL_OPTIONS = 216,
            PROTOCOLS = 10318, REDIRECT_PROTOCOLS = 10319, CONTENT_TYPE = 0x100012;
    private static final int NATIVE_CA = 16;

    private interface Curl extends Library {
        int curl_global_init(NativeLong flags);

        Pointer curl_easy_init();

        int curl_easy_impersonate(Pointer handle, String profile, int headers);

        int curl_easy_setopt(Pointer handle, int option, Object... values);

        int curl_easy_perform(Pointer handle);

        int curl_easy_getinfo(Pointer handle, int info, Object... values);

        String curl_easy_strerror(int code);

        void curl_easy_cleanup(Pointer handle);
    }

    private static final class Holder {
        static final Curl API = load();
    }

    // Windows x64 使用随包的库，其他平台使用系统安装的同名库。
    private static Curl load() {
        Path home = Platform.isWindows() && Platform.isIntel() && Platform.is64Bit()
                ? BundledRuntime.locate("curl-impersonate") : null;
        String library = home == null ? "curl-impersonate" : home.resolve("libcurl-impersonate.dll").toString();
        Curl api = Native.load(library, Curl.class);
        check(api, api.curl_global_init(new NativeLong(3)));
        return api;
    }

    // size_t 在 64 位 Windows 上宽于 C long。
    public static final class Size extends IntegerType {
        public Size() {
            this(0);
        }

        public Size(long size) {
            super(Native.SIZE_T_SIZE, size, true);
        }
    }

    private interface Writer extends Callback {
        Size write(Pointer data, Size size, Size count, Pointer user);
    }

    // 保持回调与响应数据同生命周期，分块拼接后一次解码，避免切断多字节字符。
    private static final class Body extends ByteArrayOutputStream implements Writer {
        @Override
        public Size write(Pointer data, Size size, Size count, Pointer user) {
            long length = size.longValue() * count.longValue();
            if (length < 0 || length > Integer.MAX_VALUE - size() || Thread.currentThread().isInterrupted())
                return new Size();
            write(data.getByteArray(0, (int) length), 0, (int) length);
            return new Size(length);
        }
    }

    public static String get(String url, String profile) {
        String httpUrl = HttpUrl.get(url).toString();
        if (profile == null || !profile.matches("[a-zA-Z0-9_.-]+"))
            throw new IllegalArgumentException("Invalid browser profile");
        Curl api = Holder.API;
        Pointer handle = api.curl_easy_init();
        if (handle == null) throw new IllegalStateException("curl_easy_init failed");
        try {
            Body body = new Body();
            check(api, api.curl_easy_impersonate(handle, profile, 1));
            check(api, api.curl_easy_setopt(handle, URL, httpUrl));
            check(api, api.curl_easy_setopt(handle, PROTOCOLS, "http,https"));
            check(api, api.curl_easy_setopt(handle, REDIRECT_PROTOCOLS, "http,https"));
            check(api, api.curl_easy_setopt(handle, TIMEOUT, new NativeLong(10)));
            check(api, api.curl_easy_setopt(handle, NO_SIGNAL, new NativeLong(1)));
            check(api, api.curl_easy_setopt(handle, FOLLOW_LOCATION, new NativeLong(1)));
            check(api, api.curl_easy_setopt(handle, MAX_REDIRECTS, new NativeLong(30)));
            check(api, api.curl_easy_setopt(handle, ACCEPT_ENCODING, ""));
            if (Platform.isWindows()) check(api, api.curl_easy_setopt(handle, SSL_OPTIONS, new NativeLong(NATIVE_CA)));
            check(api, api.curl_easy_setopt(handle, WRITE_FUNCTION, body));
            check(api, api.curl_easy_perform(handle));
            PointerByReference type = new PointerByReference();
            check(api, api.curl_easy_getinfo(handle, CONTENT_TYPE, type));
            MediaType media = type.getValue() == null ? null : MediaType.parse(type.getValue().getString(0));
            Charset charset = media == null ? StandardCharsets.UTF_8 : media.charset(StandardCharsets.UTF_8);
            return new String(body.toByteArray(), charset);
        } finally {
            api.curl_easy_cleanup(handle);
        }
    }

    private static void check(Curl api, int code) {
        if (code != 0)
            throw new IllegalStateException("libcurl-impersonate (" + code + "): " + api.curl_easy_strerror(code));
    }
}
