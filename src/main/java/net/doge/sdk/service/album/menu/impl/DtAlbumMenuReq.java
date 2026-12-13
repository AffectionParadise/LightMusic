package net.doge.sdk.service.album.menu.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.infra.http.HttpRequest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DtAlbumMenuReq {
    private static final class Holder {
        static final DtAlbumMenuReq INSTANCE = new DtAlbumMenuReq();
    }

    private DtAlbumMenuReq() {
    }

    public static DtAlbumMenuReq getInstance() {
        return Holder.INSTANCE;
    }

    // 获取专辑照片 API (堆糖)
    private final String GET_ALBUMS_IMG_DT_API = "https://www.duitang.com/napi/vienna/blog/by_album/";

    /**
     * 获取专辑照片链接
     */
    public CommonResult<String> getAlbumImgUrls(NetAlbumInfo albumInfo, int page, int limit, String cursor) {
        String id = albumInfo.getId();
        List<String> imgUrls = new ArrayList<>();
        int total;

        Map<String, Object> params = new HashMap<>();
        params.put("album_id", id);
        params.put("after_id", cursor);
        params.put("limit", limit);
        params.put("_", System.currentTimeMillis());
        String imgInfoBody = HttpRequest.get(GET_ALBUMS_IMG_DT_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(imgInfoBody).getJSONObject("data");
        JSONArray imgs = data.getJSONArray("object_list");
        cursor = data.getString("after");
        total = page * limit;
        if (data.getIntValue("more") == 1) total++;
        else total = (page - 1) * limit + imgs.size();
        for (int i = 0, len = imgs.size(); i < len; i++) {
            JSONObject img = imgs.getJSONObject(i);
            imgUrls.add(img.getJSONObject("photo").getString("path"));
        }

        return new CommonResult<>(imgUrls, total, cursor);
    }
}
