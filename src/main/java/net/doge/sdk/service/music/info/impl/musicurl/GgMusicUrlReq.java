package net.doge.sdk.service.music.info.impl.musicurl;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.playback.AudioQuality;
import net.doge.sdk.service.music.GgPage;
import org.jsoup.nodes.Document;

public class GgMusicUrlReq {
    private static final class Holder {
        static final GgMusicUrlReq INSTANCE = new GgMusicUrlReq();
    }

    private GgMusicUrlReq() {
    }

    public static GgMusicUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲地址沿用当前播放音质偏好。
    public String fetchMusicUrl(NetMusicInfo musicInfo) {
        return fetchMusicUrl(musicInfo, AudioQuality.preferredPlaybackQuality());
    }

    // 优先使用帖子公开的播放地址，接口不可用时沿用原有来源适配器。
    public String fetchMusicUrl(NetMusicInfo musicInfo, int quality) {
        Document doc = GgPage.detail(musicInfo.getId());
        String url = GgPlayer.resolve(doc).url();
        return url.isEmpty() ? EmbeddedTrack.url(doc, quality) : url;
    }
}
