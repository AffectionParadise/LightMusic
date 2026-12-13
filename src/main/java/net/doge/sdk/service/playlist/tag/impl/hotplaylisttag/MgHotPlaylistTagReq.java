package net.doge.sdk.service.playlist.tag.impl.hotplaylisttag;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;

public class MgHotPlaylistTagReq {
    private static final class Holder {
        static final MgHotPlaylistTagReq INSTANCE = new MgHotPlaylistTagReq();
    }

    private MgHotPlaylistTagReq() {
    }

    public static MgHotPlaylistTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌单标签 API (咪咕)
    private final String PLAYLIST_TAG_MG_API = "https://app.c.nf.migu.cn/MIGUM3.0/v1.0/template/musiclistplaza-taglist/release";

    /**
     * 歌单标签
     *
     * @return
     */
    public void initHotPlaylistTag(TagTable.Builder entries) {
        String playlistTagBody = HttpRequest.get(PLAYLIST_TAG_MG_API)
                .executeAsStr();
        JSONObject playlistTagJson = JSONObject.parseObject(playlistTagBody);
        JSONArray tags = playlistTagJson.getJSONArray("data");
        for (int i = 0, len = tags.size(); i < len; i++) {
            JSONArray tagArray = tags.getJSONObject(i).getJSONArray("content");
            for (int j = 0, s = tagArray.size(); j < s; j++) {
                JSONArray tagJsonArray = tagArray.getJSONObject(j).getJSONArray("texts");

                String name = tagJsonArray.getString(0);
                String id = tagJsonArray.getString(1);

                entries.put(name, TagModule.CAT_PLAYLIST_MG, id);
            }
        }
    }
}
