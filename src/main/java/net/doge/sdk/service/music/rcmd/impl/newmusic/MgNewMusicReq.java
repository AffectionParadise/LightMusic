package net.doge.sdk.service.music.rcmd.impl.newmusic;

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
import net.doge.util.core.json.JsonUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MgNewMusicReq {
    private static final class Holder {
        static final MgNewMusicReq INSTANCE = new MgNewMusicReq();
    }

    private MgNewMusicReq() {
    }

    public static MgNewMusicReq getInstance() {
        return Holder.INSTANCE;
    }

    // 推荐新歌 API (咪咕)
//    private final String RECOMMEND_NEW_SONG_MG_API = "http://m.music.migu.cn/migu/remoting/cms_list_tag?nid=23853978&pageNo=%s&pageSize=%s";
    // 新歌速递 API (咪咕)
    private final String RECOMMEND_NEW_SONG_MG_API = "https://app.c.nf.migu.cn/pc/bmw/page-data/music-index-show/v2.0";

    /**
     * 推荐新歌
     */
    public CommonResult<NetMusicInfo> getRecommendNewSong(int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t;

//        String musicInfoBody = HttpRequest.get(String.format(RECOMMEND_NEW_SONG_MG_API, page - 1, limit))
//                .referer("https://m.music.migu.cn/")
//                .executeAsStr();
//        JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
//        JSONObject data = musicInfoJson.getJSONObject("result");
//        t = data.getIntValue("totalCount");
//        JSONArray songArray = data.getJSONArray("results");
//        for (int i = 0, len = songArray.size(); i < len; i++) {
//            JSONObject songJson = songArray.getJSONObject(i).getJSONObject("songData");
//
//            String songId = songJson.getString("songId");
//            String songName = songJson.getString("songName");
//            String artist = SdkUtil.joinString(songJson.getJSONArray("singerName"));
//            JSONArray singerIdArray = songJson.getJSONArray("singerId");
//            String artistId = JsonUtil.isEmpty(singerIdArray) ? "" : singerIdArray.getString(0);
//            int qualityType;
//            if (songJson.getIntValue("has24Bitqq") == 1) qualityType = AudioQuality.HR;
//            else if (songJson.getIntValue("hasSQqq") == 1) qualityType = AudioQuality.SQ;
//            else if (songJson.getIntValue("hasHQqq") == 1) qualityType = AudioQuality.HQ;
//            else qualityType = AudioQuality.LQ;
//
//            NetMusicInfo musicInfo = new NetMusicInfo();
//            musicInfo.setSource(NetMusicSource.MG);
//            musicInfo.setId(songId);
//            musicInfo.setName(songName);
//            musicInfo.setArtist(artist);
//            musicInfo.setArtistId(artistId);
//            musicInfo.setQualityType(qualityType);
//
//            r.add(musicInfo);
//        }
        Map<String, Object> params = new HashMap<>();
        params.put("templateVersion", 1);
        String musicInfoBody = HttpRequest.get(RECOMMEND_NEW_SONG_MG_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
        JSONObject data = musicInfoJson.getJSONObject("data");
        JSONArray contents = data.getJSONArray("contents");
        JSONObject content = JsonUtil.findObject(contents, "columnId", "75579758");
        JSONArray songArray = content.getJSONArray("contents");
        t = songArray.size();
        for (int i = (page - 1) * limit, len = Math.min(songArray.size(), page * limit); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String songId = songJson.getString("copyrightId");
            String songName = songJson.getString("txt");
            ArtistCredits credits = SdkUtil.parseArtists(songJson);
            String artist = credits.names.isEmpty() ? songJson.getString("txt2").replace("|", "、") : credits.names;
            String artistId = credits.ids;
            String albumName = songJson.getString("txt3");
            int qualityType;
            JSONArray qualities = songJson.getJSONArray("qualities");
            String qs = qualities.getString(qualities.size() - 1);
            if ("azq24".equals(qs) || "izq24".equals(qs)) qualityType = AudioQuality.HR;
            else if ("asq".equals(qs) || "isq".equals(qs)) qualityType = AudioQuality.SQ;
            else if ("hq".equals(qs)) qualityType = AudioQuality.HQ;
            else if ("pq".equals(qs)) qualityType = AudioQuality.MQ;
            else qualityType = AudioQuality.LQ;
            String albumThumbUrl = TrackCover.migu(songJson);

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.MG);
            musicInfo.setId(songId);
            musicInfo.setName(songName);
            musicInfo.setArtist(artist);
            musicInfo.setArtistId(artistId);
            musicInfo.setAlbumName(albumName);
            musicInfo.setAlbumThumbUrl(albumThumbUrl);
            musicInfo.setQualityType(qualityType);

            r.add(musicInfo);
        }
        return new CommonResult<>(r, t);
    }
}
