package net.doge.sdk.service.user.info.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BiUserInfoReq {
    private static final class Holder {
        static final BiUserInfoReq INSTANCE = new BiUserInfoReq();
    }

    private BiUserInfoReq() {
    }

    public static BiUserInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 用户信息 API (哔哩哔哩)
    private final String USER_DETAIL_BI_API = "https://api.bilibili.com/x/web-interface/card";
    // 用户音频 API (哔哩哔哩)
    private final String USER_AUDIO_BI_API = "https://api.bilibili.com/audio/music-service/web/song/upper";

    /**
     * 根据用户 id 补全用户信息(包括封面图、描述)
     */
    public void fillUserInfo(NetUserInfo userInfo) {
        String id = userInfo.getId();
        String userInfoBody = buildUserDetailRequest(id)
                .cookie(SdkCommon.BI_COOKIE)
                .executeAsStr();
        JSONObject userInfoJson = JSONObject.parseObject(userInfoBody);
        JSONObject data = userInfoJson.getJSONObject("data");
        JSONObject card = data.getJSONObject("card");

        if (!userInfo.hasLevel()) userInfo.setLevel(card.getJSONObject("level_info").getIntValue("current_level"));
        if (!userInfo.hasGender()) userInfo.setGender(card.getString("sex"));
        if (!userInfo.hasBirthday()) userInfo.setBirthday(card.getString("birthday"));
        if (!userInfo.hasSign()) userInfo.setSign(card.getString("sign"));
        if (!userInfo.hasFollow()) userInfo.setFollow(card.getIntValue("attention"));
        if (!userInfo.hasFan()) userInfo.setFan(card.getIntValue("fans"));
        if (!userInfo.hasProgramCount()) userInfo.setProgramCount(data.getIntValue("archive_count"));

        String avatarUrl = card.getString("face");
        if (!userInfo.hasAvatarUrl()) userInfo.setAvatarUrl(avatarUrl);
        SdkTasks.loadImage(() -> userInfo.setAvatar(SdkUtil.getImageFromUrl(avatarUrl)));

        String bgImgUrl = data.getJSONObject("space").getString("s_img");
        if (!userInfo.hasBgImgUrl()) userInfo.setBgImgUrl(bgImgUrl);
        SdkTasks.loadImage(() -> userInfo.setBgImg(SdkUtil.getImageFromUrl(bgImgUrl)));
    }

    /**
     * 根据用户 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInUser(int recordType, NetUserInfo userInfo, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        String id = userInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("order", recordType + 1);
        params.put("uid", id);
        params.put("pn", page);
        params.put("ps", limit);
        String userInfoBody = HttpRequest.get(USER_AUDIO_BI_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject userInfoJson = JSONObject.parseObject(userInfoBody);
        JSONObject data = userInfoJson.getJSONObject("data");
        total = data.getIntValue("totalSize");
        JSONArray songArray = data.getJSONArray("data");
        if (JsonUtil.notEmpty(songArray)) {
            for (int i = 0, len = songArray.size(); i < len; i++) {
                JSONObject songJson = songArray.getJSONObject(i);

                String songId = songJson.getString("id");
                String name = songJson.getString("title");
                String artist = songJson.getString("uname");
                String artistId = songJson.getString("uid");
                Double duration = songJson.getDouble("duration");
                String albumThumbUrl = TrackCover.first(songJson, "cover", "pic");

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.BI);
                musicInfo.setId(songId);
                musicInfo.setName(name);
                musicInfo.setArtist(artist);
                musicInfo.setArtistId(artistId);
                musicInfo.setAlbumThumbUrl(albumThumbUrl);
                musicInfo.setDuration(duration);
                res.add(musicInfo);
            }
        }

        return new CommonResult<>(res, total);
    }

    /**
     * 获取用户实体 (通过用户 id)
     *
     * @return
     */
    public CommonResult<NetUserInfo> getUserInfo(String id) {
        List<NetUserInfo> res = new ArrayList<>();
        Integer t = 1;

        String userInfoBody = buildUserDetailRequest(id)
                .cookie(SdkCommon.BI_COOKIE)
                .executeAsStr();
        JSONObject userInfoJson = JSONObject.parseObject(userInfoBody);
        JSONObject data = userInfoJson.getJSONObject("data");
        JSONObject card = data.getJSONObject("card");

        String userId = card.getString("mid");
        String userName = card.getString("name");
        String gender = card.getString("sex");
        gender = "男".equals(gender) ? "♂ " + gender : "女".equals(gender) ? "♀ " + gender : "保密";
        String avatarThumbUrl = card.getString("face");
        Integer follow = card.getIntValue("attention");
        Integer fan = card.getIntValue("fans");
        Integer programCount = data.getIntValue("archive_count");

        NetUserInfo userInfo = new NetUserInfo();
        userInfo.setSource(NetResourceSource.BI);
        userInfo.setId(userId);
        userInfo.setName(userName);
        userInfo.setGender(gender);
        userInfo.setAvatarThumbUrl(avatarThumbUrl);
        userInfo.setFollow(follow);
        userInfo.setFan(fan);
        userInfo.setProgramCount(programCount);
        SdkTasks.loadImage(() -> {
            BufferedImage coverImgThumb = SdkUtil.extractCover(avatarThumbUrl);
            userInfo.setAvatarThumb(coverImgThumb);
        });

        res.add(userInfo);

        return new CommonResult<>(res, t);
    }

    private HttpRequest buildUserDetailRequest(String id) {
        Map<String, Object> params = new HashMap<>();
        params.put("mid", id);
        params.put("photo", true);
        return HttpRequest.get(USER_DETAIL_BI_API)
                .queryParams(params);
    }
}
