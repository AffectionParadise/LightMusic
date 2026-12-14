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
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.kg.KgReqOptEnum;
import net.doge.sdk.provider.kg.KgReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.StringUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KgArtistListReq {
    private static final class Holder {
        static final KgArtistListReq INSTANCE = new KgArtistListReq();
    }

    private KgArtistListReq() {
    }

    public static KgArtistListReq getInstance() {
        return Holder.INSTANCE;
    }

    // 热门歌手推荐 API (酷狗)
    private final String HOT_ARTIST_LIST_KG_API = "http://mobilecdnbj.kugou.com/api/v5/singer/list";
    // 飙升歌手推荐 API (酷狗)
    private final String UP_ARTIST_LIST_KG_API = "http://mobilecdnbj.kugou.com/api/v5/singer/list";
    // 编辑精选歌手 API (酷狗)
    private final String IP_ARTIST_KG_API = "/openapi/v1/ip/author_list";

    /**
     * 热门歌手
     */
    public CommonResult<NetArtistInfo> getHotArtist(String tag, int page, int limit) {
        List<NetArtistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.ARTIST.find(tag);

        String param = entry.value(TagModule.HOT_ARTIST_LIST_KG);
        if (StringUtil.notEmpty(param)) {
            String[] split = param.split(" ");
            Map<String, Object> params = new HashMap<>();
            params.put("sextype", split[0]);
            params.put("type", split[1]);
            params.put("sort", 1);
            params.put("page", page);
            params.put("pagesize", limit);
            String artistInfoBody = HttpRequest.get(HOT_ARTIST_LIST_KG_API)
                    .queryParams(params)
                    .executeAsStr();
            JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
            JSONObject data = artistInfoJson.getJSONObject("data");
            t = data.getIntValue("total");
            JSONArray artistArray = data.getJSONArray("info");
            for (int i = 0, len = artistArray.size(); i < len; i++) {
                JSONObject artistJson = artistArray.getJSONObject(i);

                String artistId = artistJson.getString("singerid");
                String artistName = artistJson.getString("singername");
//            Integer songNum = artistJson.getIntValue("songcount");
//            Integer albumNum = artistJson.getIntValue("albumcount");
//            Integer mvNum = artistJson.getIntValue("mvcount");
                String coverImgThumbUrl = artistJson.getString("imgurl").replace("{size}", "240");

                NetArtistInfo artistInfo = new NetArtistInfo();
                artistInfo.setSource(NetResourceSource.KG);
                artistInfo.setId(artistId);
                artistInfo.setName(artistName);
//            artistInfo.setSongNum(songNum);
//            artistInfo.setAlbumNum(albumNum);
//            artistInfo.setMvNum(mvNum);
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
     * 飙升歌手
     */
    public CommonResult<NetArtistInfo> getUpArtist(String tag, int page, int limit) {
        List<NetArtistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.ARTIST.find(tag);

        String param = entry.value(TagModule.HOT_ARTIST_LIST_KG);
        if (StringUtil.notEmpty(param)) {
            String[] split = param.split(" ");
            Map<String, Object> params = new HashMap<>();
            params.put("sextype", split[0]);
            params.put("type", split[1]);
            params.put("sort", 2);
            params.put("page", page);
            params.put("pagesize", limit);
            String artistInfoBody = HttpRequest.get(UP_ARTIST_LIST_KG_API)
                    .queryParams(params)
                    .executeAsStr();
            JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
            JSONObject data = artistInfoJson.getJSONObject("data");
            t = data.getIntValue("total");
            JSONArray artistArray = data.getJSONArray("info");
            for (int i = 0, len = artistArray.size(); i < len; i++) {
                JSONObject artistJson = artistArray.getJSONObject(i);

                String artistId = artistJson.getString("singerid");
                String artistName = artistJson.getString("singername");
//                    Integer songNum = artistJson.getIntValue("songcount");
//                    Integer albumNum = artistJson.getIntValue("albumcount");
//                    Integer mvNum = artistJson.getIntValue("mvcount");
                String coverImgThumbUrl = artistJson.getString("imgurl").replace("{size}", "240");

                NetArtistInfo artistInfo = new NetArtistInfo();
                artistInfo.setSource(NetResourceSource.KG);
                artistInfo.setId(artistId);
                artistInfo.setName(artistName);
//                    artistInfo.setSongNum(songNum);
//                    artistInfo.setAlbumNum(albumNum);
//                    artistInfo.setMvNum(mvNum);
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
     * 编辑精选歌手
     */
    public CommonResult<NetArtistInfo> getIpArtist(String tag, int page, int limit) {
        List<NetArtistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.ARTIST.find(tag);

        String param = entry.value(TagModule.IP_ARTIST_KG);
        if (StringUtil.notEmpty(param)) {
            Map<KgReqOptEnum, Object> options = KgReqOptsBuilder.androidPost(IP_ARTIST_KG_API);
            String dat = String.format("{\"is_publish\":1,\"ip_id\":\"%s\",\"sort\":3,\"page\":%s,\"pagesize\":%s,\"query\":1}", param, page, limit);
            String artistInfoBody = SdkCommon.kgRequest(null, dat, options)
                    .executeAsStr();
            JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
            t = artistInfoJson.getIntValue("total");
            JSONArray artistArray = artistInfoJson.getJSONArray("data");
            for (int i = 0, len = artistArray.size(); i < len; i++) {
                JSONObject artistJson = artistArray.getJSONObject(i);
                JSONObject base = artistJson.getJSONObject("base");

                String artistId = base.getString("author_id");
                String artistName = base.getString("author_name");
                String coverImgThumbUrl = base.getString("avatar").replace("{size}", "240");

                NetArtistInfo artistInfo = new NetArtistInfo();
                artistInfo.setSource(NetResourceSource.KG);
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
