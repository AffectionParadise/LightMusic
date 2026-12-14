package net.doge.sdk.service.radio.menu.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.infra.http.constant.Method;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class NcRadioMenuReq {
    private static final class Holder {
        static final NcRadioMenuReq INSTANCE = new NcRadioMenuReq();
    }

    private NcRadioMenuReq() {
    }

    public static NcRadioMenuReq getInstance() {
        return Holder.INSTANCE;
    }

    // 电台订阅者 API (网易云)
    private final String RADIO_SUBSCRIBERS_NC_API = "https://music.163.com/api/djradio/subscriber";

    /**
     * 获取电台订阅者
     *
     * @return
     */
    public CommonResult<NetUserInfo> getRadioSubscribers(NetRadioInfo radioInfo, int page, int limit) {
        List<NetUserInfo> res = new ArrayList<>();
        int t;

        String id = radioInfo.getId();
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String userInfoBody = SdkCommon.ncRequest(Method.POST, RADIO_SUBSCRIBERS_NC_API,
                        String.format("{\"id\":\"%s\",\"time\":-1,\"limit\":1000,\"total\":true}", id), options)
                .executeAsStr();
        JSONObject userInfoJson = JSONObject.parseObject(userInfoBody);
        JSONArray userArray = userInfoJson.getJSONArray("subscribers");
        t = userArray.size();
        for (int i = (page - 1) * limit, len = Math.min(userArray.size(), page * limit); i < len; i++) {
            JSONObject userJson = userArray.getJSONObject(i);

            String userId = userJson.getString("userId");
            String userName = userJson.getString("nickname");
            Integer gen = userJson.getIntValue("gender");
            String gender = gen == 0 ? "保密" : gen == 1 ? "♂ 男" : "♀ 女";
//                String sign = userJson.getString("signature");
            String avatarThumbUrl = userJson.getString("avatarUrl");
//                Integer follow = userJson.getIntValue("follows");
//                Integer fan = userJson.getIntValue("followeds");
//                Integer playlistCount = userJson.getIntValue("playlistCount");

            NetUserInfo userInfo = new NetUserInfo();
            userInfo.setId(userId);
            userInfo.setName(userName);
            userInfo.setGender(gender);
            userInfo.setAvatarThumbUrl(avatarThumbUrl);
//                userInfo.setSign(sign);
//                userInfo.setFollow(follow);
//                userInfo.setFan(fan);
//                userInfo.setPlaylistCount(playlistCount);
            SdkTasks.loadImage(userInfo, () -> {
                BufferedImage avatarThumb = SdkUtil.extractCover(avatarThumbUrl);
                userInfo.setAvatarThumb(avatarThumb);
            });

            res.add(userInfo);
        }

        return new CommonResult<>(res, t);
    }
}
