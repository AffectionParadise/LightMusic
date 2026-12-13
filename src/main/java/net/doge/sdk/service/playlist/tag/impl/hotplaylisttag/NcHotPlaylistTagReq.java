package net.doge.sdk.service.playlist.tag.impl.hotplaylisttag;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.constant.Method;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;

import java.util.Map;

public class NcHotPlaylistTagReq {
    private static final class Holder {
        static final NcHotPlaylistTagReq INSTANCE = new NcHotPlaylistTagReq();
    }

    private NcHotPlaylistTagReq() {
    }

    public static NcHotPlaylistTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 精品歌单标签 API (网易云)
    private final String HIGH_QUALITY_PLAYLIST_TAG_NC_API = "https://music.163.com/api/playlist/highquality/tags";
    // 网友精选碟标签 API (网易云)
    private final String PICKED_PLAYLIST_TAG_NC_API = "https://music.163.com/weapi/playlist/catalogue";

    /**
     * 精品歌单标签
     *
     * @return
     */
    public void initHighQualityPlaylistTag(TagTable.Builder entries) {
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String playlistTagBody = SdkCommon.ncRequest(Method.POST, HIGH_QUALITY_PLAYLIST_TAG_NC_API, "{}", options)
                .executeAsStr();
        JSONObject playlistTagJson = JSONObject.parseObject(playlistTagBody);
        JSONArray tags = playlistTagJson.getJSONArray("tags");
        for (int i = 0, len = tags.size(); i < len; i++) {
            JSONObject tagJson = tags.getJSONObject(i);

            String name = tagJson.getString("name");

            entries.put(name, TagModule.HIGH_QUALITY_PLAYLIST_NC, name);
        }
    }

    /**
     * 网友精选碟标签
     *
     * @return
     */
    public void initPickedPlaylistTag(TagTable.Builder entries) {
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String playlistTagBody = SdkCommon.ncRequest(Method.POST, PICKED_PLAYLIST_TAG_NC_API, "{}", options)
                .executeAsStr();
        JSONObject playlistTagJson = JSONObject.parseObject(playlistTagBody);
        JSONArray tags = playlistTagJson.getJSONArray("sub");
        for (int i = 0, len = tags.size(); i < len; i++) {
            JSONObject tagJson = tags.getJSONObject(i);

            String name = tagJson.getString("name");

            entries.put(name, TagModule.PICKED_PLAYLIST_NC, name);
        }
    }
}
