package net.doge.sdk.service.music.info.impl.musicurl;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.playback.AudioQuality;
import net.doge.sdk.service.music.info.impl.musicurl.track.nc.JfjtNcTrackReq;
import net.doge.sdk.service.music.info.impl.musicurl.track.nc.KangqiovoNcTrackReq;
import net.doge.sdk.service.music.info.impl.musicurl.track.nc.NcTrackReq;
import net.doge.sdk.service.music.info.impl.musicurl.track.nc.ZnnuNcTrackReq;
import net.doge.util.core.text.StringUtil;

public class NcMusicUrlReq {
    private static final class Holder {
        static final NcMusicUrlReq INSTANCE = new NcMusicUrlReq();
    }

    private NcMusicUrlReq() {
    }

    public static NcMusicUrlReq getInstance() {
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
            case AudioQuality.HIGH:
                quality = AudioQuality.KEYS[AudioQuality.HIGH];
                break;
            default:
                quality = AudioQuality.KEYS[AudioQuality.STANDARD];
                break;
        }
        String trackUrl = KangqiovoNcTrackReq.getInstance().getTrackUrl(id, quality);
        if (StringUtil.isEmpty(trackUrl)) trackUrl = JfjtNcTrackReq.getInstance().getTrackUrl(id, quality);
        if (StringUtil.isEmpty(trackUrl)) trackUrl = ZnnuNcTrackReq.getInstance().getTrackUrl(id, quality);
        if (StringUtil.isEmpty(trackUrl)) trackUrl = NcTrackReq.getInstance().getTrackUrl(id, quality);
        return trackUrl;
    }
}
