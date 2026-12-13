package net.doge.sdk.service.artist.rcmd.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpResponse;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.StringUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KwArtistListReq {
    private static final class Holder {
        static final KwArtistListReq INSTANCE = new KwArtistListReq();
    }

    private KwArtistListReq() {
    }

    public static KwArtistListReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌手推荐 API (酷我)
    private final String ARTIST_LIST_KW_API = "https://kuwo.cn/api/www/artist/artistInfo";
    // 全部歌手 API (酷我)
    private final String ALL_ARTISTS_LIST_KW_API = "https://kuwo.cn/api/www/artist/artistInfo";

    /**
     * 推荐歌手
     */
    public CommonResult<NetArtistInfo> getArtistRank(String tag, int page, int limit) {
        List<NetArtistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.ARTIST.find(tag);

        String param = entry.value(TagModule.ARTIST_LIST_KW);
        if (StringUtil.notEmpty(param)) {
            Map<String, Object> params = new HashMap<>();
            params.put("category", param);
            params.put("pn", page);
            params.put("rn", limit);
            params.put("httpsStatus", 1);
            HttpResponse resp = SdkCommon.kwRequest(ARTIST_LIST_KW_API)
                    .queryParams(params)
                    .execute();
            if (resp.isSuccessful()) {
                String artistInfoBody = resp.body();
                JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
                JSONObject data = artistInfoJson.getJSONObject("data");
                t = data.getIntValue("total");
                JSONArray artistArray = data.getJSONArray("artistList");
                for (int i = 0, len = artistArray.size(); i < len; i++) {
                    JSONObject artistJson = artistArray.getJSONObject(i);

                    String artistId = artistJson.getString("id");
                    String artistName = artistJson.getString("name");
                    String coverImgThumbUrl = artistJson.getString("pic300");
                    Integer songNum = artistJson.getIntValue("musicNum");
                    Integer albumNum = artistJson.getIntValue("albumNum");
                    Integer mvNum = artistJson.getIntValue("mvNum");

                    NetArtistInfo artistInfo = new NetArtistInfo();
                    artistInfo.setSource(NetResourceSource.KW);
                    artistInfo.setId(artistId);
                    artistInfo.setName(artistName);
                    artistInfo.setSongNum(songNum);
                    artistInfo.setAlbumNum(albumNum);
                    artistInfo.setMvNum(mvNum);
                    artistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                    SdkTasks.loadImage(() -> {
                        BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                        artistInfo.setCoverImgThumb(coverImgThumb);
                    });

                    r.add(artistInfo);
                }
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 全部歌手
     */
    public CommonResult<NetArtistInfo> getAllArtists(String tag, int page, int limit) {
        List<NetArtistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.ARTIST.find(tag);

        String param = entry.value(TagModule.ALL_ARTIST_KW);
        if (StringUtil.notEmpty(param)) {
            String[] sp = param.split(" ", -1);
            Map<String, Object> params = new HashMap<>();
            params.put("category", sp[0]);
            params.put("prefix", sp[1]);
            params.put("pn", page);
            params.put("rn", limit);
            params.put("httpsStatus", 1);
            HttpResponse resp = SdkCommon.kwRequest(ALL_ARTISTS_LIST_KW_API)
                    .queryParams(params)
                    .referer(StringUtil.notEmpty(sp[1]) ? "https://kuwo.cn/singers" : "")
                    .execute();
            if (resp.isSuccessful()) {
                String artistInfoBody = resp.body();
                JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
                JSONObject data = artistInfoJson.getJSONObject("data");
                t = data.getIntValue("total");
                JSONArray artistArray = data.getJSONArray("artistList");
                for (int i = 0, len = artistArray.size(); i < len; i++) {
                    JSONObject artistJson = artistArray.getJSONObject(i);

                    String artistId = artistJson.getString("id");
                    String artistName = artistJson.getString("name");
                    String coverImgThumbUrl = artistJson.getString("pic300");
                    Integer songNum = artistJson.getIntValue("musicNum");
                    Integer albumNum = artistJson.getIntValue("albumNum");
                    Integer mvNum = artistJson.getIntValue("mvNum");

                    NetArtistInfo artistInfo = new NetArtistInfo();
                    artistInfo.setSource(NetResourceSource.KW);
                    artistInfo.setId(artistId);
                    artistInfo.setName(artistName);
                    artistInfo.setSongNum(songNum);
                    artistInfo.setAlbumNum(albumNum);
                    artistInfo.setMvNum(mvNum);
                    artistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                    SdkTasks.loadImage(() -> {
                        BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                        artistInfo.setCoverImgThumb(coverImgThumb);
                    });

                    r.add(artistInfo);
                }
            }
        }
        return new CommonResult<>(r, t);
    }
}
