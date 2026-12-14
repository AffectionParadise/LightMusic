package net.doge.app.update;

import cn.hutool.crypto.digest.DigestUtil;
import com.alibaba.fastjson2.JSON;
import net.doge.app.SoftInfo;
import net.doge.exception.core.InvalidPackageFileException;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;

// 使用内存响应验证发布解析和文件事务，不访问线上发布页、不启动更新器。
public final class UpdateChecks {
    private static final byte[] DATA = new byte[130000];
    private static final String MD5 = DigestUtil.md5Hex(DATA);
    private static final String SHA = DigestUtil.sha256Hex(DATA);
    private static final String BODY = "## 更新内容\n- **改进滚动**\n- [指南](https://example.invalid)\n"
            + "| other.zip | 01234567890123456789012345678901 |\n| LightMusic-windows-x64-jdk25.zip | " + MD5 + " |";
    private static final String JSON_RELEASE = "{\"tag_name\":\"application\",\"name\":\"LightMusic v98.10\","
            + "\"body\":" + JSON.toJSONString(BODY) + ",\"assets\":[{\"name\":\"Source.zip\"},"
            + "{\"name\":\"LightMusic-windows-x64-jdk25.zip\",\"size\":" + DATA.length + ",\"digest\":\"sha256:" + SHA + "\"}]}";

    public static void main(String[] args) throws Exception {
        ReleaseInfo info = ReleaseInfo.parse(JSON_RELEASE);
        require(info.version.equals("98.10") && info.canDownload() && info.checksum.equals(SHA), "asset digest");
        require(info.notes.equals("更新内容\n• 改进滚动\n• 指南"), "plain release notes");
        ReleaseInfo same = ReleaseInfo.parse(JSON_RELEASE.replace("98.10", SoftInfo.VERSION));
        require(!same.canDownload() && !same.isOlder(), "same version");
        ReleaseInfo older = ReleaseInfo.parse(JSON_RELEASE.replace("98.10", "0.1"));
        require(older.isOlder() && !older.canDownload(), "no downgrade");
        require(!ReleaseInfo.parse(JSON_RELEASE.replace("LightMusic-windows-x64-jdk25.zip", "Other.zip")).canDownload(), "missing zip");
        require(!ReleaseInfo.parse(JSON_RELEASE.replace(SHA, "invalid")).canDownload(), "malformed SHA-256");
        String legacy = JSON_RELEASE.replace("\"sha256:" + SHA + "\"", "null");
        require(!ReleaseInfo.parse(legacy).canDownload(), "MD5 alone must not authorize an update");
        require(!ReleaseInfo.parse(JSON_RELEASE.replace(SoftInfo.PACKAGE_FILE_NAME, "LightMusic.zip")).canDownload(),
                "Java 8 package is not a full runtime update");
        require(!ReleaseInfo.parse(legacy.replace(MD5, "")).canDownload(), "ignore unrelated digest");
        String published = legacy.replace(MD5, SHA);
        require(ReleaseInfo.parse(published).canDownload(), "matching SHA-256 table");
        require(!ReleaseInfo.parse(published.replace(".zip |", ".zip.sha256 |")).canDownload(), "sidecar hash");
        require(!ReleaseInfo.parse(published.replace("LightMusic-windows-x64-jdk25.zip |", "old-LightMusic-windows-x64-jdk25.zip |"))
                .canDownload(), "archived package hash");
        require(!ReleaseInfo.parse(JSON_RELEASE.replace(MD5, "a".repeat(64))).canDownload(), "conflicting package digests");
        require(!ReleaseInfo.parse(JSON_RELEASE.replace("\"digest\":", "\"state\":\"starter\",\"digest\":")).canDownload(), "pending upload");
        require(!ReleaseInfo.parse(JSON_RELEASE.replace("\"size\":" + DATA.length, "\"size\":3000000000")).canDownload(), "oversized archive");
        try {
            ReleaseInfo.parse(JSON_RELEASE.replace("application", "beta"));
            throw new AssertionError("wrong tag");
        } catch (IllegalArgumentException expected) {
            // 不接受其它发布标签。
        }

        Path directory = Files.createTempDirectory("update-checks");
        Path target = directory.resolve(SoftInfo.PACKAGE_FILE_NAME);
        try {
            UpdateService service = new UpdateService(client(200), target);
            require(service.check().checksum.equals(SHA) && service.cached(info) == null, "check");
            Files.write(target, new byte[]{3, 4, 5});
            try {
                ReleaseInfo invalid = ReleaseInfo.parse(JSON_RELEASE.replace(SHA, MD5 + MD5));
                service.download(invalid, (n, total) -> {
                }, () -> {
                });
                throw new AssertionError("wrong hash");
            } catch (InvalidPackageFileException expected) {
                require(Files.size(target) == 3, "invalid package overwrote cache");
            }
            UpdateService canceled = new UpdateService(client(200), target);
            try {
                canceled.download(info, (n, total) -> canceled.cancel(), () -> {
                });
                throw new AssertionError("canceled download");
            } catch (InterruptedIOException expected) {
                require(Files.size(target) == 3, "cancel overwrote cache");
            }
            try (Stream<Path> files = Files.list(directory)) {
                require(files.count() == 1, "temporary file leaked");
            }
            long[] progress = {0};
            String key = service.download(info, (n, total) -> {
                require(n > progress[0] && n <= total && total == DATA.length, "progress");
                progress[0] = n;
            }, () -> require(progress[0] == DATA.length, "premature verification"));
            require(key.equals(SHA) && service.cached(info).equals(key), "SHA-256 handoff");
            require(Arrays.equals(Files.readAllBytes(target), DATA), "downloaded bytes");
            try {
                new UpdateService(client(403), target).check();
                throw new AssertionError("HTTP failure");
            } catch (IOException expected) {
                require(expected.getMessage().contains("403"), "HTTP status");
            }
        } finally {
            Files.deleteIfExists(target);
            Files.deleteIfExists(directory);
        }
    }

    private static OkHttpClient client(int code) {
        return new OkHttpClient.Builder().addInterceptor(chain -> {
            String url = chain.request().url().toString();
            boolean metadata = SoftInfo.RELEASE_API.equals(url);
            require(metadata || url.equals(SoftInfo.WEBSITE + "/releases/download/application/LightMusic-windows-x64-jdk25.zip"), "URL");
            return new Response.Builder().request(chain.request()).code(code).message("fixture").protocol(Protocol.HTTP_1_1)
                    .body(metadata ? ResponseBody.create(JSON_RELEASE, null) : ResponseBody.create(DATA, null)).build();
        }).build();
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }
}
