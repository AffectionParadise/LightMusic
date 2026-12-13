package net.doge.sdk.service.music.info.impl.musicinfo;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;

import java.util.HashMap;
import java.util.Map;

public class XmMusicInfoReq {
    private static final class Holder {
        static final XmMusicInfoReq INSTANCE = new XmMusicInfoReq();
    }

    private XmMusicInfoReq() {
    }

    public static XmMusicInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲信息 API (喜马拉雅)
    private final String SONG_DETAIL_XM_API = "https://www.ximalaya.com/revision/track/simple";

    /**
     * 补充 NetMusicInfo 歌曲信息(包括 时长、专辑名称、封面图片、歌词)
     */
    public void fillMusicInfo(NetMusicInfo musicInfo) {
        String id = musicInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("trackId", id);
        String songBody = HttpRequest.get(SONG_DETAIL_XM_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(songBody).getJSONObject("data");
        if (data == null || data.getJSONObject("trackInfo") == null) return;
        JSONObject trackInfo = data.getJSONObject("trackInfo");
        JSONObject albumInfo = SdkUtil.optionalObject(data, "albumInfo");

        String artistId = trackInfo.getString("anchorUid");
        if (!musicInfo.hasArtistId()) musicInfo.setArtistId(artistId);
        String albumName = albumInfo.getString("title");
        if (!musicInfo.hasAlbumName()) musicInfo.setAlbumName(albumName);
        String albumId = albumInfo.getString("albumId");
        if (!musicInfo.hasAlbumId()) musicInfo.setAlbumId(albumId);
        if (!musicInfo.hasDuration()) {
            double duration = trackInfo.getDoubleValue("duration");
            musicInfo.setDuration(duration);
        }
        String albumThumbUrl = TrackCover.first(trackInfo, "coverPath", "cover", "albumCoverPath");
        if (albumThumbUrl == null) albumThumbUrl = TrackCover.first(albumInfo, "coverPath", "cover");
        TrackCover.load(musicInfo, albumThumbUrl);
        musicInfo.setLyric("");
    }
}
