package net.doge.sdk.service.music.rcmd.impl.newmusic;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.playback.AudioQuality;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.provider.kg.KgReqBuilder;
import net.doge.sdk.provider.kg.KgReqOptEnum;
import net.doge.sdk.provider.kg.KgReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.text.StringUtil;

import java.util.*;

public class KgNewMusicReq {
    private static final class Holder {
        static final KgNewMusicReq INSTANCE = new KgNewMusicReq();
    }

    private KgNewMusicReq() {
    }

    public static KgNewMusicReq getInstance() {
        return Holder.INSTANCE;
    }

    // 新歌速递 API (酷狗)
    private final String RECOMMEND_NEW_SONG_KG_API = "http://mobilecdnbj.kugou.com/api/v3/rank/newsong";
    //    private final String RECOMMEND_NEW_SONG_KG_API = "/musicadservice/container/v1/newsong_publish";
    // 首页刷歌 API (酷狗)
    private final String HOME_DISCOVER_SONG_KG_API = "/homediscoverrec/v1/client/home_discover_rec";
    // 每日推荐歌曲 API (酷狗)
    private final String EVERYDAY_SONG_KG_API = "/everyday_song_recommend";
    // 风格歌曲 API (酷狗)
    private final String STYLE_SONG_KG_API = "/everydayrec.service/everyday_style_recommend";
    // 主题歌单歌曲 API (酷狗)
    private final String THEME_PLAYLIST_SONG_KG_API = "/v2/gettheme_songidlist";

    /**
     * 每日推荐歌曲
     */
    public CommonResult<NetMusicInfo> getEverydaySong(int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t;

        Map<KgReqOptEnum, Object> options = KgReqOptsBuilder.androidPost(EVERYDAY_SONG_KG_API);
        Map<String, Object> params = new TreeMap<>();
        params.put("platform", "android");
        params.put("userid", "0");
        String musicInfoBody = SdkCommon.kgRequest(params, null, options)
                .header("x-router", "everydayrec.service.kugou.com")
                .executeAsStr();
        JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
        JSONObject data = musicInfoJson.getJSONObject("data");
        JSONArray songArray = data.getJSONArray("song_list");
        t = songArray.size();
        for (int i = (page - 1) * limit, len = Math.min(songArray.size(), page * limit); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String hash = songJson.getString("hash");
            String songId = songJson.getString("album_audio_id");
            String name = songJson.getString("songname");
            ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
            String artist = songJsonCredits.names;
            String artistId = songJsonCredits.ids;
            String albumName = songJson.getString("album_name");
            String albumId = songJson.getString("album_id");
            Double duration = songJson.getDouble("time_length");
            String mvId = songJson.getString("mv_hash");
            int qualityType = AudioQuality.UNKNOWN;
            if (songJson.getLong("filesize_other") != 0) qualityType = AudioQuality.HR;
            else if (songJson.getLong("filesize_flac") != 0) qualityType = AudioQuality.SQ;
            else if (songJson.getLong("filesize_320") != 0) qualityType = AudioQuality.HQ;
            else if (songJson.getLong("filesize_128") != 0) qualityType = AudioQuality.LQ;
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

            r.add(musicInfo);
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 首页刷歌
     */
    public CommonResult<NetMusicInfo> getHomeDiscoverSong(int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t;

        Map<KgReqOptEnum, Object> options = KgReqOptsBuilder.androidPost(HOME_DISCOVER_SONG_KG_API);
        Map<String, Object> params = new TreeMap<>();
        params.put("module_key", "home_discover_rec");
        params.put("module_id", 1);
        params.put("area_code", 1);
        params.put("platform", "android");
        params.put("userid", 0);
        // 客户端版本号：服务端不下发版本低于约 20489 的内容(静默返回空列表)
        params.put("clientver", 20809);
        String dat = "{\"support\":\"only_song\",\"userid\":0,\"recall_type\":\"song\",\"today_play_num\":0,\"pagesize\":100," +
                "\"go_ky_extra\":[{\"key\":\"network\",\"val\":\"2\"},{\"key\":\"play_mode\",\"val\":\"2\"},{\"key\":\"no_mv_ret\",\"val\":\"1\"}]}";
        String musicInfoBody = SdkCommon.kgRequest(params, dat, options)
                .executeAsStr();
        JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
        JSONObject data = musicInfoJson.getJSONObject("data");
        JSONArray songArray = data.getJSONArray("song_info_list");
        t = songArray.size();
        for (int i = (page - 1) * limit, len = Math.min(songArray.size(), page * limit); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String hash = songJson.getString("hash_128");
            String songId = songJson.getString("album_audio_id");
            String name = songJson.getString("songname");
            ArtistCredits credits = SdkUtil.parseArtists(songJson);
            String artist = credits.names.isEmpty() ? songJson.getString("author_name") : credits.names;
            String artistId = credits.ids;
            String albumName = songJson.getString("album_name");
            String albumId = songJson.getString("ori_album_id");
            Double duration = songJson.getDouble("timelength_128") / 1000;
            int qualityType = AudioQuality.UNKNOWN;
            if (songJson.getLong("filesize_flac") != 0) qualityType = AudioQuality.SQ;
            else if (songJson.getLong("filesize_320") != 0) qualityType = AudioQuality.HQ;
            else if (songJson.getLong("filesize_128") != 0) qualityType = AudioQuality.LQ;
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
            musicInfo.setQualityType(qualityType);

            r.add(musicInfo);
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 华语新歌(接口分页)
     */
    public CommonResult<NetMusicInfo> getRecommendNewSong(String tag, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.NEW_SONG.find(tag);

        String param = entry.value(TagModule.RECOMMEND_NEW_SONG_KG);
        if (StringUtil.notEmpty(param)) {
            Map<String, Object> params = new HashMap<>();
            params.put("version", 9108);
            params.put("type", param);
            params.put("page", page);
            params.put("pagesize", limit);
            String musicInfoBody = HttpRequest.get(RECOMMEND_NEW_SONG_KG_API)
                    .queryParams(params)
                    .executeAsStr();
            JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
            JSONObject data = musicInfoJson.getJSONObject("data");
            t = data.getIntValue("total");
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
                String mvId = songJson.getString("mvhash");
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

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 风格歌曲
     */
    public CommonResult<NetMusicInfo> getStyleSong(String tag, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.NEW_SONG.find(tag);

        String param = entry.value(TagModule.STYLE_SONG_KG);
        if (StringUtil.notEmpty(param)) {
            Map<KgReqOptEnum, Object> options = KgReqOptsBuilder.androidPost(STYLE_SONG_KG_API);
            Map<String, Object> params = new TreeMap<>();
            params.put("tagids", param);
            String musicInfoBody = SdkCommon.kgRequest(params, "{}", options)
                    .executeAsStr();
            JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
            JSONObject data = musicInfoJson.getJSONObject("data");
            JSONArray songArray = data.getJSONArray("song_list");
            t = songArray.size();
            for (int i = (page - 1) * limit, len = Math.min(songArray.size(), page * limit); i < len; i++) {
                JSONObject songJson = songArray.getJSONObject(i);

                String hash = songJson.getString("hash");
                String songId = songJson.getString("album_audio_id");
                String name = songJson.getString("songname");
                ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
                String artist = songJsonCredits.names;
                String artistId = songJsonCredits.ids;
                String albumName = songJson.getString("album_name");
                String albumId = songJson.getString("album_id");
                Double duration = songJson.getDouble("time_length");
                String mvId = songJson.getString("mv_hash");
                int qualityType = AudioQuality.UNKNOWN;
                if (songJson.getLong("filesize_other") != 0) qualityType = AudioQuality.HR;
                else if (songJson.getLong("filesize_flac") != 0) qualityType = AudioQuality.SQ;
                else if (songJson.getLong("filesize_320") != 0) qualityType = AudioQuality.HQ;
                else if (songJson.getLong("filesize_128") != 0) qualityType = AudioQuality.LQ;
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

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 主题歌单歌曲
     */
    public CommonResult<NetMusicInfo> getThemePlaylistSong(String tag, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.NEW_SONG.find(tag);

        String param = entry.value(TagModule.THEME_PLAYLIST_SONG_KG);
        if (StringUtil.notEmpty(param)) {
            Map<KgReqOptEnum, Object> options = KgReqOptsBuilder.androidPost(THEME_PLAYLIST_SONG_KG_API);
            String ct = String.valueOf(System.currentTimeMillis() / 1000);
            String dat = String.format("{\"platform\":\"android\",\"clientver\":%s,\"clienttime\":%s,\"area_code\":1,\"module_id\":1,\"userid\":%s,\"theme_id\":%s}",
                    KgReqBuilder.clientver, ct, KgReqBuilder.userid, param);
            String musicInfoBody = SdkCommon.kgRequest(null, dat, options)
                    .header("x-router", "everydayrec.service.kugou.com")
                    .executeAsStr();
            JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
            JSONObject data = musicInfoJson.getJSONObject("data");
            JSONArray songArray = data.getJSONArray("song_list");
            t = songArray.size();
            for (int i = (page - 1) * limit, len = Math.min(songArray.size(), page * limit); i < len; i++) {
                JSONObject songJson = songArray.getJSONObject(i);

                String hash = songJson.getString("hash");
                String songId = songJson.getString("album_audio_id");
                String name = songJson.getString("songname");
                ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
                String artist = songJsonCredits.names;
                String artistId = songJsonCredits.ids;
                String albumName = songJson.getString("album_name");
                String albumId = songJson.getString("album_id");
                Double duration = songJson.getDouble("time_length");
                String mvId = songJson.getString("mv_hash");
                int qualityType = AudioQuality.UNKNOWN;
                if (songJson.getLong("filesize_other") != 0) qualityType = AudioQuality.HR;
                else if (songJson.getLong("filesize_flac") != 0) qualityType = AudioQuality.SQ;
                else if (songJson.getLong("filesize_320") != 0) qualityType = AudioQuality.HQ;
                else if (songJson.getLong("filesize_128") != 0) qualityType = AudioQuality.LQ;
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

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }
}
