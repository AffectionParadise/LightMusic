package net.doge.sdk.service.album.search.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.infra.http.constant.Method;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.core.time.TimeUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class NcAlbumSearchReq {
    private static final class Holder {
        static final NcAlbumSearchReq INSTANCE = new NcAlbumSearchReq();
    }

    private NcAlbumSearchReq() {
    }

    public static NcAlbumSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 关键词搜索专辑 API (网易云)
    private final String CLOUD_SEARCH_NC_API = "https://interface.music.163.com/eapi/cloudsearch/pc";

    /**
     * 根据关键词获取专辑
     */
    public CommonResult<NetAlbumInfo> searchAlbums(String keyword, int page, int limit) {
        List<NetAlbumInfo> r = new ArrayList<>();
        int t = 0;

        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.eapi("/api/cloudsearch/pc");
        String albumInfoBody = SdkCommon.ncRequest(Method.POST, CLOUD_SEARCH_NC_API,
                        String.format("{\"s\":\"%s\",\"type\":10,\"offset\":%s,\"limit\":%s,\"total\":true}", keyword, (page - 1) * limit, limit), options)
                .executeAsStr();
        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
        JSONObject result = albumInfoJson.getJSONObject("result");
        JSONArray albumArray = result.getJSONArray("albums");
        if (JsonUtil.notEmpty(albumArray)) {
            t = result.getIntValue("albumCount");
            for (int i = 0, len = albumArray.size(); i < len; i++) {
                JSONObject albumJson = albumArray.getJSONObject(i);

                String albumId = albumJson.getString("id");
                String albumName = albumJson.getString("name");
                ArtistCredits albumJsonCredits = SdkUtil.parseArtists(albumJson);
                String artist = albumJsonCredits.names;
                String artistId = albumJsonCredits.ids;
                String publishTime = TimeUtil.msToDate(albumJson.getLong("publishTime"));
                Integer songNum = albumJson.getIntValue("size");
                String coverImgThumbUrl = albumJson.getString("picUrl");

                NetAlbumInfo albumInfo = new NetAlbumInfo();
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
