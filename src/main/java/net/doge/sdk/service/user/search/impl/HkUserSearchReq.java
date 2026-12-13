package net.doge.sdk.service.user.search.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HkUserSearchReq {
    private static final class Holder {
        static final HkUserSearchReq INSTANCE = new HkUserSearchReq();
    }

    private HkUserSearchReq() {
    }

    public static HkUserSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 关键词搜索用户 API (好看)
    private final String SEARCH_USER_HK_API
            = "https://haokan.baidu.com/haokan/ui-search/pc/search/author";

    /**
     * 根据关键词获取用户
     */
    public CommonResult<NetUserInfo> searchUsers(String keyword, int page, int limit) {
        List<NetUserInfo> r = new ArrayList<>();
        int t;

        Map<String, Object> params = new HashMap<>();
        params.put("pn", page);
        params.put("query", keyword);
        params.put("rn", limit);
        params.put("timestamp", "1683718494563");
        params.put("type", "author");
        params.put("version", 1);
        String userInfoBody = HttpRequest.get(SEARCH_USER_HK_API)
                .queryParams(params)
                .cookie(SdkCommon.HK_COOKIE)
                .executeAsStr();
        JSONObject userInfoJson = JSONObject.parseObject(userInfoBody);
        JSONObject data = userInfoJson == null ? null : userInfoJson.getJSONObject("data");
        if (data == null) return CommonResult.create();
        t = data.getIntValue("has_more") == 1 ? (page + 1) * limit : page * limit;
        JSONArray userArray = data.getJSONArray("list");
        if (userArray == null) return CommonResult.create();
        for (int i = 0, len = userArray.size(); i < len; i++) {
            JSONObject userJson = userArray.getJSONObject(i);

            String userId = userJson.getString("appid");
            String userName = userJson.getString("name");
            String gender = "保密";
            String avatarThumbUrl = userJson.getString("author_icon");
            Integer fan = userJson.getIntValue("fansCnt");
            Integer programCount = userJson.getIntValue("videoCnt");

            NetUserInfo userInfo = new NetUserInfo();
            userInfo.setSource(NetResourceSource.HK);
            userInfo.setId(userId);
            userInfo.setName(userName);
            userInfo.setGender(gender);
            userInfo.setAvatarThumbUrl(avatarThumbUrl);
            userInfo.setFan(fan);
            userInfo.setProgramCount(programCount);

            SdkTasks.loadImage(userInfo, () -> {
                BufferedImage avatarThumb = SdkUtil.extractCover(avatarThumbUrl);
                userInfo.setAvatarThumb(avatarThumb);
            });

            r.add(userInfo);
        }
        return new CommonResult<>(r, t);
    }
}
