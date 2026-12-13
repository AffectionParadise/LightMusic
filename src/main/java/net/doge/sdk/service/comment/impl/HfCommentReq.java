package net.doge.sdk.service.comment.impl;

import net.doge.catalog.model.NetCommentInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.NetResource;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.i18n.I18n;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.service.comment.CommentReq;
import net.doge.sdk.service.hf.HfCatalog;
import net.doge.sdk.service.hf.HfPages;
import net.doge.sdk.service.music.info.impl.musicurl.EmbeddedTrack;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.time.TimeUtil;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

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

    // 旧版论坛评论 API。
    private final String COMMENTS_HF_API = HfPages.BASE + "thread-%s-%s.htm";

    // 保留旧调用入口的时间倒序。
    public CommonResult<NetCommentInfo> getComments(NetResource resource, int page, int limit) {
        return getComments(resource, I18n.getText("filter.newComment"), page, limit, "");
    }

    // 新版歌曲页不再提供论坛楼层，只对播放器明确绑定的曲目查询原平台评论。
    public CommonResult<NetCommentInfo> getComments(NetResource resource, String type, int page, int limit, String cursor) {
        String id = resource.getId();
        if (!(resource instanceof NetMusicInfo) || !HfPages.validId(id) || page < 1 || limit < 1)
            return CommonResult.create();
        Document doc = HfPages.detail(id);
        if (doc.selectFirst("li.media.post") == null) {
            NetMusicInfo track = EmbeddedTrack.find(doc);
            if (track != null) return CommentReq.getInstance().getComments(track, type, page, limit, cursor);
            if (doc.selectFirst(".abc-thread-content") != null) return CommonResult.create();
        }
        if (page > 1 || doc.selectFirst("li.media.post") == null) {
            Map<String, Object> params = new HashMap<>();
            params.put("sort", "desc");
            doc = HfPages.get(HttpRequest.get(String.format(COMMENTS_HF_API, id, page))
                    .queryParams(params)
                    .cookie(SdkCommon.HF_COOKIE));
        }
        return comments(doc, page, limit);
    }

    // 主评论不重复包含引用内容，引用作者、头像与楼层作者分别解析。
    static CommonResult<NetCommentInfo> comments(Document doc, int page, int limit) {
        List<NetCommentInfo> result = new ArrayList<>();
        int size = 0;
        for (Element post : doc.select("li.media.post")) {
            Element message = post.selectFirst(".message");
            if (message == null) continue;
            Element quote = message.selectFirst("blockquote");
            message.select("blockquote").remove();
            add(result, post, message.text(), false);
            if (quote != null) add(result, quote, quote.ownText(), true);
            size++;
        }
        int last = HfCatalog.lastPage(doc);
        int total = last > page ? last * limit : (page - 1) * limit + size;
        return new CommonResult<>(result, total);
    }

    // 缺少头像或时间时不请求站点首页，也不强制解析日期。
    private static void add(List<NetCommentInfo> result, Element node, String content, boolean sub) {
        if (content.isEmpty()) return;
        Element author = node.selectFirst(sub ? "a[href*=user-]" : ".username a");
        String username = author == null ? node.select(".username").text() : author.text();
        String userId = author == null ? null : RegexUtil.getGroup1("user-(\\d+)\\.htm", author.attr("href"));
        String profileUrl = HfCatalog.cover(node.selectFirst("img"));
        String date = node.select(".date").text();
        String time = date.isEmpty() ? "" : TimeUtil.strToPhrase(date);

        NetCommentInfo commentInfo = new NetCommentInfo();
        commentInfo.setSource(NetResourceSource.HF);
        commentInfo.setSub(sub);
        commentInfo.setUsername(username);
        commentInfo.setUserId(userId);
        commentInfo.setProfileUrl(profileUrl);
        commentInfo.setContent(content);
        commentInfo.setTime(time);
        if (StringUtil.notEmpty(profileUrl))
            SdkTasks.loadImage(() -> commentInfo.setProfile(SdkUtil.extractProfile(profileUrl)));
        result.add(commentInfo);
    }
}
