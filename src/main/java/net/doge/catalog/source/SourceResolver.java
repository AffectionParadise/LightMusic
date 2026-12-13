package net.doge.catalog.source;

import net.doge.catalog.model.NetMusicInfo;

// 播放与下载地址解析。
public interface SourceResolver {
    // 补充 NetMusicInfo 的 url
    void fillMusicUrl(NetMusicInfo musicInfo, boolean forDownload);

    default void fillMusicUrl(NetMusicInfo musicInfo, net.doge.catalog.source.MediaRequest request) {
        fillMusicUrl(musicInfo, request.download());
    }
}
