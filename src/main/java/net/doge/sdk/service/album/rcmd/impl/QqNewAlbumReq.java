package net.doge.sdk.service.album.rcmd.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.StringUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class QqNewAlbumReq {
    private static final class Holder {
        static final QqNewAlbumReq INSTANCE = new QqNewAlbumReq();
    }

    private QqNewAlbumReq() {
    }

    public static QqNewAlbumReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 新碟上架
     */
    public CommonResult<NetAlbumInfo> getNewAlbums(String tag, int page, int limit) {
        List<NetAlbumInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.NEW_ALBUM.find(tag);

        String param = entry.value(TagModule.NEW_ALBUM_QQ);
        if (StringUtil.notEmpty(param)) {
            String albumInfoBody = HttpRequest.post(SdkCommon.MAIN_QQ_API)
                    .jsonBody(String.format("{\"comm\":{\"ct\":24},\"new_album\":{\"module\":\"newalbum.NewAlbumServer\",\"method\":\"get_new_album_info\"," +
                            "\"param\":{\"area\":%s,\"sin\":0,\"num\":100}}}", param))
                    .executeAsStr();
            JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
            JSONArray albumArray = albumInfoJson.getJSONObject("new_album").getJSONObject("data").getJSONArray("albums");
            t = albumArray.size();
            for (int i = (page - 1) * limit, len = Math.min(albumArray.size(), page * limit); i < len; i++) {
                JSONObject albumJson = albumArray.getJSONObject(i);

                String albumId = albumJson.getString("mid");
                String albumName = albumJson.getString("name");
                ArtistCredits albumJsonCredits = SdkUtil.parseArtists(albumJson);
                String artist = albumJsonCredits.names;
                String artistId = albumJsonCredits.ids;
                String publishTime = albumJson.getString("release_time");
//            Integer songNum = albumJson.getJSONObject("ex").getIntValue("track_nums");
                String coverImgThumbUrl = String.format(SdkCommon.SONG_IMG_QQ_API, albumId);

                NetAlbumInfo albumInfo = new NetAlbumInfo();
                albumInfo.setSource(NetResourceSource.QQ);
                albumInfo.setId(albumId);
                albumInfo.setName(albumName);
                albumInfo.setArtist(artist);
                albumInfo.setArtistId(artistId);
                albumInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                albumInfo.setPublishTime(publishTime);
//            albumInfo.setSongNum(songNum);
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
