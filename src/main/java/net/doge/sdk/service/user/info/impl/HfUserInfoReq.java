package net.doge.sdk.service.user.info.impl;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.source.SourceSupported;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.service.hf.HfCatalog;
import net.doge.sdk.service.hf.HfPages;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.StringUtil;
import org.jsoup.nodes.Document;

import java.util.Collections;

public class HfUserInfoReq {
    private static final class Holder {
        static final HfUserInfoReq INSTANCE = new HfUserInfoReq();
    }

    private HfUserInfoReq() {
    }

    public static HfUserInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 新版歌手合集与旧论坛用户使用独立的标识，旧收藏不会被误认成同编号的歌手。
    private final String SINGER_HF_API = HfPages.BASE + "singer";
    private final String USER_DETAIL_HF_API = HfPages.BASE + "user-%s.htm";
    private final String USER_PROGRAMS_HF_API = HfPages.BASE + "user-thread-%s-%s.htm";

    // 歌手详情从合集首屏读取头像、简介和实际歌曲数。
    public void fillUserInfo(NetUserInfo userInfo) {
        if (userInfo.getSign() == null || !userInfo.hasAvatarUrl()) {
            NetUserInfo profile = profile(userInfo.getId());
            if (profile == null) return;
            userInfo.setName(profile.getName());
            userInfo.setSign(profile.getSign());
            userInfo.setProgramCount(profile.getProgramCount());
            userInfo.setAvatarUrl(profile.getAvatarUrl());
            userInfo.setAvatarThumbUrl(profile.getAvatarThumbUrl());
        }
        if (userInfo.hasAvatarUrl() && !userInfo.hasAvatar())
            SdkTasks.loadImage(() -> userInfo.setAvatar(SdkUtil.getImageFromUrl(userInfo.getAvatarUrl())));
    }

    // 合集首页没有页码，第二页起追加独立路径段。
    private Document singer(String id, int page) {
        HttpRequest request = HttpRequest.get(SINGER_HF_API).pathSegment(id);
        if (page > 1) request.pathSegment(Integer.toString(page));
        return HfPages.get(request);
    }

    // 歌手只有在页面明确对应时才补入歌曲，合作曲目不能按单人覆盖。
    public CommonResult<NetMusicInfo> getMusicInfoInUser(NetUserInfo userInfo, int page, int limit) {
        String id = userInfo.getId();
        if (id != null && id.startsWith(HfPages.SINGER_PREFIX)) {
            String singerId = id.substring(HfPages.SINGER_PREFIX.length());
            if (!HfPages.validId(singerId)) return CommonResult.create();
            CommonResult<NetMusicInfo> result = HfCatalog.page(page, limit, SourceSupported.HF_SONG_PAGE_SIZE,
                    number -> singer(singerId, number));
            for (NetMusicInfo item : result.data)
                if (item.hasArtist() && item.getArtist().equals(userInfo.getName())) item.setArtistId(id);
            return result;
        }
        if (!HfPages.validId(id)) return CommonResult.create();
        return HfCatalog.page(page, limit, limit, number -> HfPages.get(
                HttpRequest.get(String.format(USER_PROGRAMS_HF_API, id, number)).cookie(SdkCommon.HF_COOKIE)));
    }

    // 个人资料不可用时返回空结果，不构造空白用户或读取不存在的主题数。
    public CommonResult<NetUserInfo> getUserInfo(String id) {
        NetUserInfo userInfo = profile(id);
        if (userInfo == null) return CommonResult.create();
        if (userInfo.hasAvatarUrl())
            SdkTasks.loadImage(() -> userInfo.setAvatarThumb(SdkUtil.extractCover(userInfo.getAvatarThumbUrl())));
        return new CommonResult<>(Collections.singletonList(userInfo), 1);
    }

    // 按编号类型解析歌手卡片或历史用户资料。
    private NetUserInfo profile(String id) {
        if (StringUtil.isEmpty(id)) return null;
        boolean isSinger = id.startsWith(HfPages.SINGER_PREFIX);
        String key = isSinger ? id.substring(HfPages.SINGER_PREFIX.length()) : id;
        if (!HfPages.validId(key)) return null;
        Document doc = isSinger ? singer(key, 1) : HfPages.get(
                HttpRequest.get(String.format(USER_DETAIL_HF_API, key)).cookie(SdkCommon.HF_COOKIE));
        String name = isSinger ? HfCatalog.singerName(doc.select("h1").text())
                : doc.select(".col-md-2.col-sm-12.text-center b").text();
        if (name.isEmpty() || isSinger && doc.selectFirst(".singer-list-title, .singer-brief-container") == null)
            return null;
        String sign = doc.select(".singer-brief-container, .user-sign").text();
        String avatarUrl = HfCatalog.cover(doc.selectFirst(isSinger ? "img.cover-1" : ".col-md-2.col-sm-12.text-center img"));
        String avatarThumbUrl = avatarUrl;
        int programCount = HfCatalog.count(doc);

        NetUserInfo userInfo = new NetUserInfo();
        userInfo.setSource(NetResourceSource.HF);
        userInfo.setId(id);
        userInfo.setName(name);
        userInfo.setSign(sign);
        userInfo.setAvatarThumbUrl(avatarThumbUrl);
        userInfo.setAvatarUrl(avatarUrl);
        if (programCount > 0) userInfo.setProgramCount(programCount);
        return userInfo;
    }
}
