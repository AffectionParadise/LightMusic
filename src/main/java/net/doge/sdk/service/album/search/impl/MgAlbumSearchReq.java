package net.doge.sdk.service.album.search.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.mg.MgSearchType;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class MgAlbumSearchReq {
    private static final class Holder {
        static final MgAlbumSearchReq INSTANCE = new MgAlbumSearchReq();
    }

    private MgAlbumSearchReq() {
    }

    public static MgAlbumSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据关键词获取专辑
     */
    public CommonResult<NetAlbumInfo> searchAlbums(String keyword, int page, int limit) {
        List<NetAlbumInfo> r = new ArrayList<>();
        int t;

        String albumInfoBody = SdkCommon.mgSearchRequest(MgSearchType.ALBUM, keyword, page, limit)
                .executeAsStr();
        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody).getJSONObject("albumResultData");
        t = albumInfoJson.getIntValue("totalCount");
        JSONArray albumArray = albumInfoJson.getJSONArray("result");
        if (JsonUtil.notEmpty(albumArray)) {
            for (int i = 0, len = albumArray.size(); i < len; i++) {
                JSONObject albumJson = albumArray.getJSONObject(i);

                String albumId = albumJson.getString("id");
                String albumName = albumJson.getString("name");
                ArtistCredits credits = SdkUtil.parseArtists(albumJson);
                String artist = credits.names;
                String artistId = credits.ids;
//                    String artistId = SdkUtil.parseArtistId(albumJson);
                String publishTime = albumJson.getString("publishDate");
//                    Integer songNum = albumJson.getIntValue("songNum");
                JSONArray imgItems = albumJson.getJSONArray("imgItems");
                String coverImgThumbUrl = JsonUtil.isEmpty(imgItems) ? null : JsonUtil.findObject(imgItems, "imgSizeType", "03").getString("img");

                NetAlbumInfo albumInfo = new NetAlbumInfo();
                albumInfo.setSource(NetResourceSource.MG);
                albumInfo.setId(albumId);
                albumInfo.setName(albumName);
                albumInfo.setArtist(artist);
                albumInfo.setArtistId(artistId);
//                    albumInfo.setArtistId(artistId);
                albumInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                albumInfo.setPublishTime(publishTime);
//                    albumInfo.setSongNum(songNum);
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
