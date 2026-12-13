package net.doge.sdk.service.rank.info.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.playback.AudioQuality;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.json.JsonUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KgRankInfoReq {
    private static final class Holder {
        static final KgRankInfoReq INSTANCE = new KgRankInfoReq();
    }

    private KgRankInfoReq() {
    }

    public static KgRankInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 榜单信息 API (酷狗)
    private final String RANK_DETAIL_KG_API = "http://mobilecdnbj.kugou.com/api/v3/rank/song";

    /**
     * 根据榜单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInRank(String id, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        Map<String, Object> params = new HashMap<>();
        params.put("volid", 35050);
        params.put("rankid", id);
        params.put("page", page);
        params.put("pagesize", limit);
        String rankInfoBody = HttpRequest.get(RANK_DETAIL_KG_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject rankInfoJson = JSONObject.parseObject(rankInfoBody);
        JSONObject data = rankInfoJson.getJSONObject("data");
        total = data.getIntValue("total");
        JSONArray songArray = data.getJSONArray("info");
        for (int i = 0, len = songArray.size(); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String hash = songJson.getString("hash");
            String songId = songJson.getString("album_audio_id");
            String name = songJson.getString("songname");
            ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
            String artist = songJsonCredits.names;
            String artistId = songJsonCredits.ids;
            String albumName = songJson.getString("remark");
            String albumId = songJson.getString("album_id");
            Double duration = songJson.getDouble("duration");
            JSONArray mvdata = songJson.getJSONArray("mvdata");
            String mvId = JsonUtil.isEmpty(mvdata) ? songJson.getString("mvhash") : mvdata.getJSONObject(0).getString("hash");
            int qualityType = AudioQuality.UNKNOWN;
            if (songJson.getLong("filesize_high") != 0) qualityType = AudioQuality.HR;
            else if (songJson.getLong("sqfilesize") != 0) qualityType = AudioQuality.SQ;
            else if (songJson.getLong("320filesize") != 0) qualityType = AudioQuality.HQ;
            else if (songJson.getLong("filesize") != 0) qualityType = AudioQuality.LQ;
            String albumThumbUrl = TrackCover.kugou(songJson);

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.KG);
            musicInfo.setHash(hash);
            musicInfo.setId(songId);
            musicInfo.setName(name);
            musicInfo.setArtist(artist);
            musicInfo.setArtistId(artistId);
            musicInfo.setAlbumName(albumName);
            musicInfo.setAlbumId(albumId);
            musicInfo.setAlbumThumbUrl(albumThumbUrl);
            musicInfo.setDuration(duration);
            musicInfo.setMvId(mvId);
            musicInfo.setQualityType(qualityType);

            res.add(musicInfo);
        }

        return new CommonResult<>(res, total);
    }
}
