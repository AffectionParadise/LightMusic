package net.doge.sdk.service.music.rcmd.impl.newmusic;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.SourceSupported;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.service.hf.HfCatalog;
import net.doge.sdk.service.hf.HfPages;

import java.util.HashMap;
import java.util.Map;

public class HfNewMusicReq {
    private static final class Holder {
        static final HfNewMusicReq INSTANCE = new HfNewMusicReq();
    }

    private HfNewMusicReq() {
    }

    public static HfNewMusicReq getInstance() {
        return Holder.INSTANCE;
    }

    // 全部音乐已按发布时间倒序排列，后续页使用 /music/page/{page}。
    private final String LATEST_HF_API = HfPages.BASE + "music";
    private final String RECOMMEND_NEW_MUSIC_HF_API = HfPages.BASE + "%s-%s.htm";

    public CommonResult<NetMusicInfo> getRecommendNewSong(String tag, int page, int limit) {
        String param = Tags.NEW_SONG.find(tag).value(TagModule.RECOMMEND_NEW_SONG_HF);
        if (TagTable.isDefault(tag) || "latest".equals(param)) {
            return HfCatalog.page(page, limit, SourceSupported.HF_SONG_PAGE_SIZE, number -> {
                HttpRequest request = HttpRequest.get(LATEST_HF_API);
                if (number > 1) request.pathSegment("page").pathSegment(Integer.toString(number));
                return HfPages.get(request);
            });
        }
        // 兼容旧版论坛分类及其时间排序参数。
        if (!param.startsWith("forum-")) return CommonResult.create();
        Map<String, Object> params = new HashMap<>();
        params.put("orderby", "tid");
        return HfCatalog.page(page, limit, limit, number -> HfPages.get(
                HttpRequest.get(String.format(RECOMMEND_NEW_MUSIC_HF_API, param, number))
                        .queryParams(params).cookie(SdkCommon.HF_COOKIE)));
    }
}
