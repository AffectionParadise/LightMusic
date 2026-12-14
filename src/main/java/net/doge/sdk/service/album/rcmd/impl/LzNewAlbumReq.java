package net.doge.sdk.service.album.rcmd.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.core.text.StringUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LzNewAlbumReq {
    private static final class Holder {
        static final LzNewAlbumReq INSTANCE = new LzNewAlbumReq();
    }

    private LzNewAlbumReq() {
    }

    public static LzNewAlbumReq getInstance() {
        return Holder.INSTANCE;
    }

    // 专辑 API (李志)
    private final String ALBUM_LZ_API = "https://www.lizhinb.com/api/v1/music/albums";

    /**
     * 专辑
     */
    public CommonResult<NetAlbumInfo> getAlbums(int page, int limit) {
        List<NetAlbumInfo> r = new ArrayList<>();

        Map<String, Object> params = new HashMap<>();
        params.put("per_page", limit);
        params.put("page", page);
        String albumInfoBody = HttpRequest.get(ALBUM_LZ_API)
                .queryParams(params)
                .executeAsStrIfSuccessful();
        if (albumInfoBody == null || !JsonUtil.isValidObject(albumInfoBody)) return CommonResult.create();
        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
        int t = albumInfoJson.getIntValue("total");
        JSONArray albumArray = albumInfoJson.getJSONArray("items");
        if (JsonUtil.isEmpty(albumArray)) return new CommonResult<>(r, t);
        for (int i = 0, len = albumArray.size(); i < len; i++) {
            JSONObject albumJson = albumArray.getJSONObject(i);

            String id = albumJson.getString("slug");
            String name = albumJson.getString("title");
            String artist = albumJson.getString("artist");
            String coverImgUrl = albumJson.getString("image");
            String coverImgThumbUrl = coverImgUrl;
            String description = albumJson.getString("description");
            String publishTime = albumJson.getString("year");
            Integer songNum = albumJson.getInteger("trackCount");

            NetAlbumInfo albumInfo = new NetAlbumInfo();
            albumInfo.setSource(NetResourceSource.LZ);
            albumInfo.setId(id);
            albumInfo.setName(name);
            albumInfo.setArtist(artist);
            albumInfo.setCoverImgUrl(coverImgUrl);
            albumInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            albumInfo.setDescription(description);
            albumInfo.setPublishTime(publishTime);
            albumInfo.setSongNum(songNum);
            if (StringUtil.notEmpty(coverImgThumbUrl)) SdkTasks.loadImage(albumInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                albumInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(albumInfo);
        }
        return new CommonResult<>(r, t);
    }
}
