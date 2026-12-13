package net.doge.download;

import net.doge.catalog.detail.ResourceDetails;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.base.Downloadable;
import net.doge.catalog.source.MediaRequest;
import net.doge.catalog.source.SourceResolver;
import net.doge.platform.SimplePath;
import net.doge.playback.AudioQuality;
import net.doge.playback.VideoQuality;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.ExecutorService;
import java.util.function.Predicate;
import java.util.function.Supplier;

// 提交时固定画质、音质及目录，地址解析只改动本次下载的副本。
public final class DownloadQueue {
    private final Supplier<ExecutorService> workers;
    private final ResourceDetails details;
    private final SourceResolver sources;

    public DownloadQueue(Supplier<ExecutorService> workers, ResourceDetails details, SourceResolver sources) {
        this.workers = workers;
        this.details = details;
        this.sources = sources;
    }

    // 首次下载、失败重试和从历史记录重启共用队列。
    public void start(Task task) {
        start(task, DownloadNaming.DEFAULT);
    }

    public void start(Task task, DownloadNaming naming) {
        start(task, naming, null);
    }

    public void start(Task task, DownloadNaming naming, Predicate<Path> confirmRename) {
        start(task, naming, confirmRename, true);
    }

    public void start(Task task, DownloadNaming naming, Predicate<Path> confirmRename, boolean downloadLyrics) {
        MediaRequest request = task.isMusic() ? AudioQuality.request(true) : VideoQuality.request(true);
        String folder = task.isMusic() ? SimplePath.downloadMusicPath : SimplePath.downloadMvPath;
        task.start(workers.get(), Paths.get(folder).toAbsolutePath().normalize(),
                () -> resolve(task, request, downloadLyrics), naming, confirmRename);
    }

    // 每次重试重新解析临时地址，避免复用过期链接。
    private Downloadable resolve(Task task, MediaRequest request, boolean downloadLyrics) {
        if (task.isMusic()) {
            NetMusicInfo music = ((NetMusicInfo) task.getResource()).copyForDownload();
            details.fillMusicInfo(music);
            sources.fillMusicUrl(music, request);
            if (downloadLyrics && music.hasDownUrl() && !Thread.currentThread().isInterrupted())
                details.fillLyric(music);
            return music;
        }
        NetMvInfo video = ((NetMvInfo) task.getResource()).copyForResolution();
        details.fillMvInfo(video, request);
        return video;
    }
}
