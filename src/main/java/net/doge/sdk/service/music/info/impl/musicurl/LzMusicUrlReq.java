package net.doge.sdk.service.music.info.impl.musicurl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.infra.http.HttpResponse;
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
        if (id == null || !id.matches("[0-9]{1,18}")) return "";
        String api = "https://www.lizhinb.com/api/v1/music/";
        String play = api + "play";
        try (HttpResponse response = HttpRequest.get(api + "session").execute()) {
            if (!response.isSuccessful()) return "";
            String cookie = response.cookiesFor(play);
            JSONObject session = JSONObject.parseObject(response.body());
            JSONArray qualities = session.getJSONArray("qualities");
            String csrf = session.getString("csrf");
            if (csrf == null || cookie.isEmpty() || qualities == null || !qualities.contains("standard")) return "";
            JSONObject params = new JSONObject();
            params.put("trackId", Long.parseLong(id));
            params.put("quality", "standard");
            params.put("compact", true);
            String reply = HttpRequest.post(play).cookie(cookie).header("X-CSRF-TOKEN", csrf)
                    .header("Accept", "application/json").jsonBody(params.toJSONString())
                    .executeAsStrIfSuccessful();
            if (reply == null || !reply.trim().startsWith("{")) return "";
            String url = JSONObject.parseObject(reply).getString("url");
            return url != null && url.startsWith("https://") ? url : "";
        }
    }

    // 保留旧版专辑页的取链实现，供历史接口兼容排查。
    @Deprecated
    private String legacyUrl(NetMusicInfo musicInfo, int requestedQuality) {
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
