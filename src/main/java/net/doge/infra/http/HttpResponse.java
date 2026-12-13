package net.doge.infra.http;

import okhttp3.Cookie;
import okhttp3.HttpUrl;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.io.IOException;
import java.io.InputStream;

/**
 * HTTP 响应封装
 */
public class HttpResponse implements AutoCloseable {
    private final Response response;
    private boolean closed;

    // 私有构造
    private HttpResponse(Response response) {
        this.response = response;
    }

    public static HttpResponse of(Response response) {
        return new HttpResponse(response);
    }

    // 请求是否成功
    public boolean isSuccessful() {
        return response.isSuccessful();
    }

    // Header
    public String header(String name) {
        return response.header(name);
    }

    // 只传递同源且路径、协议和有效期匹配的本次响应 Cookie，不创建全局会话。
    public String cookiesFor(String target) {
        HttpUrl from = response.request().url(), to = HttpUrl.get(target);
        if (!from.host().equals(to.host()) || !from.scheme().equals(to.scheme()) || from.port() != to.port()) return "";
        StringBuilder header = new StringBuilder();
        for (Cookie cookie : Cookie.parseAll(from, response.headers())) {
            if (!cookie.matches(to) || cookie.expiresAt() <= System.currentTimeMillis()) continue;
            if (header.length() > 0) header.append("; ");
            header.append(cookie.name()).append('=').append(cookie.value());
        }
        return header.toString();
    }

    // 获取重定向地址
    public String getFinalUrl() {
        return response.request().url().toString();
    }

    // 关闭
    @Override
    public synchronized void close() {
        if (closed) return;
        closed = true;
        response.close();
    }

    // Body
    public String body() {
        try {
            ResponseBody body = response.body();
            return body != null ? body.string() : null;
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            close();
        }
    }

    public byte[] bodyBytes() {
        try {
            ResponseBody body = response.body();
            return body != null ? body.bytes() : null;
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            close();
        }
    }

    public InputStream bodyStream() {
        ResponseBody body = response.body();
        return body != null ? body.byteStream() : null;
    }

    public long contentLength() {
        ResponseBody body = response.body();
        return body != null ? body.contentLength() : 0;
    }
}
