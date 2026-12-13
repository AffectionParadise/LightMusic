package net.doge.sdk.service.comment.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.i18n.I18n;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.model.NetCommentInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.base.NetResource;
import net.doge.sdk.common.SdkCommon;
import net.doge.catalog.query.CommonResult;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.PageUtil;
import net.doge.infra.http.HttpRequest;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.core.time.TimeUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BiCommentReq {
    private static final class Holder {
        static final BiCommentReq INSTANCE = new BiCommentReq();
    }

    private BiCommentReq() {
    }

    public static BiCommentReq getInstance() {
        return Holder.INSTANCE;
    }

    // 评论 API (哔哩哔哩)
    private final String COMMENTS_BI_API = "https://api.bilibili.com/x/v2/reply";

    /**
     * 获取评论
     */
    public CommonResult<NetCommentInfo> getComments(NetResource resource, String type, int page, int limit) {
        List<NetCommentInfo> res = new ArrayList<>();
        int total;

        boolean isVideo = resource instanceof NetMvInfo;
        String id = resource.getId();
        boolean hotOnly = I18n.getText("filter.hotComment").equals(type);

        int lim = Math.min(20, limit);
        Map<String, Object> params = new HashMap<>();
        params.put("type", isVideo ? 1 : 14);
        params.put("oid", id);
        params.put("sort", hotOnly ? 1 : 0);
        params.put("pn", page);
        params.put("ps", lim);
        String commentInfoBody = HttpRequest.get(COMMENTS_BI_API)
                .queryParams(params)
                .cookie(SdkCommon.BI_COOKIE)
                .executeAsStr();
        JSONObject commentInfoJson = JSONObject.parseObject(commentInfoBody);
        JSONObject data = commentInfoJson.getJSONObject("data");
        int count = data.getJSONObject("page").getIntValue("count");
        total = PageUtil.totalPage(count, lim) * limit;
        JSONArray commentArray = data.getJSONArray("replies");
        if (JsonUtil.notEmpty(commentArray)) {
            for (int i = 0, len = commentArray.size(); i < len; i++) {
                JSONObject commentJson = commentArray.getJSONObject(i);
                JSONObject member = commentJson.getJSONObject("member");

                String userId = commentJson.getString("mid");
                String username = member.getString("uname");
                String profileUrl = member.getString("avatar");
                String content = commentJson.getJSONObject("content").getString("message");
                String time = TimeUtil.msToPhrase(commentJson.getLong("ctime") * 1000);
                Integer likedCount = commentJson.getIntValue("like");

                NetCommentInfo commentInfo = new NetCommentInfo();
                commentInfo.setSource(NetResourceSource.BI);
                commentInfo.setUserId(userId);
                commentInfo.setUsername(username);
                commentInfo.setProfileUrl(profileUrl);
                commentInfo.setContent(content);
                commentInfo.setTime(time);
                commentInfo.setLikedCount(likedCount);

                String finalProfileUrl1 = profileUrl;
                SdkTasks.loadImage(() -> {
                    BufferedImage profile = SdkUtil.extractProfile(finalProfileUrl1);
                    commentInfo.setProfile(profile);
                });

                res.add(commentInfo);

                // 回复
                JSONArray replies = commentJson.getJSONArray("replies");
                if (JsonUtil.isEmpty(replies)) continue;
                for (int j = 0, s = replies.size(); j < s; j++) {
                    JSONObject cj = replies.getJSONObject(j);
                    JSONObject mem = cj.getJSONObject("member");

                    userId = cj.getString("mid");
                    username = mem.getString("uname");
                    profileUrl = mem.getString("avatar");
                    content = cj.getJSONObject("content").getString("message");
                    time = TimeUtil.msToPhrase(cj.getLong("ctime") * 1000);
                    likedCount = cj.getIntValue("like");

                    NetCommentInfo ci = new NetCommentInfo();
                    ci.setSource(NetResourceSource.BI);
                    ci.setSub(true);
                    ci.setUserId(userId);
                    ci.setUsername(username);
                    ci.setProfileUrl(profileUrl);
                    ci.setContent(content);
                    ci.setTime(time);
                    ci.setLikedCount(likedCount);

                    String finalProfileUrl = profileUrl;
                    SdkTasks.loadImage(() -> {
                        BufferedImage profile = SdkUtil.extractProfile(finalProfileUrl);
                        ci.setProfile(profile);
                    });

                    res.add(ci);
                }
            }
        }

        return new CommonResult<>(res, total);
    }
}
