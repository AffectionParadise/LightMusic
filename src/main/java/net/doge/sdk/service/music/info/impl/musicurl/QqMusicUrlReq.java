package net.doge.sdk.service.music.info.impl.musicurl;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.playback.AudioQuality;
import net.doge.sdk.service.music.info.impl.musicurl.track.qq.QqTrackReqV2;
import net.doge.sdk.service.music.info.impl.musicurl.track.qq.VkeysQqTrackReq;
import net.doge.util.core.text.StringUtil;

public class QqMusicUrlReq {
    private static final class Holder {
        static final QqMusicUrlReq INSTANCE = new QqMusicUrlReq();
    }

    private QqMusicUrlReq() {
    }

    public static QqMusicUrlReq getInstance() {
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
                quality = AudioQuality.KEYS[AudioQuality.MASTER];
                break;
            case AudioQuality.ATMOSPHERE:
                quality = AudioQuality.KEYS[AudioQuality.ATMOSPHERE];
                break;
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
        String trackUrl = VkeysQqTrackReq.getInstance().getTrackUrl(id, quality);
//        if (StringUtil.isEmpty(trackUrl)) trackUrl = XcvtsQqTrackReq.getInstance().getTrackUrl(id, quality);
        if (StringUtil.isEmpty(trackUrl)) trackUrl = QqTrackReqV2.getInstance().getTrackUrl(id, quality);
        return trackUrl;
    }
}
