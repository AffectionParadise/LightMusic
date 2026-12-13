package net.doge.sdk.service.user.info.impl;

import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.text.HtmlUtil;
import net.doge.util.core.time.TimeUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class DbUserInfoReq {
    private static final class Holder {
        static final DbUserInfoReq INSTANCE = new DbUserInfoReq();
    }

    private DbUserInfoReq() {
    }

    public static DbUserInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 用户信息 API (豆瓣)
    private final String USER_DETAIL_DB_API = "https://www.douban.com/people/%s/";

    /**
     * 根据用户 id 补全用户信息(包括封面图、描述)
     */
    public void fillUserInfo(NetUserInfo userInfo) {
        String id = userInfo.getId();
        String userInfoBody = HttpRequest.get(String.format(USER_DETAIL_DB_API, id))
                .executeAsStr();
        Document doc = Jsoup.parse(userInfoBody);

        if (!userInfo.hasAccAge()) {
            String dt = RegexUtil.getGroup1("(\\d+\\-\\d+\\-\\d+)加入", doc.select(".pl").text());
            userInfo.setAccAge(TimeUtil.getAccAge(TimeUtil.dateToMs(dt)));
        }
        if (!userInfo.hasGender()) userInfo.setGender("保密");
        if (!userInfo.hasArea()) userInfo.setArea(doc.select(".user-info a").text());
        if (!userInfo.hasSign())
            userInfo.setSign(HtmlUtil.getPrettyText(doc.select("span#intro_display").first()));
//            if (!userInfo.hasFollow())
//                userInfo.setFollow(Integer.parseInt(doc.select(".home-follow span").first().text()));
//            if (!userInfo.hasFan())
//                userInfo.setFan(Integer.parseInt(doc.select(".home-fans span").first().text()));

        String avatarUrl = doc.select(".basic-info img").attr("src");
        if (!userInfo.hasAvatarUrl()) userInfo.setAvatarUrl(avatarUrl);
        SdkTasks.loadImage(() -> userInfo.setAvatar(SdkUtil.getImageFromUrl(avatarUrl)));
        SdkTasks.loadImage(() -> userInfo.setBgImg(SdkUtil.getImageFromUrl("")));
    }

    /**
     * 获取用户实体 (通过用户 id)
     *
     * @return
     */
    public CommonResult<NetUserInfo> getUserInfo(String id) {
        List<NetUserInfo> res = new ArrayList<>();
        Integer t = 1;

        String userInfoBody = HttpRequest.get(String.format(USER_DETAIL_DB_API, id))
                .executeAsStr();
        Document doc = Jsoup.parse(userInfoBody);

        Element h1 = doc.select(".info > h1").first();
        Elements img = doc.select(".basic-info img");

        if (h1 != null) {
            String userName = h1.ownText();
            if (StringUtil.notEmpty(userName)) {
                String gender = "保密";
                String avatarThumbUrl = img.attr("src");

                NetUserInfo userInfo = new NetUserInfo();
                userInfo.setSource(NetResourceSource.DB);
                userInfo.setId(id);
                userInfo.setName(userName);
                userInfo.setGender(gender);
                userInfo.setAvatarThumbUrl(avatarThumbUrl);
                SdkTasks.loadImage(() -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(avatarThumbUrl);
                    userInfo.setAvatarThumb(coverImgThumb);
                });

                res.add(userInfo);
            }
        }

        return new CommonResult<>(res, t);
    }
}
