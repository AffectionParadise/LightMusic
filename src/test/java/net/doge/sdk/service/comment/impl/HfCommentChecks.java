package net.doge.sdk.service.comment.impl;

import net.doge.catalog.model.NetCommentInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.sdk.service.hf.HfPages;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

// 旧评论页可以没有头像、日期与数字页码，引用内容和用户编号必须独立解析。
public final class HfCommentChecks {
    public static void main(String[] args) {
        Document doc = Jsoup.parse("<li class='media post'><span class='username'><a href='user-12.htm'>甲</a></span>"
                + "<div class='message'><blockquote><a href='user-23.htm'>乙</a>原文</blockquote>回复</div></li>"
                + "<a class='page-link'>▶</a>", HfPages.BASE);
        CommonResult<NetCommentInfo> comments = HfCommentReq.comments(doc, 1, 30);
        if (comments.total != 1 || comments.data.size() != 2) throw new AssertionError("reply count");
        NetCommentInfo root = comments.data.get(0);
        NetCommentInfo quote = comments.data.get(1);
        if (root.hasProfileUrl() || !"12".equals(root.getUserId()) || !"回复".equals(root.getContent()))
            throw new AssertionError("parent");
        if (!quote.isSub() || !"23".equals(quote.getUserId()) || !"原文".equals(quote.getContent()))
            throw new AssertionError("quote");
        if (!HfCommentReq.comments(Jsoup.parse(""), 1, 30).data.isEmpty())
            throw new AssertionError("empty page");
    }
}
