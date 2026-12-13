package net.doge.sdk.service.comment.impl;

import net.doge.catalog.model.NetCommentInfo;
import net.doge.catalog.model.base.NetResource;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.time.TimeUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HfCommentReq {
    private static final class Holder {
        static final HfCommentReq INSTANCE = new HfCommentReq();
    }

    private HfCommentReq() {
    }

    public static HfCommentReq getInstance() {
        return Holder.INSTANCE;
    }

    // 评论 API (音乐磁场)
    private final String COMMENTS_HF_API = "https://www.hifiti.net/thread-%s-%s.htm";

    /**
     * 获取评论
     */
    public CommonResult<NetCommentInfo> getComments(NetResource resource, int page, int limit) {
        List<NetCommentInfo> res = new ArrayList<>();
        int total;

        String id = resource.getId();

        Map<String, Object> params = new HashMap<>();
        params.put("sort", "desc");
        String commentInfoBody = HttpRequest.get(String.format(COMMENTS_HF_API, id, page))
                .queryParams(params)
                .cookie(SdkCommon.HF_COOKIE)
                .executeAsStr();
        Document doc = Jsoup.parse(commentInfoBody);
        Elements comments = doc.select("li.media.post");
        Elements ap = doc.select("a.page-link");
        String ts = RegexUtil.getGroup1("(\\d+)", ap.isEmpty() ? "" : ap.get(ap.size() - 1).text());
        if (StringUtil.isEmpty(ts))
            ts = RegexUtil.getGroup1("(\\d+)", ap.isEmpty() ? "" : ap.get(ap.size() - 2).text());
        boolean hasTs = StringUtil.notEmpty(ts);
        if (hasTs) total = Integer.parseInt(ts) * limit;
        else total = limit;
        for (int i = 0, len = comments.size(); i < len; i++) {
            Element comment = comments.get(i);

            Element msg = comment.select(".message.mt-1.break-all").first();
            if (msg == null) continue;

            String username = comment.select(".username").text();
            String userId = RegexUtil.getGroup1("user-(\\d+)\\.htm", comment.select(".username a").attr("href"));
            String profileUrl = "https://www.hifiti.net/" + comment.select("img").attr("src");
            String content = msg.text();
            if (StringUtil.isEmpty(content)) content = msg.text().trim();
            String time = TimeUtil.strToPhrase(comment.select(".date.text-grey.ml-2").text());

            NetCommentInfo commentInfo = new NetCommentInfo();
            commentInfo.setSource(NetResourceSource.HF);
            commentInfo.setUsername(username);
            commentInfo.setUserId(userId);
            commentInfo.setProfileUrl(profileUrl);
            commentInfo.setContent(content);
            commentInfo.setTime(time);
            String finalProfileUrl1 = profileUrl;
            SdkTasks.loadImage(() -> {
                BufferedImage profile = SdkUtil.extractProfile(finalProfileUrl1);
                commentInfo.setProfile(profile);
            });

            res.add(commentInfo);

            // 被回复的评论
            Elements bq = msg.select("blockquote");
            if (bq.isEmpty()) continue;

            username = bq.select("a").text().trim();
            userId = RegexUtil.getGroup1("user-(\\d+)\\.htm", comment.select("a").attr("href"));
            profileUrl = "https://www.hifiti.net/" + bq.select("img").attr("src");
            content = bq.first().ownText();

            NetCommentInfo ci = new NetCommentInfo();
            ci.setSource(NetResourceSource.HF);
            ci.setSub(true);
            ci.setUsername(username);
            ci.setUserId(userId);
            ci.setProfileUrl(profileUrl);
            ci.setContent(content);
            String finalProfileUrl = profileUrl;

            SdkTasks.loadImage(() -> {
                BufferedImage profile = SdkUtil.extractProfile(finalProfileUrl);
                ci.setProfile(profile);
            });

            res.add(ci);
        }

        return new CommonResult<>(res, total);
    }
}
