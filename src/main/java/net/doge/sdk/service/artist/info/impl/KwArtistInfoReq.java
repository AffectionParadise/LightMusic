package net.doge.sdk.service.artist.info.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.playback.AudioQuality;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.net.UrlUtil;
import net.doge.util.core.text.HtmlUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KwArtistInfoReq {
    private static final class Holder {
        static final KwArtistInfoReq INSTANCE = new KwArtistInfoReq();
    }

    private KwArtistInfoReq() {
    }

    public static KwArtistInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌手信息 API (酷我)
    private final String ARTIST_DETAIL_KW_API = "https://kuwo.cn/api/www/artist/artist";
    // 歌手歌曲 API (酷我)
    private final String ARTIST_SONGS_KW_API = "https://kuwo.cn/api/www/artist/artistMusic";

    /**
     * 根据歌手 id 预加载歌手信息
     */
    public void preloadArtistInfo(NetArtistInfo artistInfo) {
        SdkTasks.loadImage(() -> {
            BufferedImage coverImgThumb = SdkUtil.extractCover(artistInfo.getCoverImgThumbUrl());
            if (coverImgThumb == null)
                coverImgThumb = SdkUtil.extractCover(artistInfo.getCoverImgUrl().replaceFirst("/300/", "/0/"));
            artistInfo.setCoverImgThumb(coverImgThumb);
        });
    }

    /**
     * 根据歌手 id 获取歌手
     */
    public CommonResult<NetArtistInfo> getArtistInfo(String id) {
        List<NetArtistInfo> res = new ArrayList<>();
        Integer t = 1;

        String artistInfoBody = buildArtistDetailRequest(id)
                .executeAsStr();
        JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
        JSONObject artistJson = artistInfoJson.getJSONObject("data");

        String artistId = artistJson.getString("id");
        String name = artistJson.getString("name");
        String coverImgThumbUrl = artistJson.getString("pic300");
        Integer songNum = artistJson.getIntValue("musicNum");
        Integer albumNum = artistJson.getIntValue("albumNum");
        Integer mvNum = artistJson.getIntValue("mvNum");

        NetArtistInfo artistInfo = new NetArtistInfo();
        artistInfo.setSource(NetResourceSource.KW);
        artistInfo.setId(artistId);
        artistInfo.setName(name);
        artistInfo.setSongNum(songNum);
        artistInfo.setAlbumNum(albumNum);
        artistInfo.setMvNum(mvNum);
        artistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
        SdkTasks.loadImage(() -> {
            BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
            artistInfo.setCoverImgThumb(coverImgThumb);
        });

        res.add(artistInfo);

        return new CommonResult<>(res, t);
    }

    /**
     * 根据歌手 id 补全歌手信息(包括封面图、描述)
     */
    public void fillArtistInfo(NetArtistInfo artistInfo) {
        String id = artistInfo.getId();
        String artistInfoBody = buildArtistDetailRequest(id)
                .executeAsStr();
        JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
        JSONObject data = artistInfoJson.getJSONObject("data");

        String description = HtmlUtil.strip(data.getString("info"));
        String coverImgUrl = data.getString("pic300");

        if (!artistInfo.hasCoverImgUrl()) artistInfo.setCoverImgUrl(coverImgUrl);
        SdkTasks.loadImage(() -> artistInfo.setCoverImg(SdkUtil.getImageFromUrl(coverImgUrl)));
        artistInfo.setDescription(description);
        if (!artistInfo.hasSongNum()) artistInfo.setSongNum(data.getIntValue("musicNum"));
        if (!artistInfo.hasAlbumNum()) artistInfo.setAlbumNum(data.getIntValue("albumNum"));
        if (!artistInfo.hasMvNum()) artistInfo.setMvNum(data.getIntValue("mvNum"));
    }

    /**
     * 根据歌手 id 获取里面歌曲的粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInArtist(NetArtistInfo artistInfo, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        String id = artistInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("artistid", id);
        params.put("pn", page);
        params.put("rn", limit);
        params.put("httpsStatus", 1);
        String artistInfoBody = SdkCommon.kwRequest(ARTIST_SONGS_KW_API)
                .queryParams(params)
                .referer("https://kuwo.cn/singer_detail/" + UrlUtil.encodeAll(id))
                .executeAsStr();
        JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
        JSONObject data = artistInfoJson.getJSONObject("data");
        total = data.getIntValue("total");
        JSONArray songArray = data.getJSONArray("list");
        for (int i = 0, len = songArray.size(); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String songId = songJson.getString("rid");
            // 酷我歌名中可能含有 HTML 标签，先去除
            String name = HtmlUtil.strip(songJson.getString("name"));
            ArtistCredits credits = SdkUtil.parseArtists(songJson);
            String artist = credits.names.replace("&", "、");
            String artistId = credits.ids;
            String albumName = songJson.getString("album");
            String albumId = songJson.getString("albumid");
            Double duration = songJson.getDouble("duration");
            String mvId = songJson.getIntValue("hasmv") == 0 ? "" : songId;
            int qualityType;
            if (songJson.getBoolean("hasLossless")) qualityType = AudioQuality.SQ;
            else qualityType = AudioQuality.HQ;
            String albumThumbUrl = TrackCover.kuwo(songJson);

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.KW);
            musicInfo.setId(songId);
            musicInfo.setName(name);
            musicInfo.setArtistId(artistId);
            musicInfo.setArtist(artist);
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

    private HttpRequest buildArtistDetailRequest(String id) {
        Map<String, Object> params = new HashMap<>();
        params.put("artistid", id);
        params.put("httpsStatus", 1);
        return SdkCommon.kwRequest(ARTIST_DETAIL_KW_API)
                .queryParams(params);
    }
}
