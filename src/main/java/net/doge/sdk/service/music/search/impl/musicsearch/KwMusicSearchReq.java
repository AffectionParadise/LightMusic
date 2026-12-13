package net.doge.sdk.service.music.search.impl.musicsearch;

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

public class KwMusicSearchReq {
    private static final class Holder {
        static final KwMusicSearchReq INSTANCE = new KwMusicSearchReq();
    }

    private KwMusicSearchReq() {
    }

    public static KwMusicSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 关键词搜索歌曲 API (酷我)
//    private final String SEARCH_MUSIC_KW_API = "https://kuwo.cn/api/www/search/searchMusicBykeyWord?key=%s&pn=%s&rn=%s&reqId=a52ed540-2fb5-11ee-bba2-0d6f963952a7&plat=web_www&from=&httpsStatus=1";
    private final String SEARCH_MUSIC_KW_API = "https://search.kuwo.cn/r.s";

    /**
     * 根据关键词获取歌曲
     */
    public CommonResult<NetMusicInfo> searchMusic(String keyword, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;

        // 先对关键词编码，避免特殊符号的干扰
//            HttpResponse resp = SdkCommon.kwRequest(String.format(SEARCH_MUSIC_KW_API, encodedKeyword, page, limit)).executeAsync();
//            // 有时候请求会崩，先判断是否请求成功
//            if (resp.isSuccessful()) {
//                String musicInfoBody = resp.body();
//                JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
//                JSONObject data = musicInfoJson.getJSONObject("data");
//                if (JsonUtil.notEmpty(data)) {
//                    t = data.getIntValue("total");
//                    JSONArray songArray = data.getJSONArray("list");
//                    if (JsonUtil.notEmpty(songArray)) {
//                        for (int i = 0, len = songArray.size(); i < len; i++) {
//                            JSONObject songJson = songArray.getJSONObject(i);
//
//                            String songId = songJson.getString("rid");
//                            String songName = StringUtil.removeHTMLLabel(songJson.getString("name"));
//                            String artist = StringUtil.removeHTMLLabel(songJson.getString("artist")).replace("&", "、");
//                            String artistId = songJson.getString("artistid");
//                            String albumName = StringUtil.removeHTMLLabel(songJson.getString("album"));
//                            String albumId = songJson.getString("albumid");
//                            Double duration = songJson.getDouble("duration");
//                            String mvId = songJson.getIntValue("hasmv") == 0 ? "" : songId;
//
//                            NetMusicInfo musicInfo = new NetMusicInfo();
//                            musicInfo.setSource(NetMusicSource.KW);
//                            musicInfo.setId(songId);
//                            musicInfo.setName(songName);
//                            musicInfo.setArtist(artist);
//                            musicInfo.setArtistId(artistId);
//                            musicInfo.setAlbumName(albumName);
//                            musicInfo.setAlbumId(albumId);
//                            musicInfo.setDuration(duration);
//                            musicInfo.setMvId(mvId);
//
//                            r.add(musicInfo);
//                        }
//                    }
//                }
//            }
        Map<String, Object> params = new HashMap<>();
        params.put("client", "kt");
        params.put("all", keyword);
        params.put("pn", page - 1);
        params.put("rn", limit);
        params.put("uid", 794762570);
        params.put("ver", "kwplayer_ar_9.2.2.1");
        params.put("vipver", 1);
        params.put("show_copyright_off", 1);
        params.put("newver", 1);
        params.put("ft", "music");
        params.put("cluster", 0);
        params.put("strategy", 2012);
        params.put("encoding", "utf8");
        params.put("rformat", "json");
        params.put("vermerge", 1);
        params.put("mobi", 1);
        params.put("issubtitle", 1);
        String musicInfoBody = HttpRequest.get(SEARCH_MUSIC_KW_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
        if (JsonUtil.notEmpty(musicInfoJson)) {
            t = musicInfoJson.getIntValue("TOTAL");
            JSONArray songArray = musicInfoJson.getJSONArray("abslist");
            if (JsonUtil.notEmpty(songArray)) {
                for (int i = 0, len = songArray.size(); i < len; i++) {
                    JSONObject songJson = songArray.getJSONObject(i);

                    String songId = songJson.getString("DC_TARGETID");
                    String songName = songJson.getString("SONGNAME");
                    ArtistCredits credits = SdkUtil.parseArtists(songJson);
                    String artist = credits.names.replace("&", "、");
                    String artistId = credits.ids;
                    String albumName = songJson.getString("ALBUM");
                    String albumId = songJson.getString("ALBUMID");
                    Double duration = songJson.getDouble("DURATION");
                    String mvId = songJson.getIntValue("MVFLAG") == 0 ? "" : songId;
                    String mInfo = songJson.getString("N_MINFO");
                    int qualityType = AudioQuality.UNKNOWN;
                    if (mInfo.contains("bitrate:4000")) qualityType = AudioQuality.HR;
                    else if (mInfo.contains("bitrate:2000")) qualityType = AudioQuality.SQ;
                    else if (mInfo.contains("bitrate:320")) qualityType = AudioQuality.HQ;
                    else if (mInfo.contains("bitrate:128")) qualityType = AudioQuality.LQ;
                    String albumThumbUrl = TrackCover.kuwo(songJson);

                    NetMusicInfo musicInfo = new NetMusicInfo();
                    musicInfo.setSource(NetResourceSource.KW);
                    musicInfo.setId(songId);
                    musicInfo.setName(songName);
                    musicInfo.setArtist(artist);
                    musicInfo.setArtistId(artistId);
                    musicInfo.setAlbumName(albumName);
                    musicInfo.setAlbumId(albumId);
                    musicInfo.setAlbumThumbUrl(albumThumbUrl);
                    musicInfo.setDuration(duration);
                    musicInfo.setMvId(mvId);
                    musicInfo.setQualityType(qualityType);

                    r.add(musicInfo);
                }
            }
        }

        return new CommonResult<>(r, t);
    }
}
