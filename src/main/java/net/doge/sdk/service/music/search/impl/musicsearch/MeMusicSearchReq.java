package net.doge.sdk.service.music.search.impl.musicsearch;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.text.HtmlUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MeMusicSearchReq {
    private static final class Holder {
        static final MeMusicSearchReq INSTANCE = new MeMusicSearchReq();
    }

    private MeMusicSearchReq() {
    }

    public static MeMusicSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 关键词搜索节目 API (猫耳)
    private final String SEARCH_PROGRAM_ME_API = "https://www.missevan.com/sound/getsearch";

    /**
     * 根据关键词获取节目
     */
    public CommonResult<NetMusicInfo> searchProgram(String subType, String keyword, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.PROGRAM_SEARCH.find(subType);

        String param = entry.value(TagModule.PROGRAM_SEARCH_ME);
        if (StringUtil.notEmpty(param)) {
            Map<String, Object> params = new HashMap<>();
            params.put("cid", param.trim());
            params.put("s", keyword);
            params.put("p", page);
            params.put("type", 3);
            params.put("page_size", limit);
            String musicInfoBody = HttpRequest.get(SEARCH_PROGRAM_ME_API)
                    .queryParams(params)
                    .executeAsStr();
            JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
            JSONObject data = musicInfoJson.getJSONObject("info");
            t = data.getJSONObject("pagination").getIntValue("count");
            JSONArray songArray = data.getJSONArray("Datas");
            for (int i = 0, len = songArray.size(); i < len; i++) {
                JSONObject songJson = songArray.getJSONObject(i);

                String songId = songJson.getString("id");
                String name = HtmlUtil.strip(songJson.getString("soundstr"));
                String artist = songJson.getString("username");
                String artistId = songJson.getString("user_id");
                Double duration = songJson.getDouble("duration") / 1000;
                String albumThumbUrl = TrackCover.first(songJson, "front_cover", "cover");

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.ME);
                musicInfo.setId(songId);
                musicInfo.setName(name);
                musicInfo.setArtist(artist);
                musicInfo.setArtistId(artistId);
                musicInfo.setAlbumThumbUrl(albumThumbUrl);
                musicInfo.setDuration(duration);

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }
}
