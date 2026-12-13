package net.doge.sdk.service.playlist.tag.impl.recplaylisttag;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.sdk.common.SdkCommon;

public class QqRecPlaylistTagReq {
    private static final class Holder {
        static final QqRecPlaylistTagReq INSTANCE = new QqRecPlaylistTagReq();
    }

    private QqRecPlaylistTagReq() {
    }

    public static QqRecPlaylistTagReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 推荐歌单标签
     *
     * @return
     */
    public void initRecPlaylistTag(TagTable.Builder entries) {
        String data = "{\"tags\":{\"method\":\"get_all_categories\",\"param\":{\"qq\":\"\"},\"module\":\"playlist.PlaylistAllCategoriesServer\"}}";
        String playlistTagBody = SdkCommon.qqPlaylistRequest(data)
                .executeAsStr();
        JSONObject playlistTagJson = JSONObject.parseObject(playlistTagBody);
        JSONArray tags = playlistTagJson.getJSONObject("tags").getJSONObject("data").getJSONArray("v_group");
        for (int i = 0, len = tags.size(); i < len; i++) {
            JSONArray tagArray = tags.getJSONObject(i).getJSONArray("v_item");
            for (int j = 0, s = tagArray.size(); j < s; j++) {
                JSONObject tagJson = tagArray.getJSONObject(j);

                String name = tagJson.getString("name");
                String id = tagJson.getString("id");

                entries.put(name, TagModule.NEW_PLAYLIST_QQ, id);
            }
        }
    }
}
