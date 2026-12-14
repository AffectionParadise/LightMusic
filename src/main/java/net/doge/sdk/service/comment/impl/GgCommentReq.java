package net.doge.sdk.service.comment.impl;

import net.doge.catalog.model.NetCommentInfo;
import net.doge.catalog.model.base.NetResource;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.service.music.GgPage;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.time.TimeUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GgCommentReq {
    private static final class Holder {
        static final GgCommentReq INSTANCE = new GgCommentReq();
    }

    private GgCommentReq() {
    }

    public static GgCommentReq getInstance() {
        return Holder.INSTANCE;
    }

    private final String COMMENTS_GG_API = GgPage.ROOT + "thread-%s-%s.htm";

    // 引用单独显示，分页统计只计算顶层评论。
    public CommonResult<NetCommentInfo> getComments(NetResource resource, int page, int limit) {
        String url = String.format(COMMENTS_GG_API, resource.getId(), page);
        Map<String, Object> params = new HashMap<>();
        params.put("sort", "desc");
        String body = HttpRequest.get(url)
                .queryParams(params)
                .executeAsStr();
        Document doc = Jsoup.parse(body, url);
        List<NetCommentInfo> res = new ArrayList<>();
        int count = 0;
        for (Element comment : doc.select("li.post")) {
            Element message = comment.selectFirst(".message:not([isfirst=1])");
            if (message == null) continue;
            Element quote = message.selectFirst("blockquote");
            if (quote != null) quote.remove();
            String content = message.text().trim();
            String time = TimeUtil.strToPhrase(comment.select(".date").text());
            res.add(entry(comment, content, time, false));
            count++;
            if (quote != null) {
                String quoted = quote.ownText().trim();
                if (quoted.isEmpty()) quoted = quote.select("p, .message").text();
                res.add(entry(quote, quoted, "", true));
            }
        }
        int pages = GgPage.pages(doc);
        int total = pages > 1 ? (int) Math.min(Integer.MAX_VALUE, (long) pages * limit) : count;
        return new CommonResult<>(res, total);
    }

    // 引用与正文分别从自身的用户链接解析昵称和头像。
    private NetCommentInfo entry(Element row, String content, String time, boolean sub) {
        var author = row.select(sub ? "a[href*=user-]" : ".username a");
        String username = author.text().trim();
        String userId = RegexUtil.getGroup1("user-(\\d+)\\.htm", author.attr("href"));
        String profileUrl = row.select("a[href*=user-] img[src]").attr("abs:src");
        if (profileUrl.isEmpty() && sub) profileUrl = row.select("img[src]").attr("abs:src");

        NetCommentInfo info = new NetCommentInfo();
        info.setSource(NetResourceSource.GG);
        info.setSub(sub);
        info.setUsername(username);
        info.setUserId(userId);
        info.setProfileUrl(profileUrl);
        info.setContent(content);
        info.setTime(time);
        if (!profileUrl.isEmpty()) SdkTasks.loadImage(() -> info.setProfile(SdkUtil.extractProfile(info.getProfileUrl())));
        return info;
    }
}
