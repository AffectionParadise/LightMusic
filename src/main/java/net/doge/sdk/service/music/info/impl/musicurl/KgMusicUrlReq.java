package net.doge.sdk.service.music.info.impl.musicurl;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.playback.AudioQuality;
import net.doge.sdk.service.music.info.impl.musicurl.track.kg.ChkszKgTrackReq;
import net.doge.sdk.service.music.info.impl.musicurl.track.kg.KgTrackReqV2;
import net.doge.util.core.text.StringUtil;

public class KgMusicUrlReq {
    private static final class Holder {
        static final KgMusicUrlReq INSTANCE = new KgMusicUrlReq();
    }

    private KgMusicUrlReq() {
    }

    public static KgMusicUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据歌曲 id 获取歌曲地址
     */
    public String fetchMusicUrl(NetMusicInfo musicInfo, boolean forDownload) {
        return fetchMusicUrl(musicInfo, forDownload ? AudioQuality.downQuality : AudioQuality.preferredPlaybackQuality());
    }

    public String fetchMusicUrl(NetMusicInfo musicInfo, int requestedQuality) {
        String hash = musicInfo.getHash();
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
            case AudioQuality.HIGH:
                quality = AudioQuality.KEYS[AudioQuality.HIGH];
                break;
            default:
                quality = AudioQuality.KEYS[AudioQuality.STANDARD];
                break;
        }
//        String trackUrl = QqovoKgTrackReq.getInstance().getTrackUrl(hash, quality);
        String trackUrl = ChkszKgTrackReq.getInstance().getTrackUrl(hash, quality);
//        if (StringUtil.isEmpty(trackUrl)) trackUrl = BakaKgTrackReq.getInstance().getTrackUrl(hash, quality);
        if (StringUtil.isEmpty(trackUrl)) trackUrl = KgTrackReqV2.getInstance().getTrackUrl(hash, quality);
        return trackUrl;
    }
}
