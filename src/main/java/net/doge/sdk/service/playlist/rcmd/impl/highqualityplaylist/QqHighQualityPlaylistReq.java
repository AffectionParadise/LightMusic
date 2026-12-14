package net.doge.sdk.service.playlist.rcmd.impl.highqualityplaylist;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.StringUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class QqHighQualityPlaylistReq {
    private static final class Holder {
        static final QqHighQualityPlaylistReq INSTANCE = new QqHighQualityPlaylistReq();
    }

    private QqHighQualityPlaylistReq() {
    }

    public static QqHighQualityPlaylistReq getInstance() {
        return Holder.INSTANCE;
    }


    /**
     * 分类推荐歌单(接口分页)
     */
    public CommonResult<NetPlaylistInfo> getCatPlaylists(String tag, int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.HOT_PLAYLIST.find(tag);

        String param = entry.value(TagModule.CAT_PLAYLIST_QQ);
        if (StringUtil.notEmpty(param)) {
            boolean isAll = "10000000".equals(param);
            String requestData;
            if (isAll) {
                requestData = String.format(
                        "{\"comm\":{\"cv\":1602,\"ct\":20}," +
                                "\"playlist\":{" +
                                "\"method\":\"get_playlist_by_tag\"," +
                                "\"param\":{\"id\":10000000,\"sin\":%s,\"size\":%s,\"order\":5,\"cur_page\":%s}," +
                                "\"module\":\"playlist.PlayListPlazaServer\"}}", (page - 1) * limit, limit, page);
            } else {
                requestData = String.format(
                        "{\"comm\":{\"cv\":1602,\"ct\":20}," +
                                "\"playlist\":{" +
                                "\"method\":\"get_category_content\"," +
                                "\"param\":{" +
                                "\"titleid\":%s," +
                                "\"caller\":\"0\"," +
                                "\"category_id\":%s," +
                                "\"size\":%s," +
                                "\"page\":%s," +
                                "\"use_page\":1}," +
                                "\"module\":\"playlist.PlayListCategoryServer\"}}", param, param, limit, page - 1);
            }
            String playlistInfoBody = SdkCommon.qqPlaylistRequest(requestData)
                    .executeAsStr();
            JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
            if (isAll) {
                JSONObject data = playlistInfoJson.getJSONObject("playlist").getJSONObject("data");
                t = data.getIntValue("total");
                JSONArray playlistArray = data.getJSONArray("v_playlist");
                for (int i = 0, len = playlistArray.size(); i < len; i++) {
                    JSONObject playlistJson = playlistArray.getJSONObject(i);

                    String playlistId = playlistJson.getString("tid");
                    String playlistName = playlistJson.getString("title");
                    String creator = playlistJson.getJSONObject("creator_info").getString("nick");
                    Long playCount = playlistJson.getLong("access_num");
                    String coverImgThumbUrl = SdkUtil.qqPlaylistCover(playlistJson);

                    NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
                    playlistInfo.setSource(NetResourceSource.QQ);
                    playlistInfo.setId(playlistId);
                    playlistInfo.setName(playlistName);
                    playlistInfo.setCreator(creator);
                    playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                    playlistInfo.setPlayCount(playCount);
                    SdkTasks.loadImage(playlistInfo, () -> {
                        BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                        playlistInfo.setCoverImgThumb(coverImgThumb);
                    });

                    r.add(playlistInfo);
                }
            } else {
                JSONObject data = playlistInfoJson.getJSONObject("playlist").getJSONObject("data").getJSONObject("content");
                t = data.getIntValue("total_cnt");
                JSONArray playlistArray = data.getJSONArray("v_item");
                for (int i = 0, len = playlistArray.size(); i < len; i++) {
                    JSONObject playlistJson = playlistArray.getJSONObject(i).getJSONObject("basic");

                    String playlistId = playlistJson.getString("tid");
                    String playlistName = playlistJson.getString("title");
                    String creator = playlistJson.getJSONObject("creator").getString("nick");
                    Long playCount = playlistJson.getLong("play_cnt");
                    String coverImgThumbUrl = SdkUtil.qqPlaylistCover(playlistJson);

                    NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
                    playlistInfo.setSource(NetResourceSource.QQ);
                    playlistInfo.setId(playlistId);
                    playlistInfo.setName(playlistName);
                    playlistInfo.setCreator(creator);
                    playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                    playlistInfo.setPlayCount(playCount);
                    SdkTasks.loadImage(playlistInfo, () -> {
                        BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                        playlistInfo.setCoverImgThumb(coverImgThumb);
                    });

                    r.add(playlistInfo);
                }
            }
        }
        return new CommonResult<>(r, t);
    }
}
