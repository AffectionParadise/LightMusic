package net.doge.sdk.service.album.rcmd.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.Tags;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.provider.kg.KgReqBuilder;
import net.doge.catalog.query.CommonResult;
import net.doge.sdk.provider.kg.KgReqOptEnum;
import net.doge.sdk.provider.kg.KgReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.StringUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class KgNewAlbumReq {
    private static final class Holder {
        static final KgNewAlbumReq INSTANCE = new KgNewAlbumReq();
    }

    private KgNewAlbumReq() {
    }

    public static KgNewAlbumReq getInstance() {
        return Holder.INSTANCE;
    }

    // 新碟上架 API (酷狗)
    private final String NEW_ALBUM_KG_API = "/musicadservice/v1/mobile_newalbum_sp";
    // 编辑精选专辑 API (酷狗)
    private final String IP_ALBUM_KG_API = "/openapi/v1/ip/albums";

    /**
     * 新碟上架
     */
    public CommonResult<NetAlbumInfo> getNewAlbums(String tag, int page, int limit) {
        List<NetAlbumInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.NEW_ALBUM.find(tag);

        String param = entry.value(TagModule.NEW_ALBUM_KG);
        if (StringUtil.notEmpty(param)) {
            Map<KgReqOptEnum, Object> options = KgReqOptsBuilder.androidPost(NEW_ALBUM_KG_API);
            String dat = String.format("{\"apiver\":%s,\"token\":\"\",\"page\":%s,\"pagesize\":%s,\"withpriv\":1}", KgReqBuilder.apiver, page, limit);
            String albumInfoBody = SdkCommon.kgRequest(null, dat, options)
                    .executeAsStr();
            JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
            JSONObject data = albumInfoJson.getJSONObject("data");
            JSONArray albumArray = data.getJSONArray(param);
            t = albumArray.size();
            for (int i = (page - 1) * limit, len = Math.min(albumArray.size(), page * limit); i < len; i++) {
                JSONObject albumJson = albumArray.getJSONObject(i);

                String albumId = albumJson.getString("albumid");
                String albumName = albumJson.getString("albumname");
                ArtistCredits albumJsonCredits = SdkUtil.parseArtists(albumJson);
                String artist = albumJsonCredits.names;
                String artistId = albumJsonCredits.ids;
                String publishTime = albumJson.getString("publishtime").split(" ")[0];
                Integer songNum = albumJson.getIntValue("songcount");
                String coverImgThumbUrl = albumJson.getString("imgurl").replace("/{size}", "");

                NetAlbumInfo albumInfo = new NetAlbumInfo();
                albumInfo.setSource(NetResourceSource.KG);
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

    /**
     * 编辑精选专辑
     */
    public CommonResult<NetAlbumInfo> getIpAlbums(String tag, int page, int limit) {
        List<NetAlbumInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.NEW_ALBUM.find(tag);

        String param = entry.value(TagModule.IP_ALBUM_KG);
        if (StringUtil.notEmpty(param)) {
            Map<KgReqOptEnum, Object> options = KgReqOptsBuilder.androidPost(IP_ALBUM_KG_API);
            String dat = String.format("{\"is_publish\":1,\"ip_id\":\"%s\",\"sort\":3,\"page\":%s,\"pagesize\":%s,\"query\":1}", param, page, limit);
            String albumInfoBody = SdkCommon.kgRequest(null, dat, options)
                    .executeAsStr();
            JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
            t = albumInfoJson.getIntValue("total");
            JSONArray albumArray = albumInfoJson.getJSONArray("data");
            for (int i = 0, len = albumArray.size(); i < len; i++) {
                JSONObject albumJson = albumArray.getJSONObject(i);
                JSONObject base = albumJson.getJSONObject("base");

                String albumId = base.getString("album_id");
                String albumName = base.getString("album_name");
                ArtistCredits credits = SdkUtil.parseArtists(base);
                String artist = credits.names.isEmpty() ? base.getString("author_name") : credits.names;
                String artistId = credits.ids;
                String publishTime = base.getString("publish_date");
                String coverImgThumbUrl = base.getString("cover").replace("/{size}", "");

                NetAlbumInfo albumInfo = new NetAlbumInfo();
                albumInfo.setSource(NetResourceSource.KG);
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
