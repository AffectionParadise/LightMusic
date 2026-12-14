package net.doge.sdk.service.playlist.rcmd.impl.recommendplaylist;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetPlaylistInfo;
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

public class QqRecommendPlaylistReq {
    private static final class Holder {
        static final QqRecommendPlaylistReq INSTANCE = new QqRecommendPlaylistReq();
    }

    private QqRecommendPlaylistReq() {
    }

    public static QqRecommendPlaylistReq getInstance() {
        return Holder.INSTANCE;
    }

    // 推荐歌单 API (QQ)
//    private final String RECOMMEND_PLAYLIST_QQ_API
//            = SdkCommon.PREFIX_QQ + "/recommend/playlist?id=%s&pageNo=1&pageSize=120";

    /**
     * 每日推荐(程序分页)
     */
    public CommonResult<NetPlaylistInfo> getRecommendPlaylistsQqDaily(int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t;

        String playlistInfoBody = HttpRequest.post(SdkCommon.MAIN_QQ_API)
                .jsonBody("{\"comm\":{\"ct\":24},\"recomPlaylist\":{\"method\":\"get_hot_recommend\",\"param\":{\"async\":1,\"cmd\":2},\"module\":\"playlist.HotRecommendServer\"}}")
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONArray playlistArray = playlistInfoJson.getJSONObject("recomPlaylist").getJSONObject("data").getJSONArray("v_hot");
        t = playlistArray.size();
        for (int i = (page - 1) * limit, len = Math.min(playlistArray.size(), page * limit); i < len; i++) {
            JSONObject playlistJson = playlistArray.getJSONObject(i);

            String playlistId = playlistJson.getString("content_id");
            String playlistName = playlistJson.getString("title");
            String creator = playlistJson.getString("username");
            Long playCount = playlistJson.getLong("listen_num");
            String coverImgThumbUrl = playlistJson.getString("cover");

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
        return new CommonResult<>(r, t);
    }

//    /**
//     * 推荐歌单(程序分页)
//     */
//    public CommonResult<NetPlaylistInfo> getRecommendPlaylists(String tag, int page, int limit) {
//        List<NetPlaylistInfo> r = new LinkedList<>();
//        int t = 0;
//        String[] s = Tags.recPlaylistTag.get(tag);

    //            if (StringUtil.notEmpty(s[0])) {
//                String playlistInfoBody = HttpRequest.get(String.format(RECOMMEND_PLAYLIST_QQ_API, s[0]))
//                        .executeAsync()
//                        .body();
//                JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
//                JSONArray playlistArray = playlistInfoJson.getJSONObject("data").getJSONArray("list");
//                t = playlistArray.size();
//                for (int i = (page - 1) * limit, len = Math.min(playlistArray.size(), page * limit); i < len; i++) {
//                    JSONObject playlistJson = playlistArray.getJSONObject(i);
//
//                    String playlistId = playlistJson.getString("tid");
//                    String playlistName = playlistJson.getString("title");
//                    String creator = playlistJson.getJSONObject("creator_info").getString("nick");
//                    Long playCount = playlistJson.getLong("access_num");
//                    Integer trackCount = playlistJson.getJSONArray("song_ids").size();
//                    String coverImgThumbUrl = playlistJson.getString("cover_url_big");
//
//                    NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
//                    playlistInfo.setSource(NetMusicSource.QQ);
//                    playlistInfo.setId(playlistId);
//                    playlistInfo.setName(playlistName);
//                    playlistInfo.setCreator(creator);
//                    playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
//                    playlistInfo.setPlayCount(playCount);
//                    playlistInfo.setTrackCount(trackCount);
//                    SdkTasks.loadImage(() -> {
//                        BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
//                        playlistInfo.setCoverImgThumb(coverImgThumb);
//                    });
//
//                    r.add(playlistInfo);
//                }
//            }
//            return new CommonResult<>(r, t);
//    }

    /**
     * 分类推荐歌单(最新)(接口分页)
     */
    public CommonResult<NetPlaylistInfo> getNewPlaylists(String tag, int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.REC_PLAYLIST.find(tag);

        String param = entry.value(TagModule.NEW_PLAYLIST_QQ);
        if (StringUtil.notEmpty(param)) {
            boolean isAll = "10000000".equals(param);
            String requestData;
            if (isAll) {
                requestData = String.format(
                        "{\"comm\":{\"cv\":1602,\"ct\":20}," +
                                "\"playlist\":{" +
                                "\"method\":\"get_playlist_by_tag\"," +
                                "\"param\":{\"id\":10000000,\"sin\":%s,\"size\":%s,\"order\":2,\"cur_page\":%s}," +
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
