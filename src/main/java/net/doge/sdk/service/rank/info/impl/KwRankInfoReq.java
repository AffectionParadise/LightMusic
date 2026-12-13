package net.doge.sdk.service.rank.info.impl;

import net.doge.catalog.model.ArtistCredits;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.playback.AudioQuality;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KwRankInfoReq {
    private static final class Holder {
        static final KwRankInfoReq INSTANCE = new KwRankInfoReq();
    }

    private KwRankInfoReq() {
    }

    public static KwRankInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 榜单信息 API (酷我)
//    private final String RANK_DETAIL_KW_API = "https://kuwo.cn/api/www/bang/bang/musicList?bangId=%s&pn=%s&rn=%s&httpsStatus=1";
    private final String RANK_DETAIL_KW_API = "http://kbangserver.kuwo.cn/ksong.s";

    /**
     * 根据榜单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInRank(String id, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        //            int lim = Math.min(30, limit);
//            String rankInfoBody = SdkCommon.kwRequest(String.format(RANK_DETAIL_KW_API, id, page, lim))
//                    .executeAsync()
//                    .body();
//            JSONObject rankInfoJson = JSONObject.parseObject(rankInfoBody);
//            JSONObject data = rankInfoJson.getJSONObject("data");
//            int to = data.getIntValue("num");
//            total = PageUtil.totalPage(to, lim) * limit;
//            JSONArray songArray = data.getJSONArray("musicList");
//            for (int i = 0, len = songArray.size(); i < len; i++) {
//                JSONObject songJson = songArray.getJSONObject(i);
//
//                String songId = songJson.getString("rid");
//                String name = songJson.getString("name");
//                String artist = songJson.getString("artist").replace("&", "、");
//                String artistId = songJson.getString("artistid");
//                String albumName = songJson.getString("album");
//                String albumId = songJson.getString("albumid");
//                Double duration = songJson.getDouble("duration");
//                String mvId = songJson.getIntValue("hasmv") == 0 ? "" : songId;
//
//                NetMusicInfo musicInfo = new NetMusicInfo();
//                musicInfo.setSource(NetMusicSource.KW);
//                musicInfo.setId(songId);
//                musicInfo.setName(name);
//                musicInfo.setArtist(artist);
//                musicInfo.setArtistId(artistId);
//                musicInfo.setAlbumName(albumName);
//                musicInfo.setAlbumId(albumId);
//                musicInfo.setDuration(duration);
//                musicInfo.setMvId(mvId);
//
//                res.add(musicInfo);
//            }

        Map<String, Object> params = new HashMap<>();
        params.put("from", "pc");
        params.put("fmt", "json");
        params.put("id", id);
        params.put("pn", page - 1);
        params.put("rn", limit);
        params.put("type", "bang");
        params.put("data", "content");
        params.put("show_copyright_off", 0);
        params.put("pcmp4", 1);
        params.put("isbang", 1);
        String rankInfoBody = HttpRequest.get(RANK_DETAIL_KW_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(rankInfoBody);
        total = data.getIntValue("num");
        JSONArray songArray = data.getJSONArray("musiclist");
        for (int i = 0, len = songArray.size(); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String songId = songJson.getString("id");
            String name = songJson.getString("name");
            ArtistCredits credits = SdkUtil.parseArtists(songJson);
            String artist = credits.names.replace("&", "、");
            String artistId = credits.ids;
            String albumName = songJson.getString("album");
            String albumId = songJson.getString("albumid");
            Double duration = songJson.getDouble("song_duration");
            String mvId = songJson.getIntValue("mp4sig1") == 0 ? "" : songId;
            String formats = songJson.getString("formats");
            int qualityType = AudioQuality.UNKNOWN;
            if (formats.contains("HIRFLAC")) qualityType = AudioQuality.HR;
            else if (formats.contains("ALFLAC")) qualityType = AudioQuality.SQ;
            else if (formats.contains("MP3H")) qualityType = AudioQuality.HQ;
            else if (formats.contains("MP3128")) qualityType = AudioQuality.LQ;
            String albumThumbUrl = TrackCover.kuwo(songJson);

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.KW);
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
