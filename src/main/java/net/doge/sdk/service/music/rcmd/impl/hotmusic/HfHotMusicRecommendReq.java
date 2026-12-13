package net.doge.sdk.service.music.rcmd.impl.hotmusic;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.service.hf.HfCatalog;
import net.doge.sdk.service.hf.HfPages;

public class HfHotMusicRecommendReq {
    private static final class Holder {
        static final HfHotMusicRecommendReq INSTANCE = new HfHotMusicRecommendReq();
    }

    private HfHotMusicRecommendReq() {
    }

    public static HfHotMusicRecommendReq getInstance() {
        return Holder.INSTANCE;
    }

    // 周下载榜提供真实曲目，周搜索榜仅返回检索词。
    private final String WEEKLY_HF_API = HfPages.BASE + "top/week/download";
    private final String HOT_MUSIC_HF_API = HfPages.BASE + "%s-%s.htm";

    public CommonResult<NetMusicInfo> getHotMusic(String tag, int page, int limit) {
        String param = Tags.HOT_SONG.find(tag).value(TagModule.HOT_MUSIC_HF);
        if (TagTable.isDefault(tag) || "weekly".equals(param)) {
            return HfCatalog.page(page, limit, HfCatalog.RANKS_PER_PAGE, number -> {
                HttpRequest request = HttpRequest.get(WEEKLY_HF_API);
                if (number > 1) request.pathSegment(Integer.toString(number));
                return HfPages.get(request);
            });
        }
        // 仍支持旧版标签表中的论坛路由。
        if (!param.startsWith("forum-") && !param.startsWith("index")) return CommonResult.create();
        return HfCatalog.page(page, limit, limit, number -> HfPages.get(
                HttpRequest.get(String.format(HOT_MUSIC_HF_API, param, number)).cookie(SdkCommon.HF_COOKIE)));
    }
}
