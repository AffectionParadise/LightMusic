package net.doge.infra.http;

import net.doge.infra.http.constant.Method;
import net.doge.infra.http.interceptor.CustomRequestInterceptor;
import net.doge.infra.log.LogRedactor;
import okhttp3.*;

import java.util.*;

// 末端拦截器直接返回固定响应，确保默认头和重复参数的测试不发出网络请求。
public final class HttpBoundaryChecks {
    public static void main(String[] args) {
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
}
