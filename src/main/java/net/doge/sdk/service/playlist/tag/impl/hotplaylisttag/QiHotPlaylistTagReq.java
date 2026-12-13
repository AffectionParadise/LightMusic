package net.doge.sdk.service.playlist.tag.impl.hotplaylisttag;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.sdk.common.SdkCommon;

public class QiHotPlaylistTagReq {
    private static final class Holder {
        static final QiHotPlaylistTagReq INSTANCE = new QiHotPlaylistTagReq();
    }

    private QiHotPlaylistTagReq() {
    }

    public static QiHotPlaylistTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌单标签 API (千千)
    private final String PLAYLIST_TAG_QI_API = "https://music.91q.com/v1/tracklist/category";

    /**
     * 歌单标签
     *
     * @return
     */
    public void initHotPlaylistTag(TagTable.Builder entries) {
        String playlistTagBody = SdkCommon.qiRequest(PLAYLIST_TAG_QI_API, null)
                .executeAsStr();
        JSONObject playlistTagJson = JSONObject.parseObject(playlistTagBody);
        JSONArray tags = playlistTagJson.getJSONArray("data");
        for (int i = 0, len = tags.size(); i < len; i++) {
            JSONArray tagArray = tags.getJSONObject(i).getJSONArray("subCate");
            for (int j = 0, s = tagArray.size(); j < s; j++) {
                JSONObject tagJson = tagArray.getJSONObject(j);

                String name = tagJson.getString("categoryName");
                String id = tagJson.getString("id");

                entries.put(name, TagModule.CAT_PLAYLIST_QI, id);
            }
        }
    }
}
