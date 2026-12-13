package net.doge.sdk.service.album.search.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.qq.QqSearchDevice;
import net.doge.sdk.provider.qq.QqSearchType;
import net.doge.sdk.util.SdkUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class QqAlbumSearchReq {
    private static final class Holder {
        static final QqAlbumSearchReq INSTANCE = new QqAlbumSearchReq();
    }

    private QqAlbumSearchReq() {
    }

    public static QqAlbumSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据关键词获取专辑
     */
    public CommonResult<NetAlbumInfo> searchAlbums(String keyword, int page, int limit) {
        List<NetAlbumInfo> r = new ArrayList<>();
        int t;

        String albumInfoBody = SdkCommon.qqSearchRequest(QqSearchDevice.PC, QqSearchType.ALBUM, keyword, page, limit)
                .executeAsStr();
        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
        JSONObject data = albumInfoJson.getJSONObject("req").getJSONObject("data");
        t = data.getJSONObject("meta").getIntValue("sum");
        JSONArray albumArray = data.getJSONObject("body").getJSONObject("album").getJSONArray("list");
        for (int i = 0, len = albumArray.size(); i < len; i++) {
            JSONObject albumJson = albumArray.getJSONObject(i);

            String albumId = albumJson.getString("albumMID");
            String albumName = albumJson.getString("albumName");
            ArtistCredits albumJsonCredits = SdkUtil.parseArtists(albumJson);
            String artist = albumJsonCredits.names;
            String artistId = albumJsonCredits.ids;
            String publishTime = albumJson.getString("publicTime");
            Integer songNum = albumJson.getIntValue("song_count");
            String coverImgThumbUrl = albumJson.getString("albumPic").replaceFirst("http:", "https:").replaceFirst("180x180", "500x500");

            NetAlbumInfo albumInfo = new NetAlbumInfo();
            albumInfo.setSource(NetResourceSource.QQ);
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

//        String albumInfoBody = SdkCommon.qqSearchRequest(QqSearchDevice.MOBILE, QqSearchType.ALBUM, keyword, page, limit)
//                .executeAsStr();
//        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
//        JSONObject data = albumInfoJson.getJSONObject("req").getJSONObject("data");
//        t = data.getJSONObject("meta").getIntValue("sum");
//        JSONArray albumArray = data.getJSONObject("body").getJSONArray("item_album");
//        for (int i = 0, len = albumArray.size(); i < len; i++) {
//            JSONObject albumJson = albumArray.getJSONObject(i);
//
//            String albumId = albumJson.getString("albummid");
//            String albumName = albumJson.getString("name");
//            String artist = SdkUtil.parseArtist(albumJson);
//            String artistId = SdkUtil.parseArtistId(albumJson);
//            String publishTime = albumJson.getString("publish_date");
//            Integer songNum = albumJson.getIntValue("song_num");
//            String coverImgThumbUrl = albumJson.getString("pic").replaceFirst("http:", "https:").replaceFirst("180x180", "500x500");
//
//            NetAlbumInfo albumInfo = new NetAlbumInfo();
//            albumInfo.setSource(NetResourceSource.QQ);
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
//            r.add(albumInfo);
//        }

        return new CommonResult<>(r, t);
    }
}
