package net.doge.sdk.service.music.search.impl.musicsearch;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.playback.AudioQuality;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.provider.mg.MgSearchType;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.json.JsonUtil;

import java.util.ArrayList;
import java.util.List;

public class MgMusicSearchReq {
    private static final class Holder {
        static final MgMusicSearchReq INSTANCE = new MgMusicSearchReq();
    }

    private MgMusicSearchReq() {
    }

    public static MgMusicSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 关键词搜索歌曲 API (咪咕)
//    private final String SEARCH_MUSIC_MG_API = "https://m.music.migu.cn/migu/remoting/scr_search_tag?type=2&keyword=%s&pgc=%s&rows=%s";
    // 关键词搜索歌曲 API (搜歌词) (咪咕)
//    private final String SEARCH_MUSIC_BY_LYRIC_MG_API = "https://m.music.migu.cn/migu/remoting/scr_search_tag?type=7&keyword=%s&pgc=%s&rows=%s";

    /**
     * 根据关键词获取歌曲
     */
    public CommonResult<NetMusicInfo> searchMusic(String keyword, int page, int limit) {
        //            List<NetMusicInfo> r = new LinkedList<>();
//            Integer t = 0;
//
//            String musicInfoBody = HttpRequest.get(String.format(SEARCH_MUSIC_MG_API, encodedKeyword, page, limit))
//                    .referer("https://m.music.migu.cn/")
//                    .executeAsync()
//                    .body();
//            JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
//            t = musicInfoJson.getIntValue("pgt");
//            JSONArray songArray = musicInfoJson.getJSONArray("musics");
//            if (JsonUtil.notEmpty(songArray)) {
//                for (int i = 0, len = songArray.size(); i < len; i++) {
//                    JSONObject songJson = songArray.getJSONObject(i);
//
//                    String songId = songJson.getString("copyrightId");
//                    String songName = songJson.getString("songName");
//                    String artist = songJson.getString("singerName").replace(", ", "、");
//                    String artistId = songJson.getString("singerId").split(", ")[0];
//                    String albumName = songJson.getString("albumName");
//                    String albumId = songJson.getString("albumId");
//                    String mvId = songJson.getString("mvCopyrightId");
//
//                    NetMusicInfo musicInfo = new NetMusicInfo();
//                    musicInfo.setSource(NetMusicSource.MG);
//                    musicInfo.setId(songId);
//                    musicInfo.setName(songName);
//                    musicInfo.setArtist(artist);
//                    musicInfo.setArtistId(artistId);
//                    musicInfo.setAlbumName(albumName);
//                    musicInfo.setAlbumId(albumId);
//                    musicInfo.setMvId(mvId);
//
//                    r.add(musicInfo);
//                }
//            }
//
//            return new CommonResult<>(r, t);
        List<NetMusicInfo> r = new ArrayList<>();
        int t;

        String musicInfoBody = SdkCommon.mgSearchRequest(MgSearchType.SONG, keyword, page, limit)
                .executeAsStr();
        JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
        JSONObject data = musicInfoJson.getJSONObject("songResultData");
        t = data.getIntValue("totalCount");
        JSONArray songArray = data.getJSONArray("resultList");
        if (JsonUtil.notEmpty(songArray)) {
            for (int i = 0, len = songArray.size(); i < len; i++) {
                JSONArray innerArray = songArray.getJSONArray(i);
                for (int j = 0, size = innerArray.size(); j < size; j++) {
                    JSONObject songJson = innerArray.getJSONObject(j);

                    String songId = songJson.getString("copyrightId");
                    String songName = songJson.getString("songName");
                    ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
                    String artist = songJsonCredits.names;
                    String artistId = songJsonCredits.ids;
                    String albumName = songJson.getString("album");
                    String albumId = songJson.getString("albumId");
                    double duration = songJson.getDouble("duration");
                    String mvId = songJson.getString("mvId");
                    int qualityType = AudioQuality.UNKNOWN;
                    JSONArray audioFormats = songJson.getJSONArray("audioFormats");
                    for (int k = audioFormats.size() - 1; k >= 0; k--) {
                        String formatType = audioFormats.getJSONObject(k).getString("formatType");
                        if ("ZQ24".equals(formatType)) qualityType = AudioQuality.HR;
                        else if ("SQ".equals(formatType)) qualityType = AudioQuality.SQ;
                        else if ("HQ".equals(formatType)) qualityType = AudioQuality.HQ;
                        else if ("PQ".equals(formatType)) qualityType = AudioQuality.LQ;
                        if (qualityType != AudioQuality.UNKNOWN) break;
                    }
                    String albumThumbUrl = TrackCover.migu(songJson);

                    NetMusicInfo musicInfo = new NetMusicInfo();
                    musicInfo.setSource(NetResourceSource.MG);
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

    /**
     * 根据歌词关键词获取歌曲
     */
    public CommonResult<NetMusicInfo> searchMusicByLyric(String keyword, int page, int limit) {
        //            List<NetMusicInfo> r = new LinkedList<>();
//            Integer t = 0;
//
//            String musicInfoBody = HttpRequest.get(String.format(SEARCH_MUSIC_BY_LYRIC_MG_API, encodedKeyword, page, limit))
//                    .referer("https://m.music.migu.cn/")
//                    .executeAsync()
//                    .body();
//            JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
//            t = musicInfoJson.getIntValue("pgt");
//            JSONArray songArray = musicInfoJson.getJSONArray("songs");
//            if (JsonUtil.notEmpty(songArray)) {
//                for (int i = 0, len = songArray.size(); i < len; i++) {
//                    JSONObject songJson = songArray.getJSONObject(i);
//
//                    String songId = songJson.getString("copyrightId");
//                    String songName = songJson.getString("songName");
//                    String artist = songJson.getString("singerName").replace(", ", "、");
//                    String artistId = songJson.getString("singerId").split(", ")[0];
//                    String albumName = songJson.getString("albumName");
//                    String albumId = songJson.getString("albumId");
//                    String mvId = songJson.getString("mvCopyrightId");
//
//                    NetMusicInfo musicInfo = new NetMusicInfo();
//                    musicInfo.setSource(NetMusicSource.MG);
//                    musicInfo.setId(songId);
//                    musicInfo.setName(songName);
//                    musicInfo.setArtist(artist);
//                    musicInfo.setArtistId(artistId);
//                    musicInfo.setAlbumName(albumName);
//                    musicInfo.setAlbumId(albumId);
//                    musicInfo.setMvId(mvId);
//
//                    r.add(musicInfo);
//                }
//            }
//
//            return new CommonResult<>(r, t);
        List<NetMusicInfo> r = new ArrayList<>();
        int t;

        String musicInfoBody = SdkCommon.mgSearchRequest(MgSearchType.LYRIC, keyword, page, limit)
                .executeAsStr();
        JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
        JSONObject data = musicInfoJson.getJSONObject("lyricResultData");
        t = data.getIntValue("totalCount");
        JSONArray songArray = data.getJSONArray("result");
        if (JsonUtil.notEmpty(songArray)) {
            for (int i = 0, len = songArray.size(); i < len; i++) {
                JSONObject songJson = songArray.getJSONObject(i);

                String songId = songJson.getString("copyrightId");
                String songName = songJson.getString("songName");
                ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
                String artist = songJsonCredits.names;
                String artistId = songJsonCredits.ids;
                String albumName = songJson.getString("album");
                String albumId = songJson.getString("albumId");
                Double duration = songJson.getDouble("duration");
                String mvId = songJson.getString("mvId");
                int qualityType = AudioQuality.UNKNOWN;
                JSONArray audioFormats = songJson.getJSONArray("audioFormats");
                for (int k = audioFormats.size() - 1; k >= 0; k--) {
                    String formatType = audioFormats.getJSONObject(k).getString("formatType");
                    if ("ZQ24".equals(formatType)) qualityType = AudioQuality.HR;
                    else if ("SQ".equals(formatType)) qualityType = AudioQuality.SQ;
                    else if ("HQ".equals(formatType)) qualityType = AudioQuality.HQ;
                    else if ("PQ".equals(formatType)) qualityType = AudioQuality.LQ;
                    if (qualityType != AudioQuality.UNKNOWN) break;
                }
                String lyricMatch = songJson.getString("multiLyricStr").replace("\n", " / ");
                String albumThumbUrl = TrackCover.migu(songJson);

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.MG);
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
                musicInfo.setLyricMatch(lyricMatch);

                r.add(musicInfo);
            }
        }

        return new CommonResult<>(r, t);
    }
}
