package net.doge.download;

import net.doge.infra.http.HttpRequest;
import net.doge.infra.http.HttpResponse;

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

// 单次传输拥有独立临时文件。重启重新请求完整资源，不把不支持 Range 的响应拼到旧数据上。
final class DownloadTransfer {
    private volatile HttpResponse response;
    private volatile boolean canceled;

    interface Progress {
        void update(long bytes, long total);
    }

    void cancel() {
        canceled = true;
        HttpResponse active = response;
        if (active != null) active.close();
    }

    private void check() throws InterruptedIOException {
        if (canceled || Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
    }

    long copy(String url, Map<String, String> headers, Path part, Progress progress) throws IOException {
        check();
        URI uri = URI.create(url);
        if (uri.getHost() == null || uri.getUserInfo() != null
                || !("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme())))
            throw new IOException("Invalid media location");
        HttpResponse source = HttpRequest.get(url).headers(headers).execute();
        response = source;
        try {
            check();
            String type = source.header("Content-Type");
            if (!source.isSuccessful() || source.header("Content-Range") != null ||
                    type != null && type.matches("(?i)(text/html|application/(json|xml)).*"))
                throw new IOException("Unexpected media response");
            long total = source.contentLength(), bytes = 0, last = 0;
            progress.update(0, total);
            try (InputStream in = source.bodyStream(); OutputStream out = Files.newOutputStream(part)) {
                byte[] buffer = new byte[65536];
                for (int read; (read = in.read(buffer)) != -1; ) {
                    check();
                    out.write(buffer, 0, read);
                    bytes += read;
                    long now = System.nanoTime();
                    if (now - last >= 80_000_000) {
                        progress.update(bytes, total);
                        last = now;
                    }
                }
            }
            check();
            if (bytes == 0 || total >= 0 && bytes != total || Files.size(part) != bytes)
                throw new IOException("Incomplete media response");
            return bytes;
        } finally {
            response = null;
            source.close();
        }
    }

    // 不覆盖同名文件。只移动完整包，在并发创建相同文件名时重新选一个名称。
    static synchronized Path publishNew(Path part, Path desired) throws IOException {
        return Files.move(part, desired);
    }

    static synchronized Path publish(Path part, Path desired) throws IOException {
        String name = desired.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String stem = dot <= 0 ? name : name.substring(0, dot);
        String suffix = name.substring(stem.length());
        for (int i = 0; i < 10000; i++) {
            Path target = i == 0 ? desired : desired.resolveSibling(stem + " (" + i + ")" + suffix);
            try {
                return Files.move(part, target);
            } catch (FileAlreadyExistsException conflict) {
                // 同名下载各自保有文件，删除其中一条记录不会影响另一条。
            }
        }
        throw new IOException("No unused file name");
    }
}
