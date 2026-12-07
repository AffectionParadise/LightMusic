package net.doge.ui.widget.lyric.folia;

import com.alibaba.fastjson2.JSONObject;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * 读取内置 Folia ASAR 归档的资源索引和文件内容
 */
final class FoliaArchive {
    private static final String RESOURCE = "/folia/app.asar";
    private static FoliaArchive embedded;

    private final Path path;
    private final JSONObject files;
    private final long dataOffset;

    // 解析归档头部并校验渲染入口是否存在
    private FoliaArchive(Path path) throws IOException {
        this.path = path;
        try (RandomAccessFile archive = open()) {
            if (readInt(archive) != Integer.BYTES) throw new IOException("Invalid ASAR header");
            int headerSize = readInt(archive);
            readInt(archive); // Pickle payload size, including padding
            int jsonSize = readInt(archive);
            if (headerSize < 8 || headerSize > 32 * 1024 * 1024 || jsonSize <= 0
                    || jsonSize > headerSize - 8 || headerSize + 8L > archive.length()) {
                throw new IOException("Invalid ASAR header size");
            }
            byte[] json = new byte[jsonSize];
            archive.readFully(json);
            files = JSONObject.parseObject(new String(json, StandardCharsets.UTF_8)).getJSONObject("files");
            dataOffset = headerSize + 8L;
        }
        if (find("index.html") == null) throw new IOException("Folia app.asar does not contain dist/index.html");
    }

    // 将 JAR 内的渲染资源解包一次，供本机浏览器源按需读取资源
    static synchronized FoliaArchive loadEmbedded() throws IOException {
        if (embedded != null) return embedded;
        try (InputStream input = FoliaArchive.class.getResourceAsStream(RESOURCE)) {
            if (input == null) throw new FileNotFoundException(RESOURCE);
            Path unpacked = Files.createTempFile("lightmusic-folia-", ".asar");
            try {
                Files.copy(input, unpacked, StandardCopyOption.REPLACE_EXISTING);
                embedded = new FoliaArchive(unpacked);
                unpacked.toFile().deleteOnExit();
                return embedded;
            } finally {
                if (embedded == null) Files.deleteIfExists(unpacked);
            }
        }
    }

    // 仅读取嵌入包 dist 目录中的浏览器资源
    JSONObject find(String filename) {
        JSONObject folder = files;
        JSONObject entry = null;
        for (String name : ("dist/" + filename).split("/", -1)) {
            if (folder == null || name.isEmpty() || name.equals(".") || name.equals("..")) return null;
            entry = folder.getJSONObject(name);
            if (entry == null) return null;
            folder = entry.getJSONObject("files");
        }
        return entry.containsKey("offset") && entry.containsKey("size") ? entry : null;
    }

    // 校验资源的字节范围并将内容分段写入输出流
    void write(JSONObject entry, OutputStream out) throws IOException {
        long offset = entry.getLongValue("offset");
        long remaining = entry.getLongValue("size");
        try (RandomAccessFile archive = open()) {
            long available = archive.length() - dataOffset;
            if (offset < 0 || remaining < 0 || offset > available || remaining > available - offset) {
                throw new IOException("Invalid ASAR entry range");
            }
            archive.seek(dataOffset + offset);
            byte[] buffer = new byte[16384];
            while (remaining > 0) {
                int size = (int) Math.min(remaining, buffer.length);
                archive.readFully(buffer, 0, size);
                out.write(buffer, 0, size);
                remaining -= size;
            }
        }
    }

    // 为每次读取打开独立的只读文件句柄
    private RandomAccessFile open() throws FileNotFoundException {
        return new RandomAccessFile(path.toFile(), "r");
    }

    // 读取 ASAR 头部使用的小端整数
    private static int readInt(RandomAccessFile file) throws IOException {
        return Integer.reverseBytes(file.readInt());
    }
}
