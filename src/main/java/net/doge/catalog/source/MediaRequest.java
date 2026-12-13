package net.doge.catalog.source;

// 每次地址解析只使用提交时的质量偏好，播放与下载不共享可变参数。
public final class MediaRequest {
    public enum Purpose {PLAYBACK, DOWNLOAD}

    public final Purpose purpose;
    public final int quality;
    public final int fallback;

    public MediaRequest(Purpose purpose, int quality, int fallback) {
        this.purpose = purpose;
        this.quality = quality;
        this.fallback = fallback;
    }

    public boolean download() {
        return purpose == Purpose.DOWNLOAD;
    }
}
