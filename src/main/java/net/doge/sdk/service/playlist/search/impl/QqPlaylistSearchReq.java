package net.doge.sdk.service.playlist.search.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.qq.QqSearchDevice;
import net.doge.sdk.provider.qq.QqSearchType;
import net.doge.sdk.util.SdkUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class QqPlaylistSearchReq {
    private static final class Holder {
        static final QqPlaylistSearchReq INSTANCE = new QqPlaylistSearchReq();
    }

    private QqPlaylistSearchReq() {
    }

    public static QqPlaylistSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据关键词获取歌单
     */
    public CommonResult<NetPlaylistInfo> searchPlaylists(String keyword, int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t;

        String playlistInfoBody = SdkCommon.qqSearchRequest(QqSearchDevice.PC, QqSearchType.PLAYLIST, keyword, page, limit)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONObject data = playlistInfoJson.getJSONObject("req").getJSONObject("data");
        t = data.getJSONObject("meta").getIntValue("sum");
        JSONArray playlistArray = data.getJSONObject("body").getJSONObject("songlist").getJSONArray("list");
        for (int i = 0, len = playlistArray.size(); i < len; i++) {
            JSONObject playlistJson = playlistArray.getJSONObject(i);

            String playlistId = playlistJson.getString("dissid");
            String playlistName = playlistJson.getString("dissname");
            String creator = playlistJson.getJSONObject("creator").getString("name");
            Long playCount = playlistJson.getLong("listennum");
            Integer trackCount = playlistJson.getIntValue("song_count");
            String coverImgThumbUrl = playlistJson.getString("imgurl");

            NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
            playlistInfo.setSource(NetResourceSource.QQ);
            playlistInfo.setId(playlistId);
            playlistInfo.setName(playlistName);
            playlistInfo.setCreator(creator);
            playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            playlistInfo.setPlayCount(playCount);
            playlistInfo.setTrackCount(trackCount);
            SdkTasks.loadImage(playlistInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                playlistInfo.setCoverImgThumb(coverImgThumb);
            });
            r.add(playlistInfo);
        }

//        String playlistInfoBody = SdkCommon.qqSearchRequest(QqSearchDevice.MOBILE, QqSearchType.PLAYLIST, keyword, page, limit)
//                .executeAsStr();
//        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
//        JSONObject data = playlistInfoJson.getJSONObject("req").getJSONObject("data");
//        t = data.getJSONObject("meta").getIntValue("sum");
//        JSONArray playlistArray = data.getJSONObject("body").getJSONArray("item_songlist");
//        for (int i = 0, len = playlistArray.size(); i < len; i++) {
//            JSONObject playlistJson = playlistArray.getJSONObject(i);
//
//            String playlistId = playlistJson.getString("dissid");
//            String playlistName = HtmlUtil.escapeHtml(playlistJson.getString("dissname"));
//            String creator = playlistJson.getString("nickname");
//            Long playCount = playlistJson.getLong("listennum");
//            Integer trackCount = playlistJson.getIntValue("songnum");
//            String coverImgThumbUrl = playlistJson.getString("logo");
//
//            NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
//            playlistInfo.setSource(NetResourceSource.QQ);
//            playlistInfo.setId(playlistId);
//            playlistInfo.setName(playlistName);
//            playlistInfo.setCreator(creator);
//            playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
//            playlistInfo.setPlayCount(playCount);
//            playlistInfo.setTrackCount(trackCount);
//            SdkTasks.loadImage(() -> {
//                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
//                playlistInfo.setCoverImgThumb(coverImgThumb);
//            });
//            r.add(playlistInfo);
//        }

        return new CommonResult<>(r, t);
    }
}
