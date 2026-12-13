package net.doge.sdk.service.music.info.impl.musicinfo;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.media.DurationUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;


public class LzMusicInfoReq {
    private static final class Holder {
        static final LzMusicInfoReq INSTANCE = new LzMusicInfoReq();
    }

    private LzMusicInfoReq() {
    }

    public static LzMusicInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲信息 API (李志)
    private final String SONG_DETAIL_LZ_API = "https://www.lizhinb.com/gequ/";

    /**
     * 补充 NetMusicInfo 歌曲信息(包括 时长、专辑名称、封面图片、歌词)
     */
    public void fillMusicInfo(NetMusicInfo musicInfo) {
        if (musicInfo.getAlbumThumbUrl() != null) {
            TrackCover.load(musicInfo, musicInfo.getAlbumThumbUrl());
            return;
        }
        String id = musicInfo.getId();
        String albumId = musicInfo.getAlbumId();

        String albumSongBody = HttpRequest.get(SONG_DETAIL_LZ_API)
                .executeAsStr();
        Document doc = Jsoup.parse(albumSongBody);
        Elements article = doc.select(String.format(".oa-album-card[data-album-id=\"%s\"]", albumId));
        String albumSongJsonStr = article.attr("data-tracks");
        JSONArray songArray = JSONArray.parseArray(albumSongJsonStr);
        if (songArray == null) return;
        JSONObject songJson = JsonUtil.findObject(songArray, "track_id", id);
        if (songJson == null) return;
        String albumThumbUrl = TrackCover.first(songJson, "cover_url");
        TrackCover.load(musicInfo, albumThumbUrl);
    }

    /**
     * 为 NetMusicInfo 填充歌词字符串（包括原文、翻译、罗马音），没有的部分填充 ""
     */
    public void fillLyric(NetMusicInfo musicInfo) {
        if (musicInfo.isLyricIntegrated()) return;
        String id = musicInfo.getId();
        if (id == null || !id.matches("[0-9]+")) return;
        String body = HttpRequest.get("https://www.lizhinb.com/api/v1/music/lyrics/" + id)
                .queryParam("quality", "standard")
                .executeAsStrIfSuccessful();
        String lyric = "";
        if (body != null && body.trim().startsWith("{")) {
            JSONObject data = JSONObject.parseObject(body);
            JSONArray lines = data.getJSONArray("lines");
            StringBuilder builder = new StringBuilder();
            if (lines != null) for (int i = 0; i < lines.size(); i++) {
                JSONObject line = lines.getJSONObject(i);
                String text = line.getString("text");
                if (text != null)
                    builder.append(DurationUtil.formatToLyricTime(line.getDouble("time"))).append(text).append('\n');
            }
            lyric = builder.length() > 0 ? builder.toString() : data.getString("plain");
        }
        musicInfo.setLyric(lyric == null ? "" : lyric);
        musicInfo.setTrans("");
        musicInfo.setRoma("");
    }

    // 保留旧版歌词地址解析。
    @Deprecated
    private void fillLegacyLyric(NetMusicInfo musicInfo) {
        if (musicInfo.isLyricIntegrated()) return;
        String id = musicInfo.getId();
        String albumId = musicInfo.getAlbumId();
        String albumSongBody = HttpRequest.get(SONG_DETAIL_LZ_API)
                .executeAsStr();
        Document doc = Jsoup.parse(albumSongBody);
        Elements article = doc.select(String.format(".oa-album-card[data-album-id=\"%s\"]", albumId));
        String albumSongJsonStr = article.attr("data-tracks");
        JSONArray songArray = JSONArray.parseArray(albumSongJsonStr);
        JSONObject songJson = JsonUtil.findObject(songArray, "track_id", id);
        // 获取歌词 url
        String lyricUrl = songJson.getString("lyrics_url");
        String lyric = HttpRequest.get(lyricUrl)
                .executeAsStr();
        musicInfo.setLyric(lyric);
        musicInfo.setTrans("");
        musicInfo.setRoma("");
    }
}
