package net.doge.sdk.service.user.info.impl;

import net.doge.catalog.model.NetUserInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

import java.util.HashMap;
import java.util.Map;

public class DtUserInfoReq {
    private static final class Holder {
        static final DtUserInfoReq INSTANCE = new DtUserInfoReq();
    }

    private DtUserInfoReq() {
    }

    public static DtUserInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 用户信息 API (堆糖)
    private final String USER_DETAIL_DT_API = "https://www.duitang.com/people/";

    /**
     * 根据用户 id 补全用户信息(包括封面图、描述)
     */
    public void fillUserInfo(NetUserInfo userInfo) {
        String id = userInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        String userInfoBody = HttpRequest.get(USER_DETAIL_DT_API)
                .queryParams(params)
                .executeAsStr();
        Document doc = Jsoup.parse(userInfoBody);
        Elements a = doc.select(".people-funs a");

        if (!userInfo.hasGender()) userInfo.setGender("保密");
        if (!userInfo.hasSign())
            userInfo.setSign(doc.select(".people-desc").text().trim());
        if (!userInfo.hasProgramCount()) {
            String s = doc.select("ul.people-nav li a").get(1).select("u").text().trim();
            if (StringUtil.notEmpty(s)) userInfo.setProgramCount(Integer.parseInt(s));
        }
        if (!userInfo.hasFollow())
            userInfo.setFollow(Integer.parseInt(RegexUtil.getGroup1("(\\d+)", a.first().text())));
        if (!userInfo.hasFan())
            userInfo.setFan(Integer.parseInt(RegexUtil.getGroup1("(\\d+)", a.last().text())));

        String avatarUrl = doc.select("a.people-avatar img").attr("src").replaceFirst("\\.thumb\\.\\d+_\\d+_\\w+", "");
        if (!userInfo.hasAvatarUrl()) userInfo.setAvatarUrl(avatarUrl);
        SdkTasks.loadImage(() -> userInfo.setAvatar(SdkUtil.getImageFromUrl(avatarUrl)));

        String bgImgUrl = doc.select("img.header-bg").attr("src");
        if (!userInfo.hasBgImgUrl()) userInfo.setBgImgUrl(bgImgUrl);
        SdkTasks.loadImage(() -> userInfo.setBgImg(SdkUtil.getImageFromUrl(bgImgUrl)));
    }
}
