package net.doge.sdk.service.music.info.impl.musicinfo;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.util.TrackCover;

import java.util.HashMap;
import java.util.Map;

public class BiMusicInfoReq {
    private static final class Holder {
        static final BiMusicInfoReq INSTANCE = new BiMusicInfoReq();
    }

    private BiMusicInfoReq() {
    }

    public static BiMusicInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲信息 API (哔哩哔哩)
    private final String SONG_DETAIL_BI_API = "https://www.bilibili.com/audio/music-service-c/web/song/info";
    // 歌词 API (哔哩哔哩)
    private final String LYRIC_BI_API = "https://www.bilibili.com/audio/music-service-c/web/song/lyric";

    /**
     * 补充 NetMusicInfo 歌曲信息(包括 时长、专辑名称、封面图片、歌词)
     */
    public void fillMusicInfo(NetMusicInfo musicInfo) {
        String id = musicInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("sid", id);
        String songBody = HttpRequest.get(SONG_DETAIL_BI_API)
                .queryParams(params)
                .cookie(SdkCommon.BI_COOKIE)
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(songBody).getJSONObject("data");
        if (data == null) return;
        if (!musicInfo.hasDuration()) {
            double duration = data.getDoubleValue("duration");
            musicInfo.setDuration(duration);
        }
        String artist = data.getString("uname");
        if (!musicInfo.hasArtist()) musicInfo.setArtist(artist);
        String artistId = data.getString("uid");
        if (!musicInfo.hasArtistId()) musicInfo.setArtistId(artistId);
        String albumThumbUrl = TrackCover.first(data, "cover", "pic");
        TrackCover.load(musicInfo, albumThumbUrl);
    }

    /**
     * 为 NetMusicInfo 填充歌词字符串（包括原文、翻译、罗马音），没有的部分填充 ""
     */
    public void fillLyric(NetMusicInfo musicInfo) {
        if (musicInfo.isLyricIntegrated()) return;
        String id = musicInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("sid", id);
        String lyricBody = HttpRequest.get(LYRIC_BI_API)
                .queryParams(params)
                .cookie(SdkCommon.BI_COOKIE)
                .executeAsStr();
        JSONObject lyricJson = JSONObject.parseObject(lyricBody);
        String lyrics = lyricJson.getString("data");
        musicInfo.setLyric(lyrics);
        musicInfo.setTrans("");
        musicInfo.setRoma("");
    }
}
