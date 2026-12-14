package net.doge.platform;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.net.httpserver.HttpServer;
import net.doge.playback.engine.gstreamer.GstDiagnostics;
import net.doge.playback.engine.gstreamer.GstMediaSession;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPOutputStream;

// 使用本地响应验证原生库及请求配置，不依赖外部音源。
public final class BundledRuntimeChecks {
    public static void main(String[] args) throws Exception {
        Path gst = BundledRuntime.locate("gstreamer");
        Path curl = BundledRuntime.locate("curl-impersonate");
        if (gst == null || !Files.isDirectory(gst.resolve("lib/gstreamer-1.0"))
                || curl == null || !Files.isRegularFile(curl.resolve("libcurl-impersonate.dll")))
            throw new AssertionError("Missing bundled runtime");
        if (Platform.isWindows() && Platform.isIntel() && Platform.is64Bit()) {
            checkBrowserRequest();
            checkMediaRuntime(gst);
        }
    }

    // 用运行库自己的 GIO 查询 TLS 能力，避免只检查 souphttpsrc 存在却无法访问 HTTPS。
    private static void checkMediaRuntime(Path gst) {
        if (!Files.isRegularFile(gst.resolve("lib/gio/modules/gioopenssl.dll")))
            throw new AssertionError("Missing GStreamer TLS module");
        if (!gst.isAbsolute()) throw new AssertionError("GStreamer must resolve to an absolute path");
        try {
            GstDiagnostics.Engine engine = GstDiagnostics.inspectEngine();
            for (String factory : new String[]{"souphttpsrc", "playbin", "scaletempo", "pitch", "spectrum",
                    "equalizer-10bands", "equalizer-nbands", "vorbisdec", "appsink", "playbin3", "hlsdemux2", "hlsdemux", "tsdemux",
                    "aiffparse", "qtdemux", "aacparse", "avdec_aac", "avdec_h264"}) {
                if (!engine.available.containsKey(factory))
                    throw new AssertionError("Missing or unloadable GStreamer element " + factory);
            }
            Gio gio = Native.load(gst.resolve("bin/gio-2.0-0.dll").toString(), Gio.class);
            Pointer backend = gio.g_tls_backend_get_default();
            if (backend == null || !gio.g_tls_backend_supports_tls(backend))
                throw new AssertionError("Bundled GStreamer cannot open HTTPS streams");
        } finally {
            GstMediaSession.shutdownRuntime();
        }
    }

    private interface Gio extends Library {
        Pointer g_tls_backend_get_default();

        boolean g_tls_backend_supports_tls(Pointer backend);
    }

    // 校验默认及指定配置、重定向、压缩响应和中文解码。
    private static void checkBrowserRequest() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/start", exchange -> {
            exchange.getResponseHeaders().add("Location", "/profile");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/profile", exchange -> {
            String text = "你好 " + exchange.getRequestHeaders().getFirst("User-Agent");
            ByteArrayOutputStream data = new ByteArrayOutputStream();
            try (GZIPOutputStream gzip = new GZIPOutputStream(data)) {
                gzip.write(text.getBytes(StandardCharsets.UTF_8));
            }
            exchange.getResponseHeaders().add("Content-Encoding", "gzip");
            exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=UTF-8");
            exchange.sendResponseHeaders(200, data.size());
            try (OutputStream out = exchange.getResponseBody()) {
                data.writeTo(out);
            }
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/start";
            String chrome = DesktopUtil.impersonateGet(url);
            String firefox = DesktopUtil.impersonateGet(url, "firefox133");
            if (!chrome.startsWith("你好 ") || !chrome.contains("Chrome/131") || !firefox.contains("Firefox/133"))
                throw new AssertionError("Unexpected browser profiles");
        } finally {
            server.stop(0);
        }
    }
}
