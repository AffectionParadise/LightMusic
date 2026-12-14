package net.doge.infra.http;

import net.doge.infra.http.constant.ContentType;
import net.doge.infra.http.constant.Header;
import net.doge.infra.http.constant.Method;
import okhttp3.*;
import okhttp3.internal.http.HttpMethod;

import java.io.IOException;
import java.io.InputStream;
import java.net.SocketTimeoutException;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.TimeUnit;

/**
 * HTTP 请求封装
 */
public class HttpRequest {
    private OkHttpClient client;

    private final HttpUrl.Builder urlBuilder;
    private final Request.Builder requestBuilder;
    private FormBody.Builder formBuilder;
    private final Method method;

    public HttpRequest(Method method, String url) {
        this(HttpClient.CLIENT, method, url);
    }

    public HttpRequest(OkHttpClient client, Method method, String url) {
        this.client = client;
        this.method = method;
        this.urlBuilder = HttpUrl.get(url).newBuilder();
        this.requestBuilder = new Request.Builder();
        String methodStr = method.toString();
        requestBuilder.method(methodStr, HttpMethod.requiresRequestBody(methodStr) ? createEmptyBody() : null);
    }

    // 创建空 body
    private RequestBody createEmptyBody() {
        return RequestBody.create(new byte[0]);
    }

    // 通过请求方法构造
    public static HttpRequest createRequest(Method method, String url) {
        return new HttpRequest(method, url);
    }

    public static HttpRequest get(String url) {
        return createRequest(Method.GET, url);
    }

    public static HttpRequest post(String url) {
        return createRequest(Method.POST, url);
    }

    public static HttpRequest put(String url) {
        return createRequest(Method.PUT, url);
    }

    public static HttpRequest delete(String url) {
        return createRequest(Method.DELETE, url);
    }

    public static HttpRequest patch(String url) {
        return createRequest(Method.PATCH, url);
    }

    public static HttpRequest head(String url) {
        return createRequest(Method.HEAD, url);
    }

    public static HttpRequest trace(String url) {
        return createRequest(Method.TRACE, url);
    }

    public static HttpRequest options(String url) {
        return createRequest(Method.OPTIONS, url);
    }

    // 将用户输入作为单个路径段，保留关键词内的斜杠、空格和问号。
    public HttpRequest pathSegment(String segment) {
        urlBuilder.addPathSegment(segment);
        return this;
    }

    // 请求 query 参数
    public HttpRequest queryParam(String name, String value) {
        urlBuilder.addQueryParameter(name, value);
        return this;
    }

    public HttpRequest queryParam(String name, Object value) {
        if (!(value instanceof Iterable<?>)) return queryParam(name, String.valueOf(value));
        // 多个同名参数叠加传递
        for (Object item : (Iterable<?>) value) queryParam(name, String.valueOf(item));
        return this;
    }

    public HttpRequest queryParams(Map<String, Object> params) {
        if (params != null) params.forEach(this::queryParam);
        return this;
    }

    // 获取当前 HttpUrl
    public HttpUrl url() {
        return urlBuilder.build();
    }

    // 显式构建 url
    private void buildUrl() {
        requestBuilder.url(url());
    }

    // 请求头
    public HttpRequest header(String name, String value) {
        requestBuilder.header(name, value);
        return this;
    }

    public HttpRequest headers(Map<String, String> headers) {
        if (headers != null) headers.forEach(this::header);
        return this;
    }

    // UA
    public HttpRequest userAgent(String value) {
        return header(Header.USER_AGENT, value);
    }

    // Cookie
    public HttpRequest cookie(String value) {
        return header(Header.COOKIE, value);
    }

    // Referer
    public HttpRequest referer(String value) {
        return header(Header.REFERER, value);
    }

    // Content-Type
    public HttpRequest contentType(String value) {
        return header(Header.CONTENT_TYPE, value);
    }

    // Host
    public HttpRequest host(String value) {
        return header(Header.HOST, value);
    }

    // 请求体
    public HttpRequest body(RequestBody body) {
        requestBuilder.method(method.toString(), body);
        return this;
    }

    public HttpRequest jsonBody(String json) {
        return json == null ? this : body(RequestBody.create(json, MediaType.parse(ContentType.JSON)));
    }

    public HttpRequest formBody(String form) {
        return form == null ? this : body(RequestBody.create(form, MediaType.parse(ContentType.FORM)));
    }

    // 表单
    public HttpRequest form(String name, String value) {
        if (formBuilder == null) formBuilder = new FormBody.Builder();
        formBuilder.add(name, value);
        return this;
    }

    public HttpRequest form(String name, Object value) {
        return form(name, String.valueOf(value));
    }

    public HttpRequest form(Map<String, ?> forms) {
        if (forms != null) forms.forEach(this::form);
        return this;
    }

    // 显式构建表单
    private void buildForm() {
        if (formBuilder != null) body(formBuilder.build());
    }

    // 超时
    public HttpRequest timeout(int seconds) {
        return timeout(seconds, seconds, seconds);
    }

    public HttpRequest timeout(int connectTimeout, int readTimeout, int writeTimeout) {
        // 基于全局 CLIENT 创建一个新的 Client，只修改超时配置
        this.client = client.newBuilder()
                .connectTimeout(connectTimeout, TimeUnit.SECONDS)
                .readTimeout(readTimeout, TimeUnit.SECONDS)
                .writeTimeout(writeTimeout, TimeUnit.SECONDS)
                .build();
        return this;
    }

    // 执行
    public HttpResponse execute() {
        // 中断后不再发起降级音质或备用音源的后续请求。
        if (Thread.currentThread().isInterrupted()) throw new CancellationException();
        // 自动构建未处理的 Builder
        buildUrl();
        buildForm();

        Request request = requestBuilder.build();
        try {
            Call call = client.newCall(request);
            RequestCancellation.track(call);
            Response response = call.execute();
            return HttpResponse.of(response);
        } catch (IOException e) {
            RequestCancellation.check();
            if (Thread.currentThread().isInterrupted()) throw new CancellationException();
            if (e instanceof SocketTimeoutException) throw new TimeoutRuntimeException("HTTP timeout", e);
            throw new ConnectRuntimeException("HTTP request failed", e);
        }
    }

    public String executeAsStr() {
        return execute().body();
    }

    // 只返回成功响应的正文，非 2xx 响应也要释放连接。
    public String executeAsStrIfSuccessful() {
        try (HttpResponse response = execute()) {
            return response.isSuccessful() ? response.body() : null;
        }
    }

    public byte[] executeAsBytes() {
        return execute().bodyBytes();
    }

    public InputStream executeAsStream() {
        return execute().bodyStream();
    }
}
