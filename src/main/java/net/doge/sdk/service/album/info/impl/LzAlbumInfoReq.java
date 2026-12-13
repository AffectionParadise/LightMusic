package net.doge.sdk.service.album.info.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import org.jsoup.Jsoup;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

public class LzAlbumInfoReq {
    private static final class Holder {
        static final LzAlbumInfoReq INSTANCE = new LzAlbumInfoReq();
    }

    private LzAlbumInfoReq() {
    }

    public static LzAlbumInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 专辑歌曲 API (李志)
    private final String ALBUM_SONGS_LZ_API = "https://www.lizhinb.com/gequ/";

    /**
     * 根据专辑 id 补全专辑信息(包括封面图、描述)
     */
    public void fillAlbumInfo(NetAlbumInfo albumInfo) {
        SdkTasks.loadImage(() -> albumInfo.setCoverImg(SdkUtil.getImageFromUrl(albumInfo.getCoverImgThumbUrl())));
        if (albumInfo.getDescription() == null) albumInfo.setDescription("");
    }

    /**
     * 根据专辑 id 获取里面歌曲的粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInAlbum(NetAlbumInfo albumInfo, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;
        String id = albumInfo.getId();

        if (id == null || !id.matches("[a-zA-Z0-9_-]+")) return new CommonResult<>(res, 0);
        String api = "https://www.lizhinb.com/api/v1/music/albums";
        // 老收藏存的是数字编号，新版详情页以专辑 slug 定位。
        if (id.matches("[0-9]+")) {
            String catalog = HttpRequest.get(api).queryParam("per_page", 100)
                    .executeAsStrIfSuccessful();
            if (catalog != null) {
                JSONArray albums = JSONObject.parseObject(catalog).getJSONArray("items");
                if (albums != null) for (int i = 0; i < albums.size(); i++) {
                    JSONObject album = albums.getJSONObject(i);
                    if (id.equals(album.getString("id"))) {
                        id = album.getString("slug");
                        break;
                    }
                }
            }
        }
        String body = HttpRequest.get(api + "/" + id).executeAsStrIfSuccessful();
        JSONArray songArray;
        if (body != null && body.trim().startsWith("{")) {
            songArray = JSONObject.parseObject(body).getJSONArray("tracks");
        } else {
            String html = HttpRequest.get(ALBUM_SONGS_LZ_API).executeAsStr();
            Elements article = Jsoup.parse(html).select(".oa-album-card[data-album-id=\"" + id + "\"]");
            songArray = JSONArray.parseArray(article.attr("data-tracks"));
        }
        if (songArray == null) return new CommonResult<>(res, 0);
        total = songArray.size();
        for (int i = (page - 1) * limit, len = Math.min(songArray.size(), page * limit); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String songId = songJson.getString(songJson.containsKey("id") ? "id" : "track_id");
            String name = songJson.getString("title");
            String artist = songJson.containsKey("artist") ? songJson.getString("artist") : albumInfo.getArtist();
            double duration = songJson.getDoubleValue("seconds");
            String albumName = songJson.getString("album");
            String albumId = id;
            String albumThumbUrl = TrackCover.first(songJson, "image", "cover_url");
            albumThumbUrl = TrackCover.fallback(albumThumbUrl, albumInfo.getCoverImgThumbUrl(), albumInfo.getCoverImgUrl());

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.LZ);
            musicInfo.setId(songId);
            musicInfo.setName(name);
            musicInfo.setArtist(artist);
            musicInfo.setDuration(duration);
            musicInfo.setAlbumName(albumName);
            musicInfo.setAlbumId(albumId);
            musicInfo.setAlbumThumbUrl(albumThumbUrl);

            res.add(musicInfo);
        }

        return new CommonResult<>(res, total);
    }
}
