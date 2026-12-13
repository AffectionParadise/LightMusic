package net.doge.sdk.service.playlist.tag.impl.recplaylisttag;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;

import java.util.HashMap;
import java.util.Map;

public class KgRecPlaylistTagReq {
    private static final class Holder {
        static final KgRecPlaylistTagReq INSTANCE = new KgRecPlaylistTagReq();
    }

    private KgRecPlaylistTagReq() {
    }

    public static KgRecPlaylistTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌单标签 API (酷狗)
    private final String PLAYLIST_TAG_KG_API = "http://www2.kugou.kugou.com/yueku/v9/special/getSpecial";

    /**
     * 推荐歌单标签
     *
     * @return
     */
    public void initRecPlaylistTag(TagTable.Builder entries) {
        Map<String, Object> params = new HashMap<>();
        params.put("is_smarty", 1);
        String playlistTagBody = HttpRequest.get(PLAYLIST_TAG_KG_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject playlistTagJson = JSONObject.parseObject(playlistTagBody);
        JSONObject tagIds = playlistTagJson.getJSONObject("data").getJSONObject("tagids");
        final String[] cats = new String[]{"主题", "语种", "风格", "年代", "心情", "场景"};
        for (int i = 0, len = cats.length; i < len; i++) {
            JSONArray tagArray = tagIds.getJSONObject(cats[i]).getJSONArray("data");
            for (int j = 0, s = tagArray.size(); j < s; j++) {
                JSONObject tagJson = tagArray.getJSONObject(j);

                String name = tagJson.getString("name");
                String id = tagJson.getString("id");

                entries.put(name, TagModule.RECOMMEND_CAT_PLAYLIST_KG, id);
            }
        }
    }
}
