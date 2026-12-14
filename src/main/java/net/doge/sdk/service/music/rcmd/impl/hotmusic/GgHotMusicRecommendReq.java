package net.doge.sdk.service.music.rcmd.impl.hotmusic;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.service.music.GgPage;
import org.jsoup.Jsoup;

public class GgHotMusicRecommendReq {
    private static final class Holder {
        static final GgHotMusicRecommendReq INSTANCE = new GgHotMusicRecommendReq();
    }

    private GgHotMusicRecommendReq() {
    }

    public static GgHotMusicRecommendReq getInstance() {
        return Holder.INSTANCE;
    }

    // 热歌 API (咕咕咕音乐)
    private final String HOT_MUSIC_GG_API = GgPage.ROOT + "%s.htm";

    // 热门、月榜、周榜和日榜地址最后一段为榜单编号，普通版块才拼接页码。
    public CommonResult<NetMusicInfo> getHotMusic(String tag, int page, int limit) {
        String param = Tags.HOT_SONG.find(tag).value(TagModule.HOT_MUSIC_GG);
        if (param.isBlank()) return CommonResult.create();
        String path = param.startsWith("index-0-") ? param : param + "-" + page;
        String body = HttpRequest.get(String.format(HOT_MUSIC_GG_API, path))
                .executeAsStr();
        return GgPage.songs(Jsoup.parse(body, GgPage.ROOT), page, limit);
    }
}
