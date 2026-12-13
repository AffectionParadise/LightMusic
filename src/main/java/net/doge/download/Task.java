package net.doge.download;

import lombok.Getter;
import lombok.Setter;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.base.Downloadable;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.io.FileUtil;
import net.doge.infra.log.LogUtil;
import net.doge.platform.Format;
import net.doge.platform.SimplePath;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * @author Doge
 * @description 下载任务
 * @date 2022/1/21
 */
public final class Task {
    public interface Observer {
        void changed(Task task, boolean statusChanged);
    }

    private static final String SEPARATOR = "   |   ";
    private final Observer observer;
    @Getter
    private final int type;
    @Getter
    private volatile Downloadable resource;
    @Getter
    @Setter
    private volatile String dest;
    @Getter
    @Setter
    private volatile String format;
    @Getter
    @Setter
    private volatile String lyricFormat;
    @Getter
    @Setter
    private String name;
    @Getter
    private volatile int status = TaskStatus.INTERRUPTED;
    @Getter
    @Setter
    private volatile long finished;
    @Getter
    @Setter
    private volatile long total;
    @Setter
    private Runnable onFinished;
    private Future<?> future;
    private DownloadTransfer active;

    private void notifyView(boolean statusChanged) {
        if (observer != null) observer.changed(this, statusChanged);
    }

    public Task(Observer observer, int type, Downloadable resource) {
        this.observer = observer;
        this.type = type;
        this.resource = resource;
        this.name = type == TaskType.MUSIC ? ((NetMusicInfo) resource).toSimpleString() : ((NetMvInfo) resource).toSimpleString();
        this.dest = type == TaskType.MUSIC
                ? FileUtil.resolvePath(SimplePath.downloadMusicPath, ((NetMusicInfo) resource).toDownloadFileName())
                : FileUtil.resolvePath(SimplePath.downloadMvPath, ((NetMvInfo) resource).toDownloadFileName());
        // 地址解析前模型中的默认扩展名还不能代表实际下载格式。
        if (isMusic()) {
            NetMusicInfo music = (NetMusicInfo) resource;
            if (music.hasDownUrl()) format = music.getDownFormat();
        } else {
            NetMvInfo video = (NetMvInfo) resource;
            if (video.hasDownUrl()) format = video.getDownFormat();
        }
    }

    // 配置保存只读取同一轮任务的快照，不持久化临时地址。
    public synchronized DownloadRecord snapshot() {
        return new DownloadRecord(this);
    }

    // 历史任务无法沿用原线程和连接，需由用户重新提交。
    public void restoreStatus(int saved) {
        status = saved == TaskStatus.FINISHED || saved == TaskStatus.FAILED || saved == TaskStatus.SKIPPED
                ? saved : TaskStatus.INTERRUPTED;
    }

    public double getPercent() {
        long length = total;
        return isFinished() ? 100 : length <= 0 ? 0 : Math.min(100, 100d * finished / length);
    }

    // 新旧任务以传输对象区分，过期回调无权更新状态或发布文件。
    void start(ExecutorService worker, Path folder, Supplier<Downloadable> resolver) {
        start(worker, folder, resolver, DownloadNaming.DEFAULT);
    }

    void start(ExecutorService worker, Path folder, Supplier<Downloadable> resolver, DownloadNaming naming) {
        start(worker, folder, resolver, naming, null);
    }

    synchronized void start(ExecutorService worker, Path folder, Supplier<Downloadable> resolver,
                            DownloadNaming naming, Predicate<Path> confirmRename) {
        if (active != null) return;
        DownloadTransfer transfer = new DownloadTransfer();
        active = transfer;
        lyricFormat = null;
        finished = total = 0;
        status = TaskStatus.WAITING;
        try {
            future = worker.submit(() -> run(transfer, folder, resolver, naming, confirmRename));
        } catch (RuntimeException e) {
            active = null;
            status = TaskStatus.FAILED;
            LogUtil.error("提交下载", e);
        }
        notifyView(true);
    }

    // 只写入本次创建的临时文件，完整传输后再占用最终文件名。
    private void run(DownloadTransfer transfer, Path folder, Supplier<Downloadable> resolver,
                     DownloadNaming naming, Predicate<Path> confirmRename) {
        Path part = null;
        try {
            Downloadable resolved = resolver.get();
            NetMusicInfo music = isMusic() ? (NetMusicInfo) resolved : null;
            NetMvInfo video = isMv() ? (NetMvInfo) resolved : null;
            String url = isMusic() ? music.getDownUrl() : video.getDownUrl();
            if (url == null || url.isEmpty()) throw new IOException("Missing download address");
            String fileName = isMusic() ? naming.music(music, music.getDownFormat()) : naming.video(video);
            Path desired = folder.resolve(fileName).normalize();
            if (!folder.equals(desired.getParent())) throw new IOException("Invalid file name");
            boolean rename = confirmRename == null;
            if (!rename && Files.exists(desired, LinkOption.NOFOLLOW_LINKS)) {
                if (!acceptConflict(transfer, desired, confirmRename)) return;
                rename = true;
            }
            int source = isMusic() ? music.getSource() : video.getSource();
            Map<String, String> headers = source == NetResourceSource.BI
                    ? Collections.singletonMap("referer", "https://www.bilibili.com/") : null;
            synchronized (this) {
                if (active != transfer) return;
                format = isMusic() ? music.getDownFormat() : video.getDownFormat();
                status = TaskStatus.RUNNING;
                notifyView(true);
            }
            Files.createDirectories(folder);
            part = Files.createTempFile(folder, ".lightmusic-", ".part");
            long size = transfer.copy(url, headers, part, (bytes, length) -> progress(transfer, bytes, length));
            // 下载期间可能有另一任务先发布同名文件。询问用户时不能持有任务锁。
            while (true) {
                try {
                    synchronized (this) {
                        if (active != transfer || Thread.currentThread().isInterrupted()) return;
                        dest = (rename ? DownloadTransfer.publish(part, desired)
                                : DownloadTransfer.publishNew(part, desired)).toString();
                        part = null;
                        resource = resolved;
                        finished = total = size;
                        status = TaskStatus.FINISHED;
                    }
                    break;
                } catch (FileAlreadyExistsException conflict) {
                    if (rename) throw conflict;
                    if (!acceptConflict(transfer, desired, confirmRename)) return;
                    rename = true;
                }
            }
            if (onFinished != null) onFinished.run();
        } catch (Exception e) {
            synchronized (this) {
                if (active != transfer) return;
                if (!isFinished()) status = TaskStatus.FAILED;
            }
            LogUtil.error(isFinished() ? "写入下载标签" : "下载媒体", e);
        } finally {
            if (part != null) try {
                Files.deleteIfExists(part);
            } catch (IOException e) {
                LogUtil.error("清理下载临时文件", e);
            }
            synchronized (this) {
                if (active == transfer) {
                    if (isProcessing()) status = TaskStatus.INTERRUPTED;
                    active = null;
                    future = null;
                    notifyView(true);
                }
            }
        }
    }

    private boolean acceptConflict(DownloadTransfer transfer, Path file, Predicate<Path> confirmRename) {
        synchronized (this) {
            if (active != transfer) return false;
        }
        if (confirmRename.test(file)) return true;
        synchronized (this) {
            if (active == transfer) {
                status = TaskStatus.SKIPPED;
                finished = total = 0;
            }
        }
        return false;
    }

    // 忽略终止前已排队的进度事件。
    private synchronized void progress(DownloadTransfer transfer, long bytes, long length) {
        if (active != transfer) return;
        finished = bytes;
        total = Math.max(0, length);
        notifyView(false);
    }

    // 先撤销发布权限，再中断工作线程并关闭响应流。
    public void stop() {
        DownloadTransfer transfer;
        synchronized (this) {
            if (active == null || !isProcessing()) return;
            transfer = active;
            active = null;
            future.cancel(true);
            future = null;
            status = TaskStatus.INTERRUPTED;
            notifyView(true);
        }
        transfer.cancel();
    }

    public boolean isProcessing() {
        return isRunning() || isWaiting();
    }

    public boolean isWaiting() {
        return status == TaskStatus.WAITING;
    }

    public boolean isRunning() {
        return status == TaskStatus.RUNNING;
    }

    public boolean isFinished() {
        return status == TaskStatus.FINISHED;
    }

    public boolean isInterrupted() {
        return status == TaskStatus.INTERRUPTED;
    }

    public boolean isMp3() {
        return Format.MP3.equalsIgnoreCase(format);
    }

    public boolean isFlac() {
        return Format.FLAC.equalsIgnoreCase(format);
    }

    public boolean isMusic() {
        return type == TaskType.MUSIC;
    }

    public boolean isMv() {
        return type == TaskType.MV;
    }

    // 任务开始之前先请求所需信息
    @Override
    public String toString() {
        return TaskStatus.NAMES[status] + SEPARATOR + (isProcessing() && total > 0 ? String.format("%.1f%%", getPercent()).replace(".0", "") + SEPARATOR : "")
                + TaskType.NAMES[type] + SEPARATOR + name;
    }
}
