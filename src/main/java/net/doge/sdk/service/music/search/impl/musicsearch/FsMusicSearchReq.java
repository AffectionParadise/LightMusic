package net.doge.sdk.service.music.search.impl.musicsearch;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.core.text.HtmlUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FsMusicSearchReq {
    private static final class Holder {
        static final FsMusicSearchReq INSTANCE = new FsMusicSearchReq();
    }

    private FsMusicSearchReq() {
    }

    public static FsMusicSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 关键词搜索歌曲 API (5sing)
    private final String SEARCH_MUSIC_FS_API = "http://search.5sing.kugou.com/home/json";

    /**
     * 根据关键词获取歌曲
     */
    public CommonResult<NetMusicInfo> searchMusic(String keyword, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;

        Map<String, Object> params = new HashMap<>();
        params.put("keyword", keyword);
        params.put("sort", 1);
        params.put("page", page);
        params.put("filter", 0);
        params.put("type", 0);
        String musicInfoBody = HttpRequest.get(SEARCH_MUSIC_FS_API)
                .queryParams(params)
                .executeAsStr();
        // 关键词过长会返回空 Body
        if (StringUtil.notEmpty(musicInfoBody)) {
            JSONObject data = JSONObject.parseObject(musicInfoBody);
            t = data.getJSONObject("pageInfo").getIntValue("totalPages") * limit;
            JSONArray songArray = data.getJSONArray("list");
            if (JsonUtil.notEmpty(songArray)) {
                for (int i = 0, len = songArray.size(); i < len; i++) {
                    JSONObject songJson = songArray.getJSONObject(i);

                    String songId = songJson.getString("songId");
                    String songType = songJson.getString("typeEname");
                    String id = songType + "_" + songId;
                    String songName = HtmlUtil.strip(songJson.getString("songName"));
                    String artist = HtmlUtil.strip(songJson.getString("singer"));
                    String artistId = songJson.getString("singerId");
                    String albumThumbUrl = TrackCover.first(songJson, "cover_url", "pictureUrl", "cover");

                    NetMusicInfo musicInfo = new NetMusicInfo();
                    musicInfo.setSource(NetResourceSource.FS);
                    musicInfo.setId(id);
                    musicInfo.setName(songName);
                    musicInfo.setArtist(artist);
                    musicInfo.setArtistId(artistId);
                    musicInfo.setAlbumThumbUrl(albumThumbUrl);

                    r.add(musicInfo);
                }
            }
        }
        return new CommonResult<>(r, t);
    }
}
