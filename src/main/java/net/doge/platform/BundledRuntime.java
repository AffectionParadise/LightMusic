package net.doge.platform;

import net.doge.infra.io.FileUtil;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

// IDE 和 JAR 使用同一份版本缓存，避免已加载的 DLL 锁定构建目录。
public final class BundledRuntime {
    public static synchronized Path locate(String name) {
        if (!name.matches("[a-zA-Z0-9_-]+")) throw new IllegalArgumentException("Invalid runtime name");
        String prefix = "/" + name + "/";
        URL manifest = BundledRuntime.class.getResource(prefix + "runtime.sha256");
        if (manifest == null) return null;
        try (InputStream in = manifest.openStream()) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[65536];
            int size;
            while ((size = in.read(buffer)) != -1) bytes.write(buffer, 0, size);
            byte[] data = bytes.toByteArray();
            String version = hex(sha256().digest(data)).substring(0, 16);
            Path cache = Paths.get(System.getProperty("user.home"), ".lightmusic", "runtime", name, version).toAbsolutePath().normalize();
            for (String line : new String(data, StandardCharsets.UTF_8).split("\r?\n")) {
                if (!line.matches("[a-f0-9]{64}  [a-zA-Z0-9._/-]+"))
                    throw new IOException("Invalid runtime manifest: " + name);
                String relative = line.substring(66);
                Path file = cache.resolve(relative).normalize();
                if (!file.startsWith(cache)) throw new IOException("Invalid runtime path: " + relative);
                String hash = line.substring(0, 64);
                if (matches(file, hash, buffer)) continue;
                Files.createDirectories(file.getParent());
                Path temp = Files.createTempFile(file.getParent(), "runtime-", ".tmp");
                try (InputStream source = BundledRuntime.class.getResourceAsStream(prefix + relative)) {
                    if (source == null) throw new FileNotFoundException(prefix + relative);
                    Files.copy(source, temp, StandardCopyOption.REPLACE_EXISTING);
                    if (!matches(temp, hash, buffer)) throw new IOException("Runtime checksum mismatch: " + relative);
                    try {
                        FileUtil.replaceFile(temp, file);
                    } catch (IOException race) {
                        if (!matches(file, hash, buffer)) throw race;
                    }
                } finally {
                    Files.deleteIfExists(temp);
                }
            }
            return cache;
        } catch (IOException failure) {
            throw new UncheckedIOException("Cannot prepare " + name, failure);
        }
    }

    // 缓存被截断、替换或清理后只修复受影响的文件。
    private static boolean matches(Path file, String expected, byte[] buffer) throws IOException {
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) return false;
        MessageDigest digest = sha256();
        try (InputStream in = Files.newInputStream(file)) {
            int length;
            while ((length = in.read(buffer)) != -1) digest.update(buffer, 0, length);
        }
        return expected.equals(hex(digest.digest()));
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder value = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) value.append(Integer.toHexString(256 + (b & 255)), 1, 3);
        return value.toString();
    }
}
