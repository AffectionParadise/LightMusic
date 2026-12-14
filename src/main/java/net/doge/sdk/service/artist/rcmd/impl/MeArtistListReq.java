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

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MeArtistListReq {
    private static final class Holder {
        static final MeArtistListReq INSTANCE = new MeArtistListReq();
    }

    private MeArtistListReq() {
    }

    public static MeArtistListReq getInstance() {
        return Holder.INSTANCE;
    }

    // CV 广场 API (猫耳)
    private final String CAT_CV_ME_API = "https://www.missevan.com/organization/getseiys";
    // 社团广场 API (猫耳)
    private final String CAT_ORGANIZATIONS_ME_API = "https://www.missevan.com/organization/getorganizations";

    /**
     * 分类声优
     */
    public CommonResult<NetArtistInfo> getCatCVs(String tag, int page, int limit) {
        List<NetArtistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.ARTIST.find(tag);

        String param = entry.value(TagModule.CAT_CV_ME);
        if (StringUtil.notEmpty(param)) {
            Map<String, Object> params = new HashMap<>();
            params.put("initial", param.trim());
            params.put("p", page);
            params.put("page_size", limit);
            String artistInfoBody = HttpRequest.get(CAT_CV_ME_API)
                    .queryParams(params)
                    .executeAsStr();
            JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
            JSONObject info = artistInfoJson.getJSONObject("info");
            t = info.getJSONObject("pagination").getIntValue("count");
            JSONArray artistArray = info.getJSONArray("Datas");
            for (int i = 0, len = artistArray.size(); i < len; i++) {
                JSONObject artistJson = artistArray.getJSONObject(i);

                String artistId = artistJson.getString("id");
                String artistName = artistJson.getString("name");
                String coverImgThumbUrl = artistJson.getString("avatar");

                NetArtistInfo artistInfo = new NetArtistInfo();
                artistInfo.setSource(NetResourceSource.ME);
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
     * 分类社团
     */
    public CommonResult<NetArtistInfo> getCatOrganizations(String tag, int page, int limit) {
        List<NetArtistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.ARTIST.find(tag);

        String param = entry.value(TagModule.CAT_CV_ME);
        if (StringUtil.notEmpty(param)) {
            Map<String, Object> params = new HashMap<>();
            params.put("initial", param.trim());
            params.put("p", page);
            params.put("page_size", limit);
            String artistInfoBody = HttpRequest.get(CAT_ORGANIZATIONS_ME_API)
                    .queryParams(params)
                    .executeAsStr();
            JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
            JSONObject info = artistInfoJson.getJSONObject("info");
            t = info.getJSONObject("pagination").getIntValue("count");
            JSONArray artistArray = info.getJSONArray("Datas");
            for (int i = 0, len = artistArray.size(); i < len; i++) {
                JSONObject artistJson = artistArray.getJSONObject(i);

                String artistId = artistJson.getString("id");
                String artistName = artistJson.getString("name");
                String coverImgThumbUrl = artistJson.getString("avatar");

                NetArtistInfo artistInfo = new NetArtistInfo();
                artistInfo.setSource(NetResourceSource.ME);
                artistInfo.setOrganization(true);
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
