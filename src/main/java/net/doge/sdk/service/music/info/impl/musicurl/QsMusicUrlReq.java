package net.doge.sdk.service.music.info.impl.musicurl;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.playback.AudioQuality;
import net.doge.sdk.service.music.info.impl.musicurl.track.qs.QsTrackReq;

public class QsMusicUrlReq {
    private static final class Holder {
        static final QsMusicUrlReq INSTANCE = new QsMusicUrlReq();
    }

    private QsMusicUrlReq() {
    }

    public static QsMusicUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据歌曲 id 获取歌曲地址
     */
    public String fetchMusicUrl(NetMusicInfo musicInfo, boolean forDownload) {
        return fetchMusicUrl(musicInfo, forDownload ? AudioQuality.downQuality : AudioQuality.preferredPlaybackQuality());
    }

    public String fetchMusicUrl(NetMusicInfo musicInfo, int requestedQuality) {
        String id = musicInfo.getId();
        String quality;
        switch (requestedQuality) {
            case AudioQuality.MASTER:
            case AudioQuality.ATMOSPHERE:
            case AudioQuality.HI_RES:
                quality = AudioQuality.KEYS[AudioQuality.HI_RES];
                break;
            case AudioQuality.LOSSLESS:
                quality = AudioQuality.KEYS[AudioQuality.LOSSLESS];
                break;
            case AudioQuality.SUPER:
                quality = AudioQuality.KEYS[AudioQuality.SUPER];
                break;
            case AudioQuality.HIGH:
                quality = AudioQuality.KEYS[AudioQuality.HIGH];
                break;
            default:
                quality = AudioQuality.KEYS[AudioQuality.STANDARD];
                break;
        }
        return QsTrackReq.getInstance().getTrackUrl(id, quality);
    }
}
