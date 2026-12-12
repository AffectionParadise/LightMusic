package net.doge.infra.io;

import java.nio.file.Files;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;

// 缓存按目录层次统计，不能把 img 开头的其他目录算作图片。
public final class CacheUsageChecks {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("lightmusic-cache-test");
        Path images = Files.createDirectory(root.resolve("img"));
        Path covers = Files.createDirectory(images.resolve("covers"));
        Path other = Files.createDirectory(root.resolve("img-old"));
        Path cover = covers.resolve("cover");
        Path track = other.resolve("music");
        try {
            Files.write(cover, new byte[31]);
            Files.write(track, new byte[74]);
            CacheUsage usage = CacheUsage.scan(root);
            if (usage.images() != 31 || usage.total() != 105) throw new AssertionError("usage");
            try {
                CacheUsage.scan(track);
                throw new AssertionError("file accepted");
            } catch (NotDirectoryException expected) {
                // 非缓存目录不能当作空目录。
            }
        } finally {
            for (Path file : new Path[]{cover, track, covers, images, other, root}) Files.deleteIfExists(file);
        }
    }
}
