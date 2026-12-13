package net.doge.sdk.service.user.info.impl;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.RegexUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class HkUserInfoReq {
    private static final class Holder {
        static final HkUserInfoReq INSTANCE = new HkUserInfoReq();
    }

    private HkUserInfoReq() {
    }

    public static HkUserInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 用户信息 API (好看)
    private final String USER_DETAIL_HK_API = "https://haokan.baidu.com/author/%s";

    /**
     * 根据用户 id 补全用户信息(包括封面图、描述)
     */
    public void fillUserInfo(NetUserInfo userInfo) {
        String id = userInfo.getId();
        String userInfoBody = HttpRequest.get(String.format(USER_DETAIL_HK_API, id))
                .cookie(SdkCommon.HK_COOKIE)
                .executeAsStr();
        JSONObject userInfoJson = JSONObject.parseObject(RegexUtil.getGroup1("\"author_info\":(\\{.*?\\})", userInfoBody));

        if (!userInfo.hasSign()) userInfo.setSign(userInfoJson.getString("wishes"));
        if (!userInfo.hasFan()) userInfo.setFan(userInfoJson.getIntValue("fansCnt"));
        if (!userInfo.hasProgramCount()) userInfo.setProgramCount(userInfoJson.getIntValue("videoCnt"));

        String avatarUrl = userInfoJson.getString("avatar");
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

        String userInfoBody = HttpRequest.get(String.format(USER_DETAIL_HK_API, id))
                .cookie(SdkCommon.HK_COOKIE)
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(RegexUtil.getGroup1("\"author_info\":(\\{.*?\\})", userInfoBody));

        String userId = data.getString("id");
        String userName = data.getString("name");
        String gender = "保密";
        String avatarThumbUrl = data.getString("avatar");
        Integer fan = data.getIntValue("fansCnt");
        Integer programCount = data.getIntValue("videoCnt");

        NetUserInfo userInfo = new NetUserInfo();
        userInfo.setSource(NetResourceSource.HK);
        userInfo.setId(userId);
        userInfo.setName(userName);
        userInfo.setGender(gender);
        userInfo.setAvatarThumbUrl(avatarThumbUrl);
        userInfo.setFan(fan);
        userInfo.setProgramCount(programCount);

        SdkTasks.loadImage(() -> {
            BufferedImage avatarThumb = SdkUtil.extractCover(avatarThumbUrl);
            userInfo.setAvatarThumb(avatarThumb);
        });

        res.add(userInfo);

        return new CommonResult<>(res, t);
    }
}
