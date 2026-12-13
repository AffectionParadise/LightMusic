package net.doge.sdk.service.music.info.impl.musicurl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.playback.AudioQuality;
import net.doge.util.core.json.JsonUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

public class LzMusicUrlReq {
    private static final class Holder {
        static final LzMusicUrlReq INSTANCE = new LzMusicUrlReq();
    }

    private LzMusicUrlReq() {
    }

    public static LzMusicUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲 URL 获取 API (李志)
    private final String SONG_URL_LZ_API = "https://www.lizhinb.com/gequ/";

    /**
     * 根据歌曲 id 获取歌曲地址
     */
    public String fetchMusicUrl(NetMusicInfo musicInfo, boolean forDownload) {
        return fetchMusicUrl(musicInfo, forDownload ? AudioQuality.downQuality : AudioQuality.preferredPlaybackQuality());
    }

    public String fetchMusicUrl(NetMusicInfo musicInfo, int requestedQuality) {
        String id = musicInfo.getId();
        String albumId = musicInfo.getAlbumId();
        String albumSongBody = HttpRequest.get(SONG_URL_LZ_API)
                .executeAsStr();
        Document doc = Jsoup.parse(albumSongBody);
        Elements article = doc.select(String.format(".oa-album-card[data-album-id=\"%s\"]", albumId));
        String albumSongJsonStr = article.attr("data-tracks");
        JSONArray songArray = JSONArray.parseArray(albumSongJsonStr);
        JSONObject songJson = JsonUtil.findObject(songArray, "track_id", id);
        int quality = requestedQuality;
        return songJson.getString(quality == AudioQuality.STANDARD ? "audio_url" : "hq_audio_url");
    }
}
