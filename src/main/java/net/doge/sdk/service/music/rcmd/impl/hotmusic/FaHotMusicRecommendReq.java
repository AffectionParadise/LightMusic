package net.doge.sdk.service.music.rcmd.impl.hotmusic;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.util.TrackCover;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FaHotMusicRecommendReq {
    private static final class Holder {
        static final FaHotMusicRecommendReq INSTANCE = new FaHotMusicRecommendReq();
    }

    private FaHotMusicRecommendReq() {
    }

    public static FaHotMusicRecommendReq getInstance() {
        return Holder.INSTANCE;
    }

    // 发姐歌曲 API (发姐)
    private final String HOT_MUSIC_FA_API = "https://www.chatcyf.com/wp-admin/admin-ajax.php";

    /**
     * 发姐热门歌曲
     */
    public CommonResult<NetMusicInfo> getHotMusic(int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t;

        // 获取发姐请求参数
        String body = HttpRequest.get(SdkCommon.FA_RADIO_API)
                .executeAsStr();
        Document doc = Jsoup.parse(body);
        Elements ap = doc.select("#aplayer1");
        String _nonce = ap.attr("data-_nonce");

        Map<String, Object> params = new HashMap<>();
        params.put("action", "hermit");
        params.put("musicset", ap.attr("data-songs"));
        params.put("_nonce", _nonce);
        String songInfoBody = HttpRequest.get(HOT_MUSIC_FA_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject songInfoJson = JSONObject.parseObject(songInfoBody);
        JSONObject data = songInfoJson.getJSONObject("msg");
        JSONArray songArray = data.getJSONArray("songs");
        t = songArray.size();
        for (int i = (page - 1) * limit, len = Math.min(songArray.size(), page * limit); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String songId = songJson.getString("id");
            String name = songJson.getString("title");
            String artist = songJson.getString("author");
            String albumThumbUrl = TrackCover.first(songJson, "pic");

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.FA);
            musicInfo.setId(songId);
            musicInfo.setName(name);
            musicInfo.setArtist(artist);
            musicInfo.setAlbumThumbUrl(albumThumbUrl);

            r.add(musicInfo);
        }
        return new CommonResult<>(r, t);
    }
}
