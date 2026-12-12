package net.doge.infra.io;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;

// 一次遍历汇总当前缓存目录的总用量和图片用量。
public final class CacheUsage {
    private long total, images;

    public long total() {
        return total;
    }

    public long images() {
        return images;
    }

    // 一次遍历汇总缓存，并使用应用的 img 子目录区分图片
    public static CacheUsage scan(Path path) throws IOException {
        Path directory = path.toRealPath();
        if (!Files.isDirectory(directory)) throw new NotDirectoryException(directory.toString());
        CacheUsage usage = new CacheUsage();
        Path images = directory.resolve("img");
        Files.walkFileTree(directory, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attributes) throws IOException {
                if (Thread.currentThread().isInterrupted()) return FileVisitResult.TERMINATE;
                return dir.toRealPath().equals(dir) ? FileVisitResult.CONTINUE : FileVisitResult.SKIP_SUBTREE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                if (Thread.currentThread().isInterrupted()) return FileVisitResult.TERMINATE;
                if (attributes.isRegularFile()) {
                    usage.total += attributes.size();
                    if (file.startsWith(images)) usage.images += attributes.size();
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return usage;
    }
}
