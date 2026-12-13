package net.doge.sdk.service.comment.impl;

import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetCommentInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.NetRankInfo;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.i18n.I18n;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.model.base.NetResource;
import net.doge.sdk.common.SdkCommon;
import net.doge.catalog.query.CommonResult;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.PageUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.infra.http.HttpRequest;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.core.time.TimeUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class QqCommentReq {
    private static final class Holder {
        static final QqCommentReq INSTANCE = new QqCommentReq();
    }

    private QqCommentReq() {
    }

    public static QqCommentReq getInstance() {
        return Holder.INSTANCE;
    }

    // 评论 API (QQ)
    private final String COMMENTS_QQ_API = "http://c.y.qq.com/base/fcgi-bin/fcg_global_comment_h5.fcg";
    // 专辑信息 API (QQ)
    private final String ALBUM_DETAIL_QQ_API = "https://c.y.qq.com/v8/fcg-bin/musicmall.fcg";

    /**
     * 获取评论
     */
    public CommonResult<NetCommentInfo> getComments(NetResource resource, String type, int page, int limit) {
        List<NetCommentInfo> res = new ArrayList<>();
        int total = 0;

        String id = resource.getId();
        String typeStr = null;
        boolean hotOnly = I18n.getText("filter.hotComment").equals(type);
        if (resource instanceof NetMusicInfo) {
            typeStr = "1";

            // QQ 需要先通过 mid 获取 id
            String songInfoBody = HttpRequest.post(SdkCommon.MAIN_QQ_API)
                    .jsonBody(String.format("{\"songinfo\":{\"method\":\"get_song_detail_yqq\",\"module\":\"music.pf_song_detail_svr\",\"param\":{\"song_mid\":\"%s\"}}}", id))
                    .executeAsStr();
            JSONObject trackInfo = JSONObject.parseObject(songInfoBody).getJSONObject("songinfo").getJSONObject("data").getJSONObject("track_info");
            id = trackInfo.getString("id");
        } else if (resource instanceof NetPlaylistInfo) typeStr = "3";
        else if (resource instanceof NetAlbumInfo) {
            typeStr = "2";

            // QQ 需要先通过 mid 获取 id
            Map<String, Object> albumDetailParams = new HashMap<>();
            albumDetailParams.put("_", "1689937314930");
            albumDetailParams.put("cv", 4747474);
            albumDetailParams.put("ct", 24);
            albumDetailParams.put("format", "json");
            albumDetailParams.put("inCharset", "utf-8");
            albumDetailParams.put("outCharset", "utf-8");
            albumDetailParams.put("notice", 0);
            albumDetailParams.put("platform", "yqq.json");
            albumDetailParams.put("needNewCode", 1);
            albumDetailParams.put("uin", 0);
            albumDetailParams.put("g_tk_new_20200303", 5381);
            albumDetailParams.put("g_tk", 5381);
            albumDetailParams.put("cmd", "get_album_buy_page");
            albumDetailParams.put("albummid", id);
            albumDetailParams.put("albumid", 0);
            String songInfoBody = HttpRequest.get(ALBUM_DETAIL_QQ_API)
                    .queryParams(albumDetailParams)
                    .executeAsStr();
            id = JSONObject.parseObject(songInfoBody).getJSONObject("data").getString("album_id");
        } else if (resource instanceof NetMvInfo) typeStr = "5";
        else if (resource instanceof NetRankInfo) typeStr = "4";

        if (StringUtil.notEmpty(typeStr)) {
            int lim = hotOnly ? limit : Math.min(25, limit);
            Map<String, int[]> cmd = new HashMap<>();
            cmd.put("1", new int[]{8, 6});
            cmd.put("2", new int[]{8, 9});
            cmd.put("3", new int[]{8, 9});
            cmd.put("4", new int[]{8, 9});
            cmd.put("5", new int[]{8, 6});
            String bizType = typeStr;
            Map<String, Object> params = new HashMap<>();
            params.put("biztype", bizType);
            params.put("topid", id);
            params.put("loginUin", 0);
            params.put("cmd", cmd.get(bizType)[hotOnly ? 1 : 0]);
            params.put("pagenum", page - 1);
            params.put("pagesize", lim);
            String commentInfoBody = HttpRequest.get(COMMENTS_QQ_API)
                    .queryParams(params)
                    .executeAsStr();
            JSONObject commentInfoJson = JSONObject.parseObject(commentInfoBody);
            JSONObject commentJson = commentInfoJson.getJSONObject("comment");
            int to = commentJson.getIntValue("commenttotal");
            total = PageUtil.totalPage(to, lim) * limit;
            JSONArray commentArray = commentJson.getJSONArray("commentlist");
            if (JsonUtil.notEmpty(commentArray)) {
                for (int i = 0, len = commentArray.size(); i < len; i++) {
                    JSONObject cj = commentArray.getJSONObject(i);

                    String userId = cj.getString("encrypt_uin");
                    String username = cj.getString("nick");
                    String profileUrl = cj.getString("avatarurl").replaceFirst("http:", "https:");
                    JSONArray middleCommentContent = cj.getJSONArray("middlecommentcontent");
                    String content;
                    JSONObject cj2 = null;
                    if (JsonUtil.notEmpty(middleCommentContent)) {
                        cj2 = middleCommentContent.getJSONObject(0);
                        String sc = cj2.getString("subcommentcontent");
                        content = StringUtil.notEmpty(sc) ? sc.replace("\\n", "\n") : "";
                    } else {
                        String rc = cj.getString("rootcommentcontent");
                        content = StringUtil.notEmpty(rc) ? rc.replace("\\n", "\n") : "";
                    }
                    // 评论可能已被删除
                    if (StringUtil.isEmpty(content)) content = "该评论已被删除";
                    String time = TimeUtil.msToPhrase(cj.getLong("time") * 1000);
                    Integer likedCount = cj.getIntValue("praisenum");

                    NetCommentInfo commentInfo = new NetCommentInfo();
                    commentInfo.setSource(NetResourceSource.QQ);
                    commentInfo.setUserId(userId);
                    commentInfo.setUsername(username);
                    commentInfo.setProfileUrl(profileUrl);
                    commentInfo.setContent(content);
                    commentInfo.setTime(time);
                    commentInfo.setLikedCount(likedCount);
                    SdkTasks.loadImage(() -> {
                        BufferedImage profile = SdkUtil.extractProfile(profileUrl);
                        commentInfo.setProfile(profile);
                    });

                    res.add(commentInfo);

                    // 被回复的评论
                    if (JsonUtil.isEmpty(middleCommentContent)) continue;
                    String uid = cj2.getString("encrypt_replyeduin");
                    String uname = cj.getString("rootcommentnick");
                    String rc = cj.getString("rootcommentcontent");
                    String cnt = StringUtil.notEmpty(rc) ? rc.replace("\\n", "\n") : "";
                    String pu = "";

                    NetCommentInfo ci = new NetCommentInfo();
                    ci.setSource(NetResourceSource.QQ);
                    ci.setSub(true);
                    ci.setUserId(uid);
                    ci.setUsername(StringUtil.isEmpty(uname) ? "null" : uname.substring(1));
                    ci.setContent(StringUtil.isEmpty(cnt) ? "该评论已被删除" : cnt);
                    SdkTasks.loadImage(() -> {
                        BufferedImage profile = SdkUtil.extractProfile(pu);
                        ci.setProfile(profile);
                    });

                    res.add(ci);
                }
            }
        }

        return new CommonResult<>(res, total);
    }
}
