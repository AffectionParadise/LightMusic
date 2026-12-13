package net.doge.sdk.service.music.rcmd.impl.newmusic;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.playback.AudioQuality;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.json.JsonUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class QiNewMusicReq {
    private static final class Holder {
        static final QiNewMusicReq INSTANCE = new QiNewMusicReq();
    }

    private QiNewMusicReq() {
    }

    public static QiNewMusicReq getInstance() {
        return Holder.INSTANCE;
    }

    // 推荐新歌 API (千千)
    private final String RECOMMEND_NEW_SONG_QI_API = "https://music.91q.com/v1/index";

    /**
     * 推荐新歌
     */
    public CommonResult<NetMusicInfo> getRecommendNewSong(int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t;

        Map<String, Object> params = new TreeMap<>();
        params.put("pageSize", 12);
        params.put("type", "song");
        String musicInfoBody = SdkCommon.qiRequest(RECOMMEND_NEW_SONG_QI_API, params)
                .executeAsStr();
        JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
        JSONArray dataArray = musicInfoJson.getJSONArray("data");
        JSONObject data = JsonUtil.findObject(dataArray, "type", "song");
        t = data.getIntValue("module_nums");
        JSONArray songArray = data.getJSONArray("result");
        for (int i = (page - 1) * limit, len = Math.min(songArray.size(), page * limit); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String songId = songJson.getString("TSID");
            String songName = songJson.getString("title");
            ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
            String artist = songJsonCredits.names;
            String artistId = songJsonCredits.ids;
            String albumName = songJson.getString("albumTitle");
            String albumId = songJson.getString("albumAssetCode");
            Double duration = songJson.getDouble("duration");
            int qualityType = AudioQuality.UNKNOWN;
            String allRate = songJson.getJSONArray("allRate").toString();
            if (allRate.contains("3000")) qualityType = AudioQuality.SQ;
            else if (allRate.contains("320")) qualityType = AudioQuality.HQ;
            else if (allRate.contains("128")) qualityType = AudioQuality.LQ;
            String albumThumbUrl = TrackCover.first(songJson, "pic", "albumPic");

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.QI);
            musicInfo.setId(songId);
            musicInfo.setName(songName);
            musicInfo.setArtist(artist);
            musicInfo.setArtistId(artistId);
            musicInfo.setAlbumName(albumName);
            musicInfo.setAlbumId(albumId);
            musicInfo.setAlbumThumbUrl(albumThumbUrl);
            musicInfo.setDuration(duration);
            musicInfo.setQualityType(qualityType);

            r.add(musicInfo);
        }
        return new CommonResult<>(r, t);
    }
}
