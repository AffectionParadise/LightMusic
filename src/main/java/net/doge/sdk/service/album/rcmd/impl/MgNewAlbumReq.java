package net.doge.sdk.service.album.rcmd.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MgNewAlbumReq {
    private static final class Holder {
        static final MgNewAlbumReq INSTANCE = new MgNewAlbumReq();
    }

    private MgNewAlbumReq() {
    }

    public static MgNewAlbumReq getInstance() {
        return Holder.INSTANCE;
    }

    // 新碟推荐 API (咪咕)
//    private final String NEW_ALBUM_MG_API = "http://m.music.migu.cn/migu/remoting/cms_list_tag?nid=23854016&pageNo=%s&pageSize=%s&type=2003";
    // 新碟上架 API (咪咕)
    private final String NEW_ALBUM_MG_API = "https://app.c.nf.migu.cn/column/column-info/h5/v2.0";
    // 新专辑榜 API (咪咕)
    private final String NEW_ALBUM_RANK_MG_API = "https://app.c.nf.migu.cn/MIGUM2.0/v1.0/content/querycontentbyId.do";

    /**
     * 新碟推荐(接口分页)
     */
    public CommonResult<NetAlbumInfo> getNewAlbums(int page, int limit) {
        List<NetAlbumInfo> r = new ArrayList<>();
        int t;

//        String albumInfoBody = HttpRequest.get(String.format(NEW_ALBUM_MG_API, page - 1, limit))
//                .referer("https://m.music.migu.cn/")
//                .executeAsStr();
//        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
//        JSONObject data = albumInfoJson.getJSONObject("result");
//        t = data.getIntValue("totalCount");
//        JSONArray albumArray = data.getJSONArray("results");
//        for (int i = 0, len = albumArray.size(); i < len; i++) {
//            JSONObject albumJson = albumArray.getJSONObject(i).getJSONObject("albumData");
//
//            String albumId = albumJson.getString("albumId");
//            String albumName = albumJson.getString("albumName");
//            String[] des = albumJson.getString("albumsDes").split("\\R");
//            String artist = des[1].split("：")[1];
//            String artistId = albumJson.getString("singerId");
//            String publishTime = des[5].split("：")[1];
//            Integer songNum = Integer.parseInt(des[4].split("：")[1]);
//            String coverImgThumbUrl = albumJson.getString("albumsPicUrl");
//
//            NetAlbumInfo albumInfo = new NetAlbumInfo();
//            albumInfo.setSource(NetMusicSource.MG);
//            albumInfo.setId(albumId);
//            albumInfo.setName(albumName);
//            albumInfo.setArtist(artist);
//            albumInfo.setArtistId(artistId);
//            albumInfo.setCoverImgThumbUrl(coverImgThumbUrl);
//            albumInfo.setPublishTime(publishTime);
//            albumInfo.setSongNum(songNum);
//            SdkTasks.loadImage(() -> {
//                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
//                albumInfo.setCoverImgThumb(coverImgThumb);
//            });
//
//            r.add(albumInfo);
//        }
        Map<String, Object> params = new HashMap<>();
        params.put("columnId", 75577835);
        String albumInfoBody = HttpRequest.get(NEW_ALBUM_MG_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
        JSONObject data = albumInfoJson.getJSONObject("data").getJSONObject("columnInfo");
        t = data.getIntValue("contentsCount");
        JSONArray albumArray = data.getJSONArray("contents");
        for (int i = (page - 1) * limit, len = Math.min(albumArray.size(), page * limit); i < len; i++) {
            JSONObject outer = albumArray.getJSONObject(i);
            // 过滤不是专辑的部分
            if (outer.getIntValue("relationType") != 4003) continue;
            JSONObject albumJson = outer.getJSONObject("objectInfo");

            String albumId = albumJson.getString("albumId");
            String albumName = albumJson.getString("title");
            ArtistCredits albumJsonCredits = SdkUtil.parseArtists(albumJson);
            String artist = albumJsonCredits.names;
            String artistId = albumJsonCredits.ids;
            String publishTime = albumJson.getString("publishDate");
            Integer songNum = albumJson.getIntValue("totalCount");
            JSONArray imgItems = albumJson.getJSONArray("imgItems");
            String coverImgThumbUrl = JsonUtil.isEmpty(imgItems) ? null : JsonUtil.findObject(imgItems, "imgSizeType", "03").getString("img");

            NetAlbumInfo albumInfo = new NetAlbumInfo();
            albumInfo.setSource(NetResourceSource.MG);
            albumInfo.setId(albumId);
            albumInfo.setName(albumName);
            albumInfo.setArtist(artist);
            albumInfo.setArtistId(artistId);
            albumInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            albumInfo.setPublishTime(publishTime);
            albumInfo.setSongNum(songNum);
            SdkTasks.loadImage(albumInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                albumInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(albumInfo);
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 新专辑榜(程序分页)
     */
    public CommonResult<NetAlbumInfo> getNewAlbumsRank(int page, int limit) {
        List<NetAlbumInfo> r = new ArrayList<>();
        int t = 0;

        Map<String, Object> params = new HashMap<>();
        params.put("columnId", 23218151);
        String albumInfoBody = HttpRequest.get(NEW_ALBUM_RANK_MG_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
        JSONObject data = albumInfoJson.getJSONObject("columnInfo");
        if (JsonUtil.notEmpty(data)) {
            t = data.getIntValue("contentsCount");
            JSONArray albumArray = data.getJSONArray("contents");
            for (int i = (page - 1) * limit, len = Math.min(albumArray.size(), page * limit); i < len; i++) {
                JSONObject albumJson = albumArray.getJSONObject(i).getJSONObject("objectInfo");

                String albumId = albumJson.getString("albumId");
                String albumName = albumJson.getString("title");
                ArtistCredits albumJsonCredits = SdkUtil.parseArtists(albumJson);
                String artist = albumJsonCredits.names;
                String artistId = albumJsonCredits.ids;
                String publishTime = albumJson.getString("publishTime");
                Integer songNum = albumJson.getIntValue("totalCount");
                JSONArray imgItems = albumJson.getJSONArray("imgItems");
                String coverImgThumbUrl = JsonUtil.findObject(imgItems, "imgSizeType", "03").getString("img");

                NetAlbumInfo albumInfo = new NetAlbumInfo();
                albumInfo.setSource(NetResourceSource.MG);
                albumInfo.setId(albumId);
                albumInfo.setName(albumName);
                albumInfo.setArtist(artist);
                albumInfo.setArtistId(artistId);
                albumInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                albumInfo.setPublishTime(publishTime);
                albumInfo.setSongNum(songNum);
                SdkTasks.loadImage(albumInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    albumInfo.setCoverImgThumb(coverImgThumb);
                });

                r.add(albumInfo);
            }
        }
        return new CommonResult<>(r, t);
    }
}
