package net.doge.download;

import net.doge.catalog.model.base.Downloadable;

// 持久化只保留稳定的任务信息和同一时刻的进度，不保存短期签名地址、线程和观察者。
public final class DownloadRecord {
    public final Downloadable resource;
    public final String destination, format, name, lyricFormat;
    public final int type, status;
    public final long bytes, total;

    DownloadRecord(Task task) {
        resource = task.getResource();
        destination = task.getDest();
        format = task.getFormat();
        lyricFormat = task.getLyricFormat();
        name = task.getName();
        type = task.getType();
        status = task.isProcessing() ? TaskStatus.INTERRUPTED : task.getStatus();
        bytes = task.getFinished();
        total = task.getTotal();
    }
}
