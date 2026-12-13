package net.doge.library;

import net.doge.infra.io.FileUtil;
import net.doge.library.metadata.MediaUtil;
import net.doge.library.model.AudioFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Predicate;

// 添加文件夹和重新导入共用同一遍历。按实际目录去重，避免重复根目录及联接成环。
public final class TrackScanner {
    private TrackScanner() {
    }

    // 阈值为零且无需预排序时，仍按原有流程异步读取标签。
    public static File[] prepare(File[] files, int minimumSeconds, boolean sorting) {
        if (files == null || minimumSeconds == 0 && !sorting) return files;
        List<File> result = new ArrayList<>();
        for (File file : files) {
            if (Thread.currentThread().isInterrupted()) return null;
            AudioFile audio = file instanceof AudioFile ? (AudioFile) file : new AudioFile(file);
            if (!audio.hasDuration()) MediaUtil.fillAudioFileInfo(audio);
            double length = audio.getDuration();
            if (!Double.isFinite(length) || length <= 0 || length >= minimumSeconds) result.add(audio);
        }
        return result.toArray(new File[0]);
    }

    public static File[] scan(List<File> roots, boolean recursive, Predicate<String> supported) {
        List<File> tracks = new ArrayList<>();
        ArrayDeque<File> pending = new ArrayDeque<>(roots);
        Set<Path> visited = new HashSet<>();
        boolean readable = false;
        while (!pending.isEmpty()) {
            if (Thread.currentThread().isInterrupted()) return null;
            File directory = pending.removeFirst();
            try {
                if (recursive && !visited.add(directory.toPath().toRealPath())) continue;
                File[] files = directory.listFiles();
                if (files == null) continue;
                readable = true;
                for (File file : files) {
                    if (Thread.currentThread().isInterrupted()) return null;
                    if (recursive && file.isDirectory()) pending.addLast(file);
                    else if (file.isFile() && supported.test(FileUtil.getSuffix(file))) tracks.add(file);
                }
            } catch (IOException | SecurityException ignored) {
                // 跳过离线的磁盘和无权限的子目录。
            }
        }
        return readable ? tracks.toArray(new File[0]) : null;
    }
}
