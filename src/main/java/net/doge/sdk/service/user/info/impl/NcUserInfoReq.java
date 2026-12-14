package net.doge.sdk.service.user.info.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.AreaUtil;
import net.doge.catalog.query.CommonResult;
import net.doge.infra.http.constant.Method;
import net.doge.playback.AudioQuality;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.core.time.TimeUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class NcUserInfoReq {
    private static final class Holder {
        static final NcUserInfoReq INSTANCE = new NcUserInfoReq();
    }

    private NcUserInfoReq() {
    }

    public static NcUserInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 用户信息 API (网易云)
    private final String USER_DETAIL_NC_API = "https://music.163.com/weapi/v1/user/detail/%s";
    // 用户歌曲 API (网易云)
    private final String USER_SONGS_NC_API = "https://music.163.com/weapi/v1/play/record";

    /**
     * 根据用户 id 补全用户信息(包括封面图、描述)
     */
    public void fillUserInfo(NetUserInfo userInfo) {
        String id = userInfo.getId();
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String userInfoBody = SdkCommon.ncRequest(Method.POST, String.format(USER_DETAIL_NC_API, id), "{}", options)
                .executeAsStr();
        JSONObject userInfoJson = JSONObject.parseObject(userInfoBody);
        JSONObject profileJson = userInfoJson.getJSONObject("profile");
        if(JsonUtil.isEmpty(profileJson)) return;
        if (!userInfo.hasLevel()) userInfo.setLevel(userInfoJson.getIntValue("level"));
        if (!userInfo.hasAccAge()) userInfo.setAccAge(TimeUtil.getAccAge(profileJson.getLong("createTime")));
        if (!userInfo.hasBirthday()) userInfo.setBirthday(TimeUtil.msToDate(profileJson.getLong("birthday")));
        if (!userInfo.hasArea())
            userInfo.setArea(AreaUtil.getArea(profileJson.getIntValue("province"), profileJson.getIntValue("city")));
        if (!userInfo.hasSign()) userInfo.setSign(profileJson.getString("signature"));
        if (!userInfo.hasFollow()) userInfo.setFollow(profileJson.getIntValue("follows"));
        if (!userInfo.hasFan()) userInfo.setFan(profileJson.getIntValue("followeds"));
        if (!userInfo.hasPlaylistCount()) userInfo.setPlaylistCount(profileJson.getIntValue("playlistCount"));

        String avatarUrl = profileJson.getString("avatarUrl");
        if (!userInfo.hasAvatarUrl()) userInfo.setAvatarUrl(avatarUrl);
        SdkTasks.loadImage(() -> userInfo.setAvatar(SdkUtil.getImageFromUrl(avatarUrl)));

        String bgImgUrl = profileJson.getString("backgroundUrl");
        if (!userInfo.hasBgImgUrl()) userInfo.setBgImgUrl(bgImgUrl);
        SdkTasks.loadImage(() -> userInfo.setBgImg(SdkUtil.getImageFromUrl(bgImgUrl)));
    }

    /**
     * 根据用户 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInUser(int recordType, NetUserInfo userInfo, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total = 0;

        boolean isAll = recordType == 1;
        String id = userInfo.getId();
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String userInfoBody = SdkCommon.ncRequest(Method.POST, USER_SONGS_NC_API,
                        String.format("{\"uid\":\"%s\",\"type\":%s}", id, recordType ^ 1), options)
                .executeAsStr();
        JSONObject userInfoJson = JSONObject.parseObject(userInfoBody);
        JSONArray songArray = userInfoJson.getJSONArray(isAll ? "allData" : "weekData");
        if (JsonUtil.notEmpty(songArray)) {
            total = songArray.size();
            for (int i = (page - 1) * limit, len = Math.min(songArray.size(), page * limit); i < len; i++) {
                JSONObject songJson = songArray.getJSONObject(i).getJSONObject("song");
                JSONObject albumJson = SdkUtil.optionalObject(songJson, "al");

                String songId = songJson.getString("id");
                String name = songJson.getString("name").trim();
                ArtistCredits songJsonCredits = SdkUtil.parseArtists(songJson);
                String artist = songJsonCredits.names;
                String artistId = songJsonCredits.ids;
                String albumName = albumJson.getString("name");
                String albumId = albumJson.getString("id");
                Double duration = songJson.getDouble("dt") / 1000;
                String mvId = songJson.getString("mv");
                int qualityType = AudioQuality.UNKNOWN;
                if (JsonUtil.notEmpty(songJson.getJSONObject("hr"))) qualityType = AudioQuality.HR;
                else if (JsonUtil.notEmpty(songJson.getJSONObject("sq"))) qualityType = AudioQuality.SQ;
                else if (JsonUtil.notEmpty(songJson.getJSONObject("h"))) qualityType = AudioQuality.HQ;
                else if (JsonUtil.notEmpty(songJson.getJSONObject("m"))) qualityType = AudioQuality.MQ;
                else if (JsonUtil.notEmpty(songJson.getJSONObject("l"))) qualityType = AudioQuality.LQ;
                String albumThumbUrl = TrackCover.netease(songJson, albumJson);

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setId(songId);
                musicInfo.setName(name);
                musicInfo.setArtist(artist);
                musicInfo.setArtistId(artistId);
                musicInfo.setAlbumName(albumName);
                musicInfo.setAlbumId(albumId);
                musicInfo.setAlbumThumbUrl(albumThumbUrl);
                musicInfo.setDuration(duration);
                musicInfo.setMvId(mvId);
                musicInfo.setQualityType(qualityType);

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

        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String userInfoBody = SdkCommon.ncRequest(Method.POST, String.format(USER_DETAIL_NC_API, id), "{}", options)
                .executeAsStr();
        JSONObject userJson = JSONObject.parseObject(userInfoBody).getJSONObject("profile");

        String userId = userJson.getString("userId");
        String userName = userJson.getString("nickname");
        Integer gen = userJson.getIntValue("gender");
        String gender = gen == 0 ? "保密" : gen == 1 ? "♂ 男" : "♀ 女";
        String accAge = TimeUtil.getAccAge(userJson.getLong("createTime"));
        String avatarThumbUrl = userJson.getString("avatarUrl");
        Integer follow = userJson.getIntValue("follows");
        Integer fan = userJson.getIntValue("followeds");
        Integer playlistCount = userJson.getIntValue("playlistCount");

        NetUserInfo userInfo = new NetUserInfo();
        userInfo.setId(userId);
        userInfo.setName(userName);
        userInfo.setGender(gender);
        userInfo.setAccAge(accAge);
        userInfo.setAvatarThumbUrl(avatarThumbUrl);
        userInfo.setFollow(follow);
        userInfo.setFan(fan);
        userInfo.setPlaylistCount(playlistCount);
        SdkTasks.loadImage(() -> {
            BufferedImage avatarThumb = SdkUtil.extractCover(avatarThumbUrl);
            userInfo.setAvatarThumb(avatarThumb);
        });

        res.add(userInfo);

        return new CommonResult<>(res, t);
    }
}
