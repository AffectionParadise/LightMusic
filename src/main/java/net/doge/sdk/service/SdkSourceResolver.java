package net.doge.sdk.service;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.source.SourceResolver;
import net.doge.sdk.service.music.info.MusicUrlReq;

// 播放与下载地址解析的 SDK 适配。
public final class SdkSourceResolver implements SourceResolver {
    @Override
    public void fillMusicUrl(NetMusicInfo musicInfo, boolean forDownload) {
        MusicUrlReq.getInstance().fillMusicUrl(musicInfo, forDownload);
    }

    @Override
    public void fillMusicUrl(NetMusicInfo musicInfo, net.doge.catalog.source.MediaRequest request) {
        MusicUrlReq.getInstance().fillMusicUrl(musicInfo, request);
    }
}
