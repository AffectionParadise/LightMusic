package net.doge.download;

import lombok.Data;
import net.doge.catalog.source.SourceResolver;
import net.doge.platform.Format;
import net.doge.platform.SimplePath;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.base.Downloadable;
import net.doge.catalog.detail.ResourceDetails;
import net.doge.infra.http.HttpUtil;
import net.doge.infra.http.listener.DownloadListener;
import net.doge.infra.io.FileUtil;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

/**
 * @author Doge
 * @description 下载任务
 * @date 2022/1/21
 */
@Data
public class Task {
    // 由下载视图合并高频进度回调
    public interface Observer {
        void changed(Task task, boolean statusChanged);
    }

    private void notifyView(boolean statusChanged) {
        if (observer != null) observer.changed(this, statusChanged);
    }

    private static final String SEPARATOR = "   |   ";

    private final Observer observer;
    // 下载类型
    private int type;
    // 资源信息
    private Downloadable resource;
    // url
    private String url;
    // 文件路径
    private String dest;
    // 格式
    private String format;
    // 名称
    private String name;
    // 状态
    private volatile int status;
    // 百分比
    private volatile double percent;
    // 已下载大小
    private volatile long finished;
    // 总大小
    private volatile long total;
    // 任务对应的 Future 对象
    private Future<?> future;
    // 完成后调用
    private Runnable onFinished;

    public Task(Observer observer, int type, Downloadable resource) {
        this.observer = observer;
        this.type = type;
        this.resource = resource;
        this.name = type == TaskType.MUSIC ? ((NetMusicInfo) resource).toSimpleString() : ((NetMvInfo) resource).toSimpleString();
        this.dest = type == TaskType.MUSIC
                ? FileUtil.resolvePath(SimplePath.downloadMusicPath, ((NetMusicInfo) resource).toDownloadFileName())
                : FileUtil.resolvePath(SimplePath.downloadMvPath, ((NetMvInfo) resource).toDownloadFileName());
        this.format = type == TaskType.MUSIC ? ((NetMusicInfo) resource).getDownFormat() : ((NetMvInfo) resource).getDownFormat();
    }

    public void setPercent(double percent) {
        this.percent = percent;
        notifyView(false);
    }

    public void setFinished(long finished) {
        this.finished = finished;
        notifyView(false);
    }

    public void setTotal(long total) {
        this.total = total;
        notifyView(false);
    }

    public void setStatus(int status) {
        this.status = status;
        notifyView(true);
    }

    private Map<String, String> getHeaders() {
        Map<String, String> headers = null;
        if (isMv() && ((NetMvInfo) resource).getSource() == NetResourceSource.BI || isMusic() && ((NetMusicInfo) resource).getSource() == NetResourceSource.BI) {
            headers = new HashMap<>();
            headers.put("referer", "https://www.bilibili.com/");
        }
        return headers;
    }

    // 执行器和音源服务由调度方提供，不随下载记录保存。
    public void start(ExecutorService worker, ResourceDetails details, SourceResolver sources) {
        percent = 0;
        setStatus(TaskStatus.WAITING);
        future = worker.submit(() -> {
            try {
                prepareInfo(details, sources);
                if (Thread.currentThread().isInterrupted() || isInterrupted()) return;
                FileUtil.mkDir(new File(dest).getAbsoluteFile().getParentFile());
                setStatus(TaskStatus.RUNNING);
                HttpUtil.download(url, dest, getHeaders(), new DownloadListener() {
                    @Override
                    public void totalSizeInitialized(long totalSize) {
                        setTotal(totalSize);
                    }

                    @Override
                    public void progress(long finishedSize, long totalSize) {
                        setPercent((double) finishedSize / totalSize * 100);
                        setFinished(finishedSize);
                    }

                    @Override
                    public boolean canInterrupt() {
                        // 中断任务后跳出
                        return isInterrupted();
                    }
                });
                if (isInterrupted()) return;
                if (onFinished != null) onFinished.run();
                setStatus(TaskStatus.FINISHED);
            } catch (Exception e) {
                if (!isInterrupted() && !Thread.currentThread().isInterrupted()) setStatus(TaskStatus.FAILED);
            }
        });
    }

    public void stop() {
        if (future != null && !future.isDone() && !future.isCancelled()) {
            future.cancel(true);
            setStatus(TaskStatus.INTERRUPTED);
        }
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
    private void prepareInfo(ResourceDetails details, SourceResolver sources) {
        if (type == TaskType.MUSIC) {
            NetMusicInfo musicInfo = (NetMusicInfo) resource;
            // 先补全音乐信息、url
            details.fillMusicInfo(musicInfo);
            sources.fillMusicUrl(musicInfo, true);
            details.fillLyric(musicInfo);
            url = musicInfo.getDownUrl();
            dest = FileUtil.resolvePath(SimplePath.downloadMusicPath, musicInfo.toDownloadFileName());
        } else if (type == TaskType.MV) {
            NetMvInfo mvInfo = (NetMvInfo) resource;
            details.fillMvInfo(mvInfo, true);
            url = mvInfo.getDownUrl();
            dest = FileUtil.resolvePath(SimplePath.downloadMvPath, mvInfo.toDownloadFileName());
        }
    }

    @Override
    public String toString() {
        return TaskStatus.NAMES[status] + SEPARATOR + (isProcessing() ? String.format("%.1f%%", percent).replace(".0", "") + SEPARATOR : "")
                + TaskType.NAMES[type] + SEPARATOR + name;
    }
}
