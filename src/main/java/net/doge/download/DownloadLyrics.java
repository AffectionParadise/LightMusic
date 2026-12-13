package net.doge.download;

import net.doge.library.model.AudioFile;
import net.doge.platform.Format;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;

// 单独下载可按偏好改名。随歌曲下载的歌词必须与实际音频同名，已有歌词优先。
public final class DownloadLyrics {
    private DownloadLyrics() {
    }

    public static boolean save(Path desired, String content, Predicate<Path> confirmRename) throws IOException {
        if (content == null || content.isEmpty()) return false;
        Path folder = desired.toAbsolutePath().getParent();
        Files.createDirectories(folder);
        Path part = Files.createTempFile(folder, ".lightmusic-", ".part");
        try {
            Files.write(part, content.getBytes(StandardCharsets.UTF_8));
            if (confirmRename != null) {
                try {
                    DownloadTransfer.publishNew(part, desired);
                    return true;
                } catch (FileAlreadyExistsException conflict) {
                    if (!confirmRename.test(desired)) return false;
                }
            }
            DownloadTransfer.publish(part, desired);
            return true;
        } finally {
            Files.deleteIfExists(part);
        }
    }

    public static void accompany(Task task, String content, boolean verbatim) throws IOException {
        AudioFile audio = new AudioFile(task.getDest());
        File lyric = verbatim ? audio.toLmlFile() : audio.toLyricFile();
        if (save(lyric.toPath(), content, existing -> false))
            task.setLyricFormat(verbatim ? Format.LML : Format.LRC);
    }

    // 旧任务无法确定是谁创建的歌词，保留文件。配置中只记录格式，不接受任意文件路径。
    public static File ownedFile(Task task) {
        AudioFile audio = new AudioFile(task.getDest());
        if (Format.LML.equals(task.getLyricFormat())) return audio.toLmlFile();
        if (Format.LRC.equals(task.getLyricFormat())) return audio.toLyricFile();
        return null;
    }
}
