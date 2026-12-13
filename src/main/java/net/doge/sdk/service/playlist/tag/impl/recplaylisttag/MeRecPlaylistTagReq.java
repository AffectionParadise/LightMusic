package net.doge.sdk.service.playlist.tag.impl.recplaylisttag;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;

public class MeRecPlaylistTagReq {
    private static final class Holder {
        static final MeRecPlaylistTagReq INSTANCE = new MeRecPlaylistTagReq();
    }

    private MeRecPlaylistTagReq() {
    }

    public static MeRecPlaylistTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌单标签 API (猫耳)
    private final String PLAYLIST_TAG_ME_API = "https://www.missevan.com/malbum/recommand";

    /**
     * 推荐歌单标签
     *
     * @return
     */
    public void initRecPlaylistTag(TagTable.Builder entries) {
        String playlistTagBody = HttpRequest.get(PLAYLIST_TAG_ME_API)
                .executeAsStr();
        JSONObject playlistTagJson = JSONObject.parseObject(playlistTagBody);
        JSONObject tags = playlistTagJson.getJSONObject("info");
        final String[] cats = new String[]{"主题", "场景", "情感"};
        for (int i = 0, len = tags.size(); i < len; i++) {
            JSONArray tagArray = tags.getJSONArray(cats[i]);
            for (int j = 0, s = tagArray.size(); j < s; j++) {
                JSONArray tagJsonArray = tagArray.getJSONArray(j);

                String name = tagJsonArray.getString(1);
                String id = tagJsonArray.getString(0);

                entries.put(name, TagModule.NEW_PLAYLIST_ME, id);
            }
        }
    }
}
