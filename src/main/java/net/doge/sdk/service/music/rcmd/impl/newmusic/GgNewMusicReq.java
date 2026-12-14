package net.doge.sdk.service.music.rcmd.impl.newmusic;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.service.music.GgPage;
import org.jsoup.Jsoup;

import java.util.HashMap;
import java.util.Map;

public class GgNewMusicReq {
    private static final class Holder {
        static final GgNewMusicReq INSTANCE = new GgNewMusicReq();
    }

    private GgNewMusicReq() {
    }

    public static GgNewMusicReq getInstance() {
        return Holder.INSTANCE;
    }

    // 推荐新歌 API (咕咕咕音乐)
    private final String RECOMMEND_NEW_MUSIC_GG_API = GgPage.ROOT + "%s-%s.htm";

    // 按发帖顺序获取最新歌曲。
    public CommonResult<NetMusicInfo> getRecommendNewSong(String tag, int page, int limit) {
        String param = Tags.NEW_SONG.find(tag).value(TagModule.RECOMMEND_NEW_SONG_GG);
        if (param.isBlank()) return CommonResult.create();
        Map<String, Object> params = new HashMap<>();
        params.put("orderby", "tid");
        String body = HttpRequest.get(String.format(RECOMMEND_NEW_MUSIC_GG_API, param, page))
                .queryParams(params)
                .executeAsStr();
        return GgPage.songs(Jsoup.parse(body, GgPage.ROOT), page, limit);
    }
}
