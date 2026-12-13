package net.doge.sdk.service.user.info.impl;

import net.doge.catalog.model.NetUserInfo;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;

public class QqUserInfoReq {
    private static final class Holder {
        static final QqUserInfoReq INSTANCE = new QqUserInfoReq();
    }

    private QqUserInfoReq() {
    }

    public static QqUserInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据用户 id 补全用户信息(包括封面图、描述)
     */
    public void fillUserInfo(NetUserInfo userInfo) {
        userInfo.setSign("");
        SdkTasks.loadImage(() -> userInfo.setAvatar(SdkUtil.getImageFromUrl(userInfo.getAvatarUrl())));
        SdkTasks.loadImage(() -> userInfo.setBgImg(SdkUtil.getImageFromUrl("")));
    }
}
