package net.doge.util.os;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.zip.ZipInputStream;

// 只解压到新建的空目录。禁止绝对路径、父路径、数据流和 Windows 大小写别名。
public final class FileUtil {
    private static final long LIMIT = 2L << 30;

    public static String sha256(Path file) throws IOException {
        try (var input = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            input.transferTo(new DigestOutputStream(OutputStream.nullOutputStream(), digest));
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    public static Path resolve(Path root, String name) throws IOException {
        if (name.indexOf('\\') >= 0 || name.indexOf(':') >= 0 || name.startsWith("/"))
            throw new IOException("Invalid package path");
        for (String segment : name.split("/", -1))
            if (segment.isBlank() || segment.endsWith(".") || segment.endsWith(" ")
                    || segment.matches("(?i)(CON|PRN|NUL|AUX|COM\\d|LPT\\d)(\\..*)?"))
                throw new IOException("Invalid path component: " + segment);
        Path result = root.resolve(name).normalize();
        if (!result.startsWith(root)) throw new IOException("Path escapes staging directory");
        return result;
    }

    // 对实际解压字节限额，不信任 ZIP 目录中声明的大小。
    public static void unzip(Path zip, Path root) throws IOException {
        Files.createDirectory(root);
        long total = 0;
        Set<String> entries = new HashSet<>();
        byte[] buffer = new byte[65536];
        try (var input = new ZipInputStream(new BufferedInputStream(Files.newInputStream(zip)))) {
            for (var entry = input.getNextEntry(); entry != null; entry = input.getNextEntry()) {
                String name = entry.getName();
                if (entry.isDirectory()) name = name.substring(0, name.length() - 1);
                Path path = resolve(root, name);
                if (!entries.add(name.toLowerCase(Locale.ROOT)) || entries.size() > 20000)
                    throw new IOException("Duplicate entry or too many files");
                if (entry.isDirectory()) {
                    Files.createDirectories(path);
                    continue;
                }
                Files.createDirectories(path.getParent());
                try (var out = Files.newOutputStream(path, StandardOpenOption.CREATE_NEW)) {
                    for (int n; (n = input.read(buffer)) >= 0; ) {
                        if ((total += n) > LIMIT) throw new IOException("Package size limit exceeded");
                        out.write(buffer, 0, n);
                    }
                }
            }
        }
    }

    // 仅用于本次安装事务创建的目录，不跟随符号链接。
    public static void discard(Path directory) throws IOException {
        if (Files.notExists(directory)) return;
        try (var files = Files.walk(directory)) {
            for (Path path : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
        }
    }
}
