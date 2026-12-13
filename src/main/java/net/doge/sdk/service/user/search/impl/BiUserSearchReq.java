package net.doge.sdk.service.user.search.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class BiUserSearchReq {
    private static final class Holder {
        static final BiUserSearchReq INSTANCE = new BiUserSearchReq();
    }

    private BiUserSearchReq() {
    }

    public static BiUserSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 关键词搜索用户 API (哔哩哔哩)
//    private final String SEARCH_USER_BI_API = "https://api.bilibili.com/x/web-interface/search/type?search_type=bili_user&keyword=%s&page=%s";
    private final String SEARCH_USER_BI_API = "https://api.bilibili.com/x/web-interface/search/type";

    /**
     * 根据关键词获取用户
     */
    public CommonResult<NetUserInfo> searchUsers(String keyword, int page) {
        List<NetUserInfo> r = new ArrayList<>();
        int t = 0;

//        // 先对关键词编码，避免特殊符号的干扰
//        String encodedKeyword = UrlUtil.encodeAll(keyword);
//        String userInfoBody = HttpRequest.get(String.format(SEARCH_USER_BI_API, encodedKeyword, page))
//                .cookie(SdkCommon.BI_COOKIE)
//                .executeAsStr();
//        JSONObject userInfoJson = JSONObject.parseObject(userInfoBody);
//        JSONObject data = userInfoJson.getJSONObject("data");
//        JSONArray userArray = data.getJSONArray("result");
//        if (JsonUtil.notEmpty(userArray)) {
//            t = data.getIntValue("numResults");
//            for (int i = 0, len = userArray.size(); i < len; i++) {
//                JSONObject userJson = userArray.getJSONObject(i);
//
//                String userId = userJson.getString("mid");
//                String userName = userJson.getString("uname");
//                int gen = userJson.getIntValue("gender");
//                String gender = gen == 1 ? "♂ 男" : gen == 2 ? "♀ 女" : "保密";
//                String avatarThumbUrl = "https:" + userJson.getString("upic");
//                Integer programCount = userJson.getIntValue("videos");
//                Integer fan = userJson.getIntValue("fans");
//
//                NetUserInfo userInfo = new NetUserInfo();
//                userInfo.setSource(NetResourceSource.BI);
//                userInfo.setId(userId);
//                userInfo.setName(userName);
//                userInfo.setGender(gender);
//                userInfo.setAvatarThumbUrl(avatarThumbUrl);
//                userInfo.setProgramCount(programCount);
//                userInfo.setFan(fan);
//
//                SdkTasks.loadImage(() -> {
//                    BufferedImage avatarThumb = SdkUtil.extractCover(avatarThumbUrl);
//                    userInfo.setAvatarThumb(avatarThumb);
//                });
//
//                r.add(userInfo);
//            }
//        }

        Map<String, Object> params = new TreeMap<>();
        params.put("search_type", "bili_user");
        params.put("keyword", keyword);
        params.put("page", page);
        String userInfoBody = SdkCommon.biRequest(SEARCH_USER_BI_API, params)
                .executeAsStr();
        JSONObject userInfoJson = JSONObject.parseObject(userInfoBody);
        JSONObject data = userInfoJson == null ? null : userInfoJson.getJSONObject("data");
        if (data == null) return CommonResult.create();
        JSONArray userArray = data.getJSONArray("result");
        if (JsonUtil.notEmpty(userArray)) {
            t = data.getIntValue("numResults");
            for (int i = 0, len = userArray.size(); i < len; i++) {
                JSONObject userJson = userArray.getJSONObject(i);

                String userId = userJson.getString("mid");
                String userName = userJson.getString("uname");
                int gen = userJson.getIntValue("gender");
                String gender = gen == 1 ? "♂ 男" : gen == 2 ? "♀ 女" : "保密";
                String avatarThumbUrl = SdkUtil.artworkUrl(userJson.getString("upic"));
                Integer programCount = userJson.getIntValue("videos");
                Integer fan = userJson.getIntValue("fans");

                NetUserInfo userInfo = new NetUserInfo();
                userInfo.setSource(NetResourceSource.BI);
                userInfo.setId(userId);
                userInfo.setName(userName);
                userInfo.setGender(gender);
                userInfo.setAvatarThumbUrl(avatarThumbUrl);
                userInfo.setProgramCount(programCount);
                userInfo.setFan(fan);

                SdkTasks.loadImage(userInfo, () -> {
                    BufferedImage avatarThumb = SdkUtil.extractCover(avatarThumbUrl);
                    userInfo.setAvatarThumb(avatarThumb);
                });

                r.add(userInfo);
            }
        }
        return new CommonResult<>(r, t);
    }
}
