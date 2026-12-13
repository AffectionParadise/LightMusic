package net.doge.sdk.service.music.tag.impl.musicsearchtag;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;

import java.util.Set;

public class MeMusicSearchTagReq {
    private static final class Holder {
        static final MeMusicSearchTagReq INSTANCE = new MeMusicSearchTagReq();
    }

    private MeMusicSearchTagReq() {
    }

    public static MeMusicSearchTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 搜索子标签 (猫耳)
    private final String PROGRAM_SEARCH_TAG_ME_API = "https://www.missevan.com/sound/getcatalogleaves";

    /**
     * 加载节目搜索子标签
     *
     * @return
     */
    public void initProgramSearchTag(TagTable.Builder entries) {
        int c = 1;
        String playlistTagBody = HttpRequest.get(PROGRAM_SEARCH_TAG_ME_API)
                .executeAsStr();
        JSONArray tags = JSONArray.parseArray(playlistTagBody);
        for (int i = 0, len = tags.size(); i < len; i++) {
            JSONObject son = tags.getJSONObject(i).getJSONObject("son");
            Set<String> keys = son.keySet();
            for (String key : keys) {
                JSONObject obj = son.getJSONObject(key);

                String name = obj.getString("catalog_name");
                String id = obj.getString("id");

                entries.put(name, TagModule.PROGRAM_SEARCH_ME, id);
            }
        }
    }
}
