package net.doge.sdk.service.playlist.rcmd.impl.highqualityplaylist;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.constant.Method;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class NcHighQualityPlaylistReq {
    private static final class Holder {
        static final NcHighQualityPlaylistReq INSTANCE = new NcHighQualityPlaylistReq();
    }

    private NcHighQualityPlaylistReq() {
    }

    public static NcHighQualityPlaylistReq getInstance() {
        return Holder.INSTANCE;
    }

    // 精品歌单 API (网易云)
    private final String HIGH_QUALITY_PLAYLIST_NC_API = "https://music.163.com/api/playlist/highquality/list";
    // 网友精选碟(最热/最新) API (网易云)
    private final String PICKED_PLAYLIST_NC_API = "https://music.163.com/weapi/playlist/list";

    /**
     * 精品歌单(程序分页)
     */
    public CommonResult<NetPlaylistInfo> getHighQualityPlaylists(String tag, int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.HOT_PLAYLIST.find(tag);

        String param = entry.value(TagModule.HIGH_QUALITY_PLAYLIST_NC);
        if (StringUtil.notEmpty(param)) {
            Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
            String playlistInfoBody = SdkCommon.ncRequest(Method.POST, HIGH_QUALITY_PLAYLIST_NC_API,
                            String.format("{\"cat\":\"%s\",\"lasttime\":0,\"limit\":%s,\"total\":true}", param, limit), options)
                    .executeAsStr();
            JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
            JSONArray playlistArray = playlistInfoJson.getJSONArray("playlists");
            t = playlistArray.size();
            for (int i = (page - 1) * limit, len = Math.min(playlistArray.size(), page * limit); i < len; i++) {
                JSONObject playlistJson = playlistArray.getJSONObject(i);
                JSONObject ct = playlistJson.getJSONObject("creator");

                String playlistId = playlistJson.getString("id");
                String name = playlistJson.getString("name");
                String creator = JsonUtil.notEmpty(ct) ? ct.getString("nickname") : "";
                String creatorId = JsonUtil.notEmpty(ct) ? ct.getString("userId") : "";
                Long playCount = playlistJson.getLong("playCount");
                Integer trackCount = playlistJson.getIntValue("trackCount");
                String coverImgThumbUrl = playlistJson.getString("coverImgUrl");

                NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
                playlistInfo.setId(playlistId);
                playlistInfo.setName(name);
                playlistInfo.setCreator(creator);
                playlistInfo.setCreatorId(creatorId);
                playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                playlistInfo.setPlayCount(playCount);
                playlistInfo.setTrackCount(trackCount);
                SdkTasks.loadImage(playlistInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    playlistInfo.setCoverImgThumb(coverImgThumb);
                });

                r.add(playlistInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 网友精选碟(最热)(接口分页)
     */
    public CommonResult<NetPlaylistInfo> getHotPickedPlaylists(String tag, int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.HOT_PLAYLIST.find(tag);

        String param = entry.value(TagModule.PICKED_PLAYLIST_NC);
        if (StringUtil.notEmpty(param)) {
            Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
            String playlistInfoBody = SdkCommon.ncRequest(Method.POST, PICKED_PLAYLIST_NC_API,
                            String.format("{\"cat\":\"%s\",\"order\":\"hot\",\"offset\":%s,\"limit\":%s,\"total\":true}", param, (page - 1) * limit, limit), options)
                    .executeAsStr();
            JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
            t = playlistInfoJson.getIntValue("total");
            JSONArray playlistArray = playlistInfoJson.getJSONArray("playlists");
            for (int i = 0, len = playlistArray.size(); i < len; i++) {
                JSONObject playlistJson = playlistArray.getJSONObject(i);
                JSONObject ct = playlistJson.getJSONObject("creator");

                String playlistId = playlistJson.getString("id");
                String name = playlistJson.getString("name");
                String creator = JsonUtil.notEmpty(ct) ? ct.getString("nickname") : "";
                String creatorId = JsonUtil.notEmpty(ct) ? ct.getString("userId") : "";
                Long playCount = playlistJson.getLong("playCount");
                Integer trackCount = playlistJson.getIntValue("trackCount");
                String coverImgThumbUrl = playlistJson.getString("coverImgUrl");

                NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
                playlistInfo.setId(playlistId);
                playlistInfo.setName(name);
                playlistInfo.setCreator(creator);
                playlistInfo.setCreatorId(creatorId);
                playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                playlistInfo.setPlayCount(playCount);
                playlistInfo.setTrackCount(trackCount);
                SdkTasks.loadImage(playlistInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    playlistInfo.setCoverImgThumb(coverImgThumb);
                });

                r.add(playlistInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 网友精选碟(最新)(接口分页)
     */
    public CommonResult<NetPlaylistInfo> getNewPickedPlaylists(String tag, int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.HOT_PLAYLIST.find(tag);

        String param = entry.value(TagModule.PICKED_PLAYLIST_NC);
        if (StringUtil.notEmpty(param)) {
            Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
            String playlistInfoBody = SdkCommon.ncRequest(Method.POST, PICKED_PLAYLIST_NC_API,
                            String.format("{\"cat\":\"%s\",\"order\":\"new\",\"offset\":%s,\"limit\":%s,\"total\":true}", param, (page - 1) * limit, limit), options)
                    .executeAsStr();
            JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
            t = playlistInfoJson.getIntValue("total");
            JSONArray playlistArray = playlistInfoJson.getJSONArray("playlists");
            for (int i = 0, len = playlistArray.size(); i < len; i++) {
                JSONObject playlistJson = playlistArray.getJSONObject(i);
                JSONObject ct = playlistJson.getJSONObject("creator");

                String playlistId = playlistJson.getString("id");
                String name = playlistJson.getString("name");
                String creator = JsonUtil.notEmpty(ct) ? ct.getString("nickname") : "";
                String creatorId = JsonUtil.notEmpty(ct) ? ct.getString("userId") : "";
                Long playCount = playlistJson.getLong("playCount");
                Integer trackCount = playlistJson.getIntValue("trackCount");
                String coverImgThumbUrl = playlistJson.getString("coverImgUrl");

                NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
                playlistInfo.setId(playlistId);
                playlistInfo.setName(name);
                playlistInfo.setCreator(creator);
                playlistInfo.setCreatorId(creatorId);
                playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                playlistInfo.setPlayCount(playCount);
                playlistInfo.setTrackCount(trackCount);
                SdkTasks.loadImage(playlistInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    playlistInfo.setCoverImgThumb(coverImgThumb);
                });

                r.add(playlistInfo);
            }
        }
        return new CommonResult<>(r, t);
    }
}
