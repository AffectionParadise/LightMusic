package net.doge.sdk.service.rank.info.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.playback.AudioQuality;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.text.StringUtil;
import net.doge.util.media.DurationUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MgRankInfoReq {
    private static final class Holder {
        static final MgRankInfoReq INSTANCE = new MgRankInfoReq();
    }

    private MgRankInfoReq() {
    }

    public static MgRankInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 榜单信息 API (咪咕)
    private final String RANK_DETAIL_MG_API = "https://app.c.nf.migu.cn/MIGUM2.0/v1.0/content/querycontentbyId.do";

    /**
     * 根据榜单 id 补全榜单信息(包括封面图)
     */
    public void fillRankInfo(NetRankInfo rankInfo) {
        String id = rankInfo.getId();
        String rankInfoBody = buildRankDetailRequest(id)
                .executeAsStr();
        JSONObject rankInfoJson = JSONObject.parseObject(rankInfoBody);
        JSONObject data = rankInfoJson.getJSONObject("columnInfo");

        String coverImgUrl = data.getString("columnSmallpicUrl");
        if (StringUtil.isEmpty(coverImgUrl)) coverImgUrl = rankInfo.getCoverImgUrl();
        String description = data.getString("columnDes");

        if (!rankInfo.hasPlayCount())
            rankInfo.setPlayCount(data.getJSONObject("opNumItem").getLong("playNum"));
        if (!rankInfo.hasUpdateFre()) rankInfo.setUpdateFre(data.getString("columnSubtitle"));
        if (!rankInfo.hasUpdateTime()) rankInfo.setUpdateTime(data.getString("columnUpdateTime").split(" ")[0]);
        if (!rankInfo.hasCoverImgUrl()) rankInfo.setCoverImgUrl(coverImgUrl);
        String finalCoverImgUrl = coverImgUrl;
        SdkTasks.loadImage(() -> rankInfo.setCoverImg(SdkUtil.getImageFromUrl(finalCoverImgUrl)));
        // 咪咕需要额外补全榜单描述
        rankInfo.setDescription(description);
    }

    /**
     * 根据榜单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInRank(String id, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        String rankInfoBody = buildRankDetailRequest(id)
                .executeAsStr();
        JSONObject rankInfoJson = JSONObject.parseObject(rankInfoBody);
        JSONObject data = rankInfoJson.getJSONObject("columnInfo");
        total = data.getIntValue("contentsCount");
        JSONArray songArray = data.getJSONArray("contents");
        for (int i = (page - 1) * limit, len = Math.min(songArray.size(), page * limit); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i).getJSONObject("objectInfo");

            String songId = songJson.getString("copyrightId");
            // 过滤掉不是歌曲的 objectInfo
            if (StringUtil.isEmpty(songId)) continue;
            String name = songJson.getString("songName");
            ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
            String artist = songJsonCredits.names;
            String artistId = songJsonCredits.ids;
            String albumName = songJson.getString("album");
            String albumId = songJson.getString("albumId");
            Double duration = DurationUtil.toSeconds(songJson.getString("length"));
            int qualityType = AudioQuality.UNKNOWN;
            JSONArray newRateFormats = songJson.getJSONArray("newRateFormats");
            for (int k = newRateFormats.size() - 1; k >= 0; k--) {
                String formatType = newRateFormats.getJSONObject(k).getString("formatType");
                if ("ZQ".equals(formatType)) qualityType = AudioQuality.HR;
                else if ("SQ".equals(formatType)) qualityType = AudioQuality.SQ;
                else if ("HQ".equals(formatType)) qualityType = AudioQuality.HQ;
                else if ("PQ".equals(formatType)) qualityType = AudioQuality.MQ;
                if (qualityType != AudioQuality.UNKNOWN) break;
            }
            String albumThumbUrl = TrackCover.migu(songJson);

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.MG);
            musicInfo.setId(songId);
            musicInfo.setName(name);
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

    private HttpRequest buildRankDetailRequest(String id) {
        Map<String, Object> params = new HashMap<>();
        params.put("columnId", id);
        return HttpRequest.get(RANK_DETAIL_MG_API)
                .queryParams(params);
    }
}
