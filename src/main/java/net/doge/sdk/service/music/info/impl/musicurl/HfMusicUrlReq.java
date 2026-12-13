package net.doge.sdk.service.music.info.impl.musicurl;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpUtil;
import net.doge.playback.AudioQuality;
import net.doge.sdk.service.hf.HfPages;
import net.doge.sdk.service.hf.HfSong;
import net.doge.util.core.net.UrlUtil;
import net.doge.util.core.text.StringUtil;
import org.jsoup.nodes.Document;

import java.net.URI;

public class HfMusicUrlReq {
    private static final class Holder {
        static final HfMusicUrlReq INSTANCE = new HfMusicUrlReq();
    }

    private HfMusicUrlReq() {
    }

    public static HfMusicUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    // 根据当前播放音质获取歌曲地址。
    public String fetchMusicUrl(NetMusicInfo musicInfo) {
        return fetchMusicUrl(musicInfo, AudioQuality.preferredPlaybackQuality());
    }

    // 兼容原生音频、旧版相对直链与平台播放器，帖子编号不作为外部音频编号。
    public String fetchMusicUrl(NetMusicInfo musicInfo, int quality) {
        Document doc = HfPages.detail(musicInfo.getId());
        String url = new HfSong(doc).url;
        if (StringUtil.notEmpty(url)) {
            try {
                URI uri = URI.create(HfPages.BASE).resolve(UrlUtil.encodeBlank(url.trim()));
                if (uri.getHost() != null && uri.getUserInfo() == null
                        && ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
                    String resolved = uri.toASCIIString();
                    if (url.startsWith("http") || url.startsWith("//")) return resolved;
                    String redirect = HttpUtil.getRedirectUrl(resolved);
                    if (StringUtil.notEmpty(redirect)) return redirect;
                }
            } catch (IllegalArgumentException ignored) {
                // 地址格式损坏时仍可使用页面内显式标注的曲目。
            }
        }
        return EmbeddedTrack.url(doc, quality);
    }
}
