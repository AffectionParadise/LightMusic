package net.doge.app.update;

import net.doge.infra.io.FileUtil;
import cn.hutool.core.util.HexUtil;
import net.doge.app.SoftInfo;
import net.doge.exception.core.InvalidPackageFileException;
import net.doge.platform.SimplePath;
import okhttp3.*;

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

// 一个更新窗口串行使用一个会话，网络请求独立于各音源的证书和 Cookie 配置。
public final class UpdateService {
    private static final String DOWNLOAD = SoftInfo.WEBSITE + "/releases/download/application/" + SoftInfo.PACKAGE_FILE_NAME;
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS)
            .followSslRedirects(false).build();
    private final OkHttpClient client;
    private final Path target;
    private volatile boolean canceled;
    private volatile Call active;
    private volatile UpdateLauncher pending;

    public UpdateService() {
        this(CLIENT, Paths.get(SimplePath.TEMP_PATH, SoftInfo.PACKAGE_FILE_NAME));
    }

    UpdateService(OkHttpClient client, Path target) {
        this.client = client;
        this.target = target;
    }

    // 关闭对话框时同时中断网络读取和本地大文件校验。
    public void cancel() {
        canceled = true;
        Call call = active;
        if (call != null) call.cancel();
        UpdateLauncher launcher = pending;
        if (launcher != null) java.util.concurrent.CompletableFuture.runAsync(launcher::close);
    }

    // 准备独立进程时用户仍可取消，只有 EDT 接受结果后才会启动更新器。
    public UpdateLauncher prepare(ReleaseInfo info, String expected) throws IOException {
        if (!expected.equals(cached(info))) throw new InvalidPackageFileException();
        checkCanceled();
        pending = UpdateLauncher.prepare(target, expected);
        try {
            checkCanceled();
            return pending;
        } catch (InterruptedIOException failure) {
            pending.close();
            throw failure;
        }
    }

    private void checkCanceled() throws InterruptedIOException {
        if (canceled || Thread.currentThread().isInterrupted()) throw new InterruptedIOException("Update canceled");
    }

    private Response execute(String url) throws IOException {
        Request request = new Request.Builder().url(url).header("User-Agent", "LightMusic/" + SoftInfo.VERSION).build();
        Call call = client.newCall(request);
        active = call;
        checkCanceled();
        Response response = call.execute();
        if (response.isSuccessful()) return response;
        response.close();
        throw new IOException("Update HTTP " + response.code());
    }

    // 只读取 application 标签，避免将其它渠道的构件当作播放器更新。
    public ReleaseInfo check() throws IOException {
        try (Response response = execute(SoftInfo.RELEASE_API)) {
            return ReleaseInfo.parse(response.body().string());
        } finally {
            active = null;
        }
    }

    // 复用校验通过的旧包，与独立更新器共用 SHA-256。
    public String cached(ReleaseInfo info) throws IOException {
        if (!info.canDownload() || !Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) return null;
        return verify(target, info);
    }

    // 临时包与正式包放在同一目录，验证通过之前不覆盖已有文件。
    public String download(ReleaseInfo info, BiConsumer<Long, Long> progress, Runnable validating) throws IOException {
        if (!info.canDownload()) throw new InvalidPackageFileException();
        checkCanceled();
        Path directory = Files.createDirectories(target.toAbsolutePath().getParent());
        Path part = Files.createTempFile(directory, "lightmusic-update-", ".part");
        try {
            try (Response response = execute(DOWNLOAD);
                 OutputStream out = Files.newOutputStream(part)) {
                copy(response.body(), out, info.size, progress);
            }
            checkCanceled();
            validating.run();
            String checksum = verify(part, info);
            if (checksum == null) throw new InvalidPackageFileException();
            checkCanceled();
            FileUtil.replaceFile(part, target);
            return checksum;
        } finally {
            active = null;
            Files.deleteIfExists(part);
        }
    }

    // 长度未知时只上报已接收的字节数，限制进度通知频率以减少界面重绘。
    private void copy(ResponseBody body, OutputStream out, long size, BiConsumer<Long, Long> progress) throws IOException {
        long total = size > 0 ? size : body.contentLength();
        InputStream in = body.byteStream();
        byte[] buffer = new byte[65536];
        long bytes = 0, last = 0;
        for (int n; (n = in.read(buffer)) != -1; ) {
            checkCanceled();
            bytes += n;
            if (bytes > ReleaseInfo.MAX_ARCHIVE_BYTES || total > 0 && bytes > total) throw new InvalidPackageFileException();
            out.write(buffer, 0, n);
            long now = System.nanoTime();
            if (now - last >= 80_000_000L || bytes == total) {
                last = now;
                progress.accept(bytes, total);
            }
        }
        if (bytes == 0 || total > 0 && bytes != total) throw new InvalidPackageFileException();
    }

    // 下载、复用缓存和启动前均校验完整安装包。
    private String verify(Path path, ReleaseInfo info) throws IOException {
        long size = Files.size(path);
        if (size == 0 || info.size > 0 && info.size != size) return null;
        try (InputStream in = Files.newInputStream(path)) {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[65536];
            for (int n; (n = in.read(buffer)) != -1; ) {
                checkCanceled();
                sha.update(buffer, 0, n);
            }
            String actual = HexUtil.encodeHexStr(sha.digest());
            return info.checksum.equalsIgnoreCase(actual) ? actual : null;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
