package net.doge.sdk.service.artist.rcmd.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MgArtistListReq {
    private static final class Holder {
        static final MgArtistListReq INSTANCE = new MgArtistListReq();
    }

    private MgArtistListReq() {
    }

    public static MgArtistListReq getInstance() {
        return Holder.INSTANCE;
    }

    // 来电新声榜 API (咪咕)
    private final String ARTIST_LIST_MG_API = "https://app.c.nf.migu.cn/MIGUM2.0/v1.0/content/querycontentbyId.do";
    // 来电唱作榜 API (咪咕)
    private final String ARTIST_LIST_MG_API_2 = "https://app.c.nf.migu.cn/MIGUM2.0/v1.0/content/querycontentbyId.do";
    // 分类歌手 API (咪咕)
    private final String CAT_ARTIST_LIST_MG_API = "http://app.c.nf.migu.cn/pc/bmw/singer-index/list/v1.0";

    /**
     * 来电新声榜
     */
    public CommonResult<NetArtistInfo> getArtistRank(int page, int limit) {
        List<NetArtistInfo> r = new ArrayList<>();
        int t = 0;

        Map<String, Object> params = new HashMap<>();
        params.put("columnId", 22425062);
        String artistInfoBody = HttpRequest.get(ARTIST_LIST_MG_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
        JSONObject data = artistInfoJson.getJSONObject("columnInfo");
        if (JsonUtil.notEmpty(data)) {
            t = data.getIntValue("contentsCount");
            JSONArray artistArray = data.getJSONArray("contents");
            for (int i = (page - 1) * limit, len = Math.min(artistArray.size(), page * limit); i < len; i++) {
                JSONObject artistJson = artistArray.getJSONObject(i).getJSONObject("objectInfo");

                String artistId = artistJson.getString("singerId");
                String artistName = artistJson.getString("singer");
                String coverImgThumbUrl = artistJson.getJSONArray("imgs").getJSONObject(0).getString("img");

                NetArtistInfo artistInfo = new NetArtistInfo();
                artistInfo.setSource(NetResourceSource.MG);
                artistInfo.setId(artistId);
                artistInfo.setName(artistName);
                artistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                SdkTasks.loadImage(artistInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    artistInfo.setCoverImgThumb(coverImgThumb);
                });

                r.add(artistInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 来电唱作榜
     */
    public CommonResult<NetArtistInfo> getArtistRank2(int page, int limit) {
        List<NetArtistInfo> r = new ArrayList<>();
        int t = 0;

        Map<String, Object> params = new HashMap<>();
        params.put("columnId", 22425072);
        String artistInfoBody = HttpRequest.get(ARTIST_LIST_MG_API_2)
                .queryParams(params)
                .executeAsStr();
        JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
        JSONObject data = artistInfoJson.getJSONObject("columnInfo");
        if (JsonUtil.notEmpty(data)) {
            t = data.getIntValue("contentsCount");
            JSONArray artistArray = data.getJSONArray("contents");
            for (int i = (page - 1) * limit, len = Math.min(artistArray.size(), page * limit); i < len; i++) {
                JSONObject artistJson = artistArray.getJSONObject(i).getJSONObject("objectInfo");

                String artistId = artistJson.getString("singerId");
                String artistName = artistJson.getString("singer");
                String coverImgThumbUrl = artistJson.getJSONArray("imgs").getJSONObject(0).getString("img");

                NetArtistInfo artistInfo = new NetArtistInfo();
                artistInfo.setSource(NetResourceSource.MG);
                artistInfo.setId(artistId);
                artistInfo.setName(artistName);
                artistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                SdkTasks.loadImage(artistInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    artistInfo.setCoverImgThumb(coverImgThumb);
                });

                r.add(artistInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 分类歌手
     */
    public CommonResult<NetArtistInfo> getCatArtists(String tag, int page, int limit) {
        List<NetArtistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.ARTIST.find(tag);

        String param = entry.value(TagModule.CAT_ARTIST_MG);
        if (StringUtil.notEmpty(param)) {
            Map<String, Object> params = new HashMap<>();
            params.put("tab", param);
            String artistInfoBody = HttpRequest.get(CAT_ARTIST_LIST_MG_API)
                    .queryParams(params)
                    .executeAsStr();
            JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
            JSONObject data = artistInfoJson.getJSONObject("data");
            JSONArray artistArray = data.getJSONArray("contents");
            t = artistArray.size();
            for (int i = (page - 1) * limit, len = Math.min(artistArray.size(), page * limit); i < len; i++) {
                JSONObject artistJson = artistArray.getJSONObject(i);

                String artistId = artistJson.getString("resId");
                String artistName = artistJson.getString("txt");
                String coverImgThumbUrl = artistJson.getString("img");

                NetArtistInfo artistInfo = new NetArtistInfo();
                artistInfo.setSource(NetResourceSource.MG);
                artistInfo.setId(artistId);
                artistInfo.setName(artistName);
                artistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                SdkTasks.loadImage(artistInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    artistInfo.setCoverImgThumb(coverImgThumb);
                });

                r.add(artistInfo);
            }
        }
        return new CommonResult<>(r, t);
    }
}
