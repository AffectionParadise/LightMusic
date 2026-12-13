package net.doge.sdk.service.mv.rcmd.impl;

import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class LzRecommendMvReq {
    private static final class Holder {
        static final LzRecommendMvReq INSTANCE = new LzRecommendMvReq();
    }

    private LzRecommendMvReq() {
    }

    public static LzRecommendMvReq getInstance() {
        return Holder.INSTANCE;
    }

    // 视频 API (李志)
    private final String VIDEO_LZ_API = "https://www.lizhinb.com/ssp/";

    /**
     * 视频
     */
    public CommonResult<NetMvInfo> getVideo(String tag, int page, int limit) {
        List<NetMvInfo> r = new ArrayList<>();
        int t;
        TagTable.Entry entry = Tags.MV.find(tag);

        String param = entry.value(TagModule.VIDEO_LZ);
        boolean isAll = StringUtil.isEmpty(param);
        String mvInfoBody = HttpRequest.get(VIDEO_LZ_API)
                .executeAsStr();
        Document doc = Jsoup.parse(mvInfoBody);
        Elements mvArray = doc.select(".nbvp-wall-card" + (isAll ? "" : String.format("[data-cats=\"%s\"]", param)));
        t = mvArray.size();
        for (int i = (page - 1) * limit, len = Math.min(mvArray.size(), page * limit); i < len; i++) {
            Element mv = mvArray.get(i);
            Elements title = mv.select(".nbvp-wall-title");

            String id = RegexUtil.getGroup1("lz-video/(.*?)/", mv.attr("data-seo-url"));
            String mvName = title.text();
            String artistName = "李志";
            String coverImgUrl = mv.attr("data-poster");

            NetMvInfo mvInfo = new NetMvInfo();
            mvInfo.setSource(NetResourceSource.LZ);
            mvInfo.setId(id);
            mvInfo.setName(mvName);
            mvInfo.setArtist(artistName);
            mvInfo.setCoverImgUrl(coverImgUrl);
            SdkTasks.loadImage(() -> {
                BufferedImage coverImgThumb = SdkUtil.extractMvCover(coverImgUrl);
                mvInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(mvInfo);
        }
        return new CommonResult<>(r, t);
    }
}
