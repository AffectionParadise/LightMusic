package net.doge.platform;

import com.sun.jna.Platform;
import com.sun.net.httpserver.HttpServer;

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
        if (Platform.isWindows() && Platform.isIntel() && Platform.is64Bit()) checkBrowserRequest();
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
