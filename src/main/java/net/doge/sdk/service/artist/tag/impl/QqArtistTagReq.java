package net.doge.sdk.service.artist.tag.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;

public class QqArtistTagReq {
    private static final class Holder {
        static final QqArtistTagReq INSTANCE = new QqArtistTagReq();
    }

    private QqArtistTagReq() {
    }

    public static QqArtistTagReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 分类歌手标签
     *
     * @return
     */
    public void initArtistTag(TagTable.Builder entries) {
        String artistTagBody = HttpRequest.post(SdkCommon.MAIN_QQ_API)
                .jsonBody("{\"comm\":{\"ct\":24,\"cv\":0},\"singerList\":{\"module\":\"Music.SingerListServer\",\"method\":\"get_singer_list\"," +
                        "\"param\":{\"area\":-100,\"sex\":-100,\"genre\":-100,\"index\":-100,\"sin\":0,\"cur_page\":1}}}")
                .executeAsStr();
        JSONObject artistTagJson = JSONObject.parseObject(artistTagBody);
        JSONObject data = artistTagJson.getJSONObject("singerList").getJSONObject("data").getJSONObject("tags");
        // 流派
        JSONArray genre = data.getJSONArray("genre");
        for (int i = 0, len = genre.size(); i < len; i++) {
            JSONObject tagJson = genre.getJSONObject(i);

            String name = tagJson.getString("name");
            if ("全部".equals(name)) continue;
            String id = tagJson.getString("id");

            entries.put(name, TagModule.ARTIST_RANK_QQ, String.format("-100 %s -100 -100", id));
        }
        // 首字母
        JSONArray index = data.getJSONArray("index");
        for (int i = 0, len = index.size(); i < len; i++) {
            JSONObject tagJson = index.getJSONObject(i);

            String name = tagJson.getString("name");
            if ("热门".equals(name)) continue;
            String id = tagJson.getString("id");

            entries.put(name, TagModule.ARTIST_RANK_QQ, String.format("-100 -100 %s -100", id));

            // 此处包含多个平台首字母同时初始化
            // 网易云
            entries.put(name, TagModule.CAT_ARTIST_NC, String.format("-1 -1 %s", "#".equals(name) ? "0" : String.valueOf((int) name.toUpperCase().charAt(0))));

            // 酷我
            if (!"#".equals(name)) entries.put(name, TagModule.ALL_ARTIST_KW, String.format("0 %s", name));

            // 千千
            entries.put(name, TagModule.CAT_ARTIST_QI, String.format("%s  ", "#".equals(name) ? "other" : name));

            // 猫耳
            entries.put(name, TagModule.CAT_CV_ME, String.format("%s", "#".equals(name) ? "0" : String.valueOf(name.charAt(0) - 64)));
        }
    }
}
