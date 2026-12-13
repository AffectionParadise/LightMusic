package net.doge.infra.http;

import com.sun.net.httpserver.HttpServer;
import net.doge.infra.http.constant.Method;
import net.doge.infra.http.interceptor.CustomRequestInterceptor;
import net.doge.infra.http.listener.DownloadListener;
import net.doge.infra.log.LogRedactor;
import okhttp3.*;
import okio.Buffer;
import okio.BufferedSource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

// 末端拦截器直接返回固定响应，确保默认头和重复参数的测试不发出网络请求。
public final class HttpBoundaryChecks {
    public static void main(String[] args) throws Exception {
        checkDownload();
        checkResponseClosure();
        Map<String, String> defaults = new HashMap<>();
        defaults.put("User-Agent", "fallback");
        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(new CustomRequestInterceptor(defaults))
                .addInterceptor(chain -> {
                    Request request = chain.request();
                    return new Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                            .body(ResponseBody.create(request.header("User-Agent"), MediaType.parse("text/plain"))).build();
                }).build();
        defaults.clear();
        String url = "https://example.invalid/";
        if (!"fallback".equals(new HttpRequest(client, Method.GET, url).executeAsStr()))
            throw new AssertionError("default header");
        Map<String, Object> params = new TreeMap<>();
        params.put("z", "x&y");
        params.put("a", Arrays.asList("1", "2"));
        HttpRequest request = new HttpRequest(client, Method.GET, url).queryParams(params).userAgent("custom");
        if (!"a=1&a=2&z=x%26y".equals(request.url().encodedQuery()) || !"custom".equals(request.executeAsStr()))
            throw new AssertionError("query order or override");

        String home = System.getProperty("user.home");
        String redacted = LogRedactor.sanitize("https://example.invalid/secret?sign=secret\nCookie: private=secret\n"
                + "Authorization: Bearer secret\nsignature=secret\n" + home + "\n" + home.replace('\\', '/'));
        if (!redacted.contains("example.invalid") || redacted.contains("secret")
                || redacted.contains(home) || redacted.contains(home.replace('\\', '/')))
            throw new AssertionError("sensitive diagnostic");
    }

    // 拦截器模拟成功和错误响应，失败分支即使不读取正文也必须关闭。
    private static void checkResponseClosure() {
        AtomicInteger closed = new AtomicInteger();
        for (int code : new int[]{200, 404, 429, 503}) {
            int previous = closed.get();
            OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
                ResponseBody body = new ResponseBody() {
                    private final Buffer buffer = new Buffer().writeUtf8("ok");

                    @Override
                    public MediaType contentType() {
                        return null;
                    }

                    @Override
                    public long contentLength() {
                        return 2;
                    }

                    @Override
                    public BufferedSource source() {
                        return buffer;
                    }

                    @Override
                    public void close() {
                        closed.incrementAndGet();
                        super.close();
                    }
                };
                return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                        .code(code).message("test").body(body).build();
            }).build();
            String value = new HttpRequest(client, Method.GET, "https://example.invalid/").executeAsStrIfSuccessful();
            if (closed.get() != previous + 1 || (code == 200 ? !"ok".equals(value) : value != null))
                throw new AssertionError("response " + code);
        }
    }

    // 使用本地响应验证失败和取消均保留原文件，成功后再替换。
    private static void checkDownload() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        byte[] original = {1, 2}, data = {3, 4, 5};
        server.createContext("/", exchange -> {
            try {
                int status = "/ok".equals(exchange.getRequestURI().getPath()) ? 200 : 404;
                exchange.sendResponseHeaders(status, data.length);
                exchange.getResponseBody().write(data);
            } finally {
                exchange.close();
            }
        });
        Path dir = Files.createTempDirectory("http-util");
        Path file = dir.resolve("test.bin");
        server.start();
        try {
            Files.write(file, original);
            String url = "http://127.0.0.1:" + server.getAddress().getPort();
            try {
                HttpUtil.download(url + "/missing", file.toString(), Collections.emptyMap());
                throw new AssertionError("404 accepted");
            } catch (IOException expected) {
                if (!Arrays.equals(original, Files.readAllBytes(file))) throw new AssertionError("404 overwrite");
            }
            HttpUtil.download(url + "/ok", file.toString(), new DownloadListener() {
                private boolean cancelled;

                @Override
                public void progress(long finishedSize, long totalSize) {
                    cancelled = true;
                }

                @Override
                public boolean canInterrupt() {
                    return cancelled;
                }
            });
            if (!Arrays.equals(original, Files.readAllBytes(file))) throw new AssertionError("Cancel overwrite");
            HttpUtil.download(url + "/ok", file.toString(), Collections.emptyMap());
            if (!Arrays.equals(data, Files.readAllBytes(file))) throw new AssertionError("Download");
            try (Stream<Path> files = Files.list(dir)) {
                if (files.count() != 1) throw new AssertionError("Leaked temporary file");
            }
        } finally {
            server.stop(0);
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
    }
}
