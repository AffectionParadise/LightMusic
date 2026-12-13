package net.doge.sdk.service.comment.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetCommentInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.base.NetResource;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.i18n.I18n;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.fs.FsReqOptEnum;
import net.doge.sdk.provider.fs.FsReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.PageUtil;
import net.doge.util.core.time.TimeUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class FsCommentReq {
    private static final class Holder {
        static final FsCommentReq INSTANCE = new FsCommentReq();
    }

    private FsCommentReq() {
    }

    public static FsCommentReq getInstance() {
        return Holder.INSTANCE;
    }

    // 评论 API (5sing)
    private final String COMMENTS_FS_API = "http://service.5sing.kugou.com/%s/comments/list1";
    //  MV 评论 API (5sing)
    private final String MV_COMMENTS_FS_API = "http://service.5sing.kugou.com/mv/CommentList";

    /**
     * 获取评论
     */
    public CommonResult<NetCommentInfo> getComments(NetResource resource, String type, int page, int limit) {
        List<NetCommentInfo> res = new ArrayList<>();
        int total;

        String id = resource.getId();
        boolean hotOnly = I18n.getText("filter.hotComment").equals(type);
        boolean isMv = resource instanceof NetMvInfo;

        String url = "";
        Map<String, Object> params = new TreeMap<>();
        if (resource instanceof NetMusicInfo) {
            String[] sp = id.split("_");
            url = String.format(COMMENTS_FS_API, sp[0]);
            params.put("rootId", sp[1]);
            params.put("page", page);
            params.put("limit", limit);
        } else if (resource instanceof NetPlaylistInfo) {
            url = String.format(COMMENTS_FS_API, "dynamicSongList");
            params.put("rootId", id);
            params.put("page", page);
            params.put("limit", limit);
        } else if (isMv) {
            url = MV_COMMENTS_FS_API;
            params.put("mvId", id);
            params.put("page", page);
        }
        Map<FsReqOptEnum, Object> options = FsReqOptsBuilder.get(url);
        String commentInfoBody = SdkCommon.fsRequest(params, null, options)
                .executeAsStr();
        JSONObject commentInfoJson = JSONObject.parseObject(commentInfoBody);
        JSONObject data = commentInfoJson.getJSONObject("data");
        JSONArray commentArray = data.getJSONArray(hotOnly && isMv ? "hotList" : "comments");
        if (isMv) {
            if (hotOnly) total = commentArray.size();
            else {
                int count = data.getIntValue("count"), lim = 10;
                total = PageUtil.totalPage(count, lim) * limit;
            }
        } else total = data.getJSONObject("page").getIntValue("totalCount");
        if (isMv) {
            for (int i = 0, len = commentArray.size(); i < len; i++) {
                JSONObject commentJson = commentArray.getJSONObject(i);
                JSONObject userJson = commentJson.getJSONObject("user");

                String userId = userJson.getString("ID");
                String username = userJson.getString("NN");
                String profileUrl = userJson.getString("I");
                String content = commentJson.getString("content");
                Integer likeCount = commentJson.getIntValue("like");
                String time = TimeUtil.strToPhrase(commentJson.getString("createTime"));

                NetCommentInfo commentInfo = new NetCommentInfo();
                commentInfo.setSource(NetResourceSource.FS);
                commentInfo.setUserId(userId);
                commentInfo.setUsername(username);
                commentInfo.setProfileUrl(profileUrl);
                commentInfo.setContent(content);
                commentInfo.setLikedCount(likeCount);
                commentInfo.setTime(time);

                String finalProfileUrl1 = profileUrl;
                SdkTasks.loadImage(() -> {
                    BufferedImage profile = SdkUtil.extractProfile(finalProfileUrl1);
                    commentInfo.setProfile(profile);
                });

                res.add(commentInfo);

                // 回复
                JSONArray replies = commentJson.getJSONArray("replys");
                for (int j = 0, s = replies.size(); j < s; j++) {
                    JSONObject cj = replies.getJSONObject(j);
                    JSONObject uj = cj.getJSONObject("user");

                    userId = uj.getString("ID");
                    username = uj.getString("NN");
                    profileUrl = uj.getString("I");
                    content = cj.getString("content");
                    time = TimeUtil.strToPhrase(cj.getString("createTime"));

                    NetCommentInfo ci = new NetCommentInfo();
                    ci.setSource(NetResourceSource.FS);
                    ci.setSub(true);
                    ci.setUserId(userId);
                    ci.setUsername(username);
                    ci.setProfileUrl(profileUrl);
                    ci.setContent(content);
                    ci.setTime(time);

                    String finalProfileUrl = profileUrl;
                    SdkTasks.loadImage(() -> {
                        BufferedImage profile = SdkUtil.extractProfile(finalProfileUrl);
                        ci.setProfile(profile);
                    });

                    res.add(ci);
                }
            }
        } else {
            for (int i = 0, len = commentArray.size(); i < len; i++) {
                JSONObject commentJson = commentArray.getJSONObject(i);
                JSONObject userJson = commentJson.getJSONObject("user");

                String userId = userJson.getString("id");
                String username = userJson.getString("nickname");
                String profileUrl = userJson.getString("img");
                String content = commentJson.getString("content").trim();
                String time = TimeUtil.strToPhrase(commentJson.getString("createTime"));

                NetCommentInfo commentInfo = new NetCommentInfo();
                commentInfo.setSource(NetResourceSource.FS);
                commentInfo.setUserId(userId);
                commentInfo.setUsername(username);
                commentInfo.setProfileUrl(profileUrl);
                commentInfo.setContent(content);
                commentInfo.setTime(time);

                SdkTasks.loadImage(() -> {
                    BufferedImage profile = SdkUtil.extractProfile(profileUrl);
                    commentInfo.setProfile(profile);
                });

                res.add(commentInfo);
            }
        }

        return new CommonResult<>(res, total);
    }
}
