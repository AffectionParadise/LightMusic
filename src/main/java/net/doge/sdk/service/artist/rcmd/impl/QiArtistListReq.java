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
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class QiArtistListReq {
    private static final class Holder {
        static final QiArtistListReq INSTANCE = new QiArtistListReq();
    }

    private QiArtistListReq() {
    }

    public static QiArtistListReq getInstance() {
        return Holder.INSTANCE;
    }

    // 推荐歌手 API (千千)
    private final String REC_ARTISTS_LIST_QI_API = "https://music.91q.com/v1/index";
    // 分类歌手 API (千千)
    private final String CAT_ARTISTS_LIST_QI_API = "https://music.91q.com/v1/artist/list";

    /**
     * 推荐歌手
     */
    public CommonResult<NetArtistInfo> getRecArtists(int page, int limit) {
        List<NetArtistInfo> r = new ArrayList<>();
        int t;

        Map<String, Object> params = new TreeMap<>();
        params.put("pageSize", 12);
        params.put("type", "song");
        HttpResponse resp = SdkCommon.qiRequest(REC_ARTISTS_LIST_QI_API, params)
                .execute();
        String artistInfoBody = resp.body();
        JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
        JSONArray dataArray = artistInfoJson.getJSONArray("data");
        JSONObject data = JsonUtil.findObject(dataArray, "type", "artist");
        t = data.getIntValue("module_nums");
        JSONArray artistArray = data.getJSONArray("result");
        for (int i = (page - 1) * limit, len = Math.min(artistArray.size(), page * limit); i < len; i++) {
            JSONObject artistJson = artistArray.getJSONObject(i);

            String artistId = artistJson.getString("artistCode");
            String artistName = artistJson.getString("name");
            String coverImgThumbUrl = artistJson.getString("pic");
            Integer songNum = artistJson.getIntValue("trackTotal");
            Integer albumNum = artistJson.getIntValue("albumTotal");

            NetArtistInfo artistInfo = new NetArtistInfo();
            artistInfo.setSource(NetResourceSource.QI);
            artistInfo.setId(artistId);
            artistInfo.setName(artistName);
            artistInfo.setSongNum(songNum);
            artistInfo.setAlbumNum(albumNum);
            artistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            SdkTasks.loadImage(() -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                artistInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(artistInfo);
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

        String param = entry.value(TagModule.CAT_ARTIST_QI);
        if (StringUtil.notEmpty(param)) {
            // 分割时保留空串
            String[] sp = param.split(" ", -1);
            Map<String, Object> params = new TreeMap<>();
            params.put("artistFristLetter", sp[0]);
            params.put("artistGender", sp[2]);
            params.put("artistRegion", sp[1]);
            params.put("pageNo", page);
            params.put("pageSize", limit);
            String artistInfoBody = SdkCommon.qiRequest(CAT_ARTISTS_LIST_QI_API, params)
                    .executeAsStr();
            JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
            JSONObject data = artistInfoJson.getJSONObject("data");
            t = data.getIntValue("total");
            JSONArray artistArray = data.getJSONArray("result");
            for (int i = 0, len = artistArray.size(); i < len; i++) {
                JSONObject artistJson = artistArray.getJSONObject(i);

                String artistId = artistJson.getString("artistCode");
                String artistName = artistJson.getString("name");
                String coverImgThumbUrl = artistJson.getString("pic");

                NetArtistInfo artistInfo = new NetArtistInfo();
                artistInfo.setSource(NetResourceSource.QI);
                artistInfo.setId(artistId);
                artistInfo.setName(artistName);
                artistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                SdkTasks.loadImage(() -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    artistInfo.setCoverImgThumb(coverImgThumb);
                });

                r.add(artistInfo);
            }
        }
        return new CommonResult<>(r, t);
    }
}
