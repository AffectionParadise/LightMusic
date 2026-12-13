package net.doge.sdk.service.rank.info.impl;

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

public class QsRankInfoReq {
    private static final class Holder {
        static final QsRankInfoReq INSTANCE = new QsRankInfoReq();
    }

    private QsRankInfoReq() {
    }

    public static QsRankInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 榜单信息 API (汽水)
    private final String RANK_DETAIL_QS_API = "https://api.qishui.com/luna/pc/charts/%s";

    /**
     * 根据榜单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInRank(String id, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        String rankInfoBody = SdkCommon.qsRequest(String.format(RANK_DETAIL_QS_API, id), null)
                .executeAsStr();
        JSONObject rankInfoJson = JSONObject.parseObject(rankInfoBody);
        JSONObject rankJson = rankInfoJson.getJSONObject("chart");
        total = rankJson.getIntValue("count_tracks");
        JSONArray songArray = rankJson.getJSONArray("track_ranks");
        for (int i = (page - 1) * limit, len = Math.min(songArray.size(), page * limit); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i).getJSONObject("track");
            JSONObject albumJson = SdkUtil.optionalObject(songJson, "album");

            String songId = songJson.getString("id");
            String songName = songJson.getString("name");
            ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
            String artist = songJsonCredits.names;
            String artistId = songJsonCredits.ids;
            String albumName = albumJson.getString("name");
            String albumId = albumJson.getString("id");
            Double duration = songJson.getDouble("duration") / 1000;
            int qualityType = AudioQuality.UNKNOWN;
            JSONArray bitRates = songJson.getJSONArray("bit_rates");
            if (JsonUtil.hasObject(bitRates, "quality", "hi_res"))
                qualityType = AudioQuality.HR;
            else if (JsonUtil.hasObject(bitRates, "quality", "lossless"))
                qualityType = AudioQuality.SQ;
            else if (JsonUtil.hasObject(bitRates, "quality", "highest"))
                qualityType = AudioQuality.HQ;
            else if (JsonUtil.hasObject(bitRates, "quality", "higher"))
                qualityType = AudioQuality.MQ;
            else if (JsonUtil.hasObject(bitRates, "quality", "medium"))
                qualityType = AudioQuality.LQ;
            String albumThumbUrl = TrackCover.qishui(songJson);
            if (albumThumbUrl == null) albumThumbUrl = TrackCover.qishui(albumJson);

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.QS);
            musicInfo.setId(songId);
            musicInfo.setName(songName);
            musicInfo.setArtist(artist);
            musicInfo.setArtistId(artistId);
            musicInfo.setAlbumName(albumName);
            musicInfo.setAlbumId(albumId);
            musicInfo.setAlbumThumbUrl(albumThumbUrl);
            musicInfo.setDuration(duration);
            musicInfo.setQualityType(qualityType);

            res.add(musicInfo);
        }

        return new CommonResult<>(res, total);
    }
}
