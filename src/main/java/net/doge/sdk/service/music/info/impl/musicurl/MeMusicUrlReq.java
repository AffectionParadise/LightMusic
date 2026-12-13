package net.doge.sdk.service.music.info.impl.musicurl;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.infra.http.HttpResponse;
import net.doge.platform.Format;
import net.doge.playback.AudioQuality;
import net.doge.playback.InvalidResourceException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class MeMusicUrlReq {
    private static final class Holder {
        static final MeMusicUrlReq INSTANCE = new MeMusicUrlReq();
    }

    private MeMusicUrlReq() {
    }

    public static MeMusicUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲信息 API (猫耳)
    private final String SONG_DETAIL_ME_API = "https://www.missevan.com/sound/getsound";

    /**
     * 根据歌曲 id 获取歌曲地址
     */
    public String fetchMusicUrl(NetMusicInfo musicInfo, boolean forDownload) {
        return fetchMusicUrl(musicInfo, forDownload ? AudioQuality.downQuality : AudioQuality.preferredPlaybackQuality());
    }

    public String fetchMusicUrl(NetMusicInfo musicInfo, int requestedQuality) {
        String id = musicInfo.getId();
        if (id == null || !id.matches("[0-9]+")) return "";
        Map<String, Object> params = new HashMap<>();
        params.put("soundid", id);
        String songBody = HttpRequest.get(SONG_DETAIL_ME_API)
                .queryParams(params)
                .executeAsStrIfSuccessful();
        if (songBody == null || !songBody.trim().startsWith("{")) return "";
        JSONObject info = JSONObject.parseObject(songBody).getJSONObject("info");
        JSONObject data = info == null ? null : info.getJSONObject("sound");
        if (data == null) return "";
        boolean standard = requestedQuality == AudioQuality.STANDARD;
        String first = data.getString(standard ? "soundurl_128" : "soundurl");
        String other = data.getString(standard ? "soundurl" : "soundurl_128");
        Status primary = check(first);
        if (primary == Status.PLAYABLE) return first;
        Status secondary = other != null && !other.equals(first) ? check(other) : Status.UNAVAILABLE;
        if (secondary == Status.PLAYABLE) return other;
        if (primary == Status.PROTECTED || secondary == Status.PROTECTED)
            throw new InvalidResourceException("猫耳 FM 仅提供受保护的 HLS 音轨", InvalidResourceException.Reason.PROTECTED_AUDIO);
        return "";
    }

    private enum Status {PLAYABLE, PROTECTED, UNAVAILABLE}

    // 只读取清单开头，不访问密钥，不把带签名的地址写入日志。
    private static Status check(String url) {
        if (url == null || !url.matches("https?://.+")) return Status.UNAVAILABLE;
        if (!"m3u8".equalsIgnoreCase(Format.audioSuffix(url))) return Status.PLAYABLE;
        try (HttpResponse response = HttpRequest.get(url).header("Range", "bytes=0-16383")
                .timeout(8).execute()) {
            if (!response.isSuccessful()) return Status.UNAVAILABLE;
            InputStream stream = response.bodyStream();
            if (stream == null) return Status.UNAVAILABLE;
            byte[] bytes = new byte[16384];
            int size = 0;
            while (size < bytes.length) {
                int n = stream.read(bytes, size, bytes.length - size);
                if (n <= 0) break;
                size += n;
            }
            String header = new String(bytes, 0, size, StandardCharsets.UTF_8).replace("\uFEFF", "").trim();
            if (!header.startsWith("#EXTM3U")) return Status.UNAVAILABLE;
            return protectedPlaylist(header) ? Status.PROTECTED : Status.PLAYABLE;
        } catch (IOException | RuntimeException unavailable) {
            return Status.UNAVAILABLE;
        }
    }

    // FairPlay 和 Widevine 的 SAMPLE-AES 需要授权播放环境，不能作为普通 AES-128 交给 HLS 解析器。
    static boolean protectedPlaylist(String header) {
        for (String line : header.split("\\r?\\n")) {
            if (!line.startsWith("#EXT-X-KEY:") && !line.startsWith("#EXT-X-SESSION-KEY:")) continue;
            if (line.contains("METHOD=SAMPLE-AES") || line.contains("URI=\"uri:") || line.contains("URI=\"skd:"))
                return true;
        }
        return false;
    }
}
