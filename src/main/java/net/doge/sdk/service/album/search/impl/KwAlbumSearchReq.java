package net.doge.sdk.service.album.search.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.HtmlUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KwAlbumSearchReq {
    private static final class Holder {
        static final KwAlbumSearchReq INSTANCE = new KwAlbumSearchReq();
    }

    private KwAlbumSearchReq() {
    }

    public static KwAlbumSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 关键词搜索专辑 API (酷我)
    private final String SEARCH_ALBUM_KW_API = "https://kuwo.cn/api/www/search/searchAlbumBykeyWord";

    /**
     * 根据关键词获取专辑
     */
    public CommonResult<NetAlbumInfo> searchAlbums(String keyword, int page, int limit) {
        List<NetAlbumInfo> r = new ArrayList<>();
        int t = 0;

        Map<String, Object> params = new HashMap<>();
        params.put("key", keyword);
        params.put("pn", page);
        params.put("rn", limit);
        params.put("httpsStatus", 1);
        String albumInfoBody = SdkCommon.kwRequest(SEARCH_ALBUM_KW_API)
                .queryParams(params)
                .executeAsStrIfSuccessful();
        if (albumInfoBody != null) {
            JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
            JSONObject data = albumInfoJson.getJSONObject("data");
            t = data.getIntValue("total");
            JSONArray albumArray = data.getJSONArray("albumList");
            for (int i = 0, len = albumArray.size(); i < len; i++) {
                JSONObject albumJson = albumArray.getJSONObject(i);

                String albumId = albumJson.getString("albumid");
                String albumName = HtmlUtil.strip(albumJson.getString("album"));
                ArtistCredits credits = SdkUtil.parseArtists(albumJson);
                String artist = credits.names.replace("&", "、");
                String artistId = credits.ids;
                String publishTime = albumJson.getString("releaseDate");
                String coverImgThumbUrl = albumJson.getString("pic");

                NetAlbumInfo albumInfo = new NetAlbumInfo();
                albumInfo.setSource(NetResourceSource.KW);
                albumInfo.setId(albumId);
                albumInfo.setName(albumName);
                albumInfo.setArtist(artist);
                albumInfo.setArtistId(artistId);
                albumInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                albumInfo.setPublishTime(publishTime);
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
