package net.doge.infra.http;

import net.doge.infra.http.listener.DownloadListener;
import net.doge.infra.io.FileUtil;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

/**
 * @author Doge
 * @description 网络工具类
 * @date 2020/12/15
 */
public class HttpUtil {
    /**
     * 获取重定向之后的 url
     *
     * @param url
     * @return
     */
    public static String getRedirectUrl(String url) {
        return getRedirectUrl(url, null);
    }

    public static String getRedirectUrl(String url, Map<String, Object> params) {
        try (HttpResponse resp = HttpRequest.get(url)
                .queryParams(params)
                .execute()) {
            return resp.getFinalUrl();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 下载文件
     *
     * @param url
     * @param dest
     * @throws Exception
     */
    public static void download(String url, String dest, Map<String, String> headers) throws Exception {
        download(url, dest, headers, null);
    }

    /**
     * 下载文件
     *
     * @param url
     * @param dest
     * @throws Exception
     */
    public static void download(String url, String dest, DownloadListener listener) throws Exception {
        download(url, dest, null, listener);
    }

    /**
     * 下载文件，监听下载进度
     *
     * @param url
     * @param dest
     * @param headers
     * @param listener
     * @throws Exception
     */
    public static void download(String url, String dest, Map<String, String> headers, DownloadListener listener) throws Exception {
        Path target = Paths.get(dest).toAbsolutePath();
        if (target.getParent() == null) throw new IOException("无效的下载目标");
        if (listener != null && listener.canInterrupt()) return;
        try (HttpResponse resp = HttpRequest.get(url).headers(headers).execute()) {
            if (!resp.isSuccessful()) throw new IOException("下载请求未成功");
            InputStream body = resp.bodyStream();
            if (body == null) throw new IOException("下载响应缺少正文");
            long total = resp.contentLength(), finished = 0;
            if (listener != null) listener.totalSizeInitialized(total);
            Path temporary = Files.createTempFile(target.getParent(), "lightmusic-", ".part");
            try {
                try (InputStream in = body;
                     OutputStream out = new BufferedOutputStream(Files.newOutputStream(temporary))) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        if (listener != null && listener.canInterrupt()) return;
                        out.write(buffer, 0, read);
                        finished += read;
                        if (listener != null) listener.progress(finished, total);
                    }
                }
                if (listener != null && listener.canInterrupt()) return;
                if (total >= 0 && finished != total) throw new IOException("下载内容长度不匹配");
                FileUtil.replaceFile(temporary, target);
            } finally {
                Files.deleteIfExists(temporary);
            }
        }
    }
}
