package net.doge.sdk.service.user.info.impl;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.service.music.GgPage;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.RegexUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.ArrayList;
import java.util.List;

public class GgUserInfoReq {
    private static final class Holder {
        static final GgUserInfoReq INSTANCE = new GgUserInfoReq();
    }

    private GgUserInfoReq() {
    }

    public static GgUserInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    private final String USER_DETAIL_GG_API = GgPage.ROOT + "user-%s.htm";
    private final String USER_PROGRAMS_GG_API = GgPage.ROOT + "user-thread-%s-%s.htm";

    // 没有公开头像或背景地址时不发起空请求。
    public void fillUserInfo(NetUserInfo userInfo) {
        userInfo.setSign("");
        if (userInfo.hasAvatarUrl())
            SdkTasks.loadImage(() -> userInfo.setAvatar(SdkUtil.getImageFromUrl(userInfo.getAvatarUrl())));
    }

    // 站点未允许查看用户主题时，结果为空。
    public CommonResult<NetMusicInfo> getMusicInfoInUser(NetUserInfo userInfo, int page, int limit) {
        String body = HttpRequest.get(String.format(USER_PROGRAMS_GG_API, userInfo.getId(), page))
                .executeAsStr();
        return GgPage.songs(Jsoup.parse(body, GgPage.ROOT), page, limit);
    }

    // 仅在资料卡存在时创建用户，权限提示页也可能返回 HTTP 200。
    public CommonResult<NetUserInfo> getUserInfo(String id) {
        String url = String.format(USER_DETAIL_GG_API, id);
        String body = HttpRequest.get(url)
                .executeAsStr();
        Document doc = Jsoup.parse(body, url);
        Element card = doc.selectFirst(".col-md-2.col-sm-12.text-center, .user-info");
        if (card == null) return CommonResult.create();
        String name = card.select("b, .username").text().trim();
        if (name.isEmpty()) return CommonResult.create();
        String avatarThumbUrl = card.select("img[src]").attr("abs:src");
        String count = RegexUtil.getGroup1("主题数\\s*[:：]\\s*(\\d{1,9})", doc.text());
        int programCount = count == null ? 0 : Integer.parseInt(count);

        NetUserInfo userInfo = new NetUserInfo();
        userInfo.setSource(NetResourceSource.GG);
        userInfo.setId(id);
        userInfo.setName(name);
        userInfo.setGender("保密");
        userInfo.setAvatarThumbUrl(avatarThumbUrl);
        userInfo.setAvatarUrl(avatarThumbUrl);
        userInfo.setProgramCount(programCount);
        if (!avatarThumbUrl.isEmpty())
            SdkTasks.loadImage(() -> userInfo.setAvatarThumb(SdkUtil.extractCover(avatarThumbUrl)));
        return new CommonResult<>(new ArrayList<>(List.of(userInfo)), 1);
    }
}
