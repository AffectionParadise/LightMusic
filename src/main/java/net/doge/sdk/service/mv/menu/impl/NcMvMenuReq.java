package net.doge.sdk.service.mv.menu.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.MvInfoType;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.infra.http.constant.Method;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.time.TimeUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class NcMvMenuReq {
    private static final class Holder {
        static final NcMvMenuReq INSTANCE = new NcMvMenuReq();
    }

    private NcMvMenuReq() {
    }

    public static NcMvMenuReq getInstance() {
        return Holder.INSTANCE;
    }

    // 相似 MV API (网易云)
    private final String SIMILAR_MV_NC_API = "https://music.163.com/weapi/discovery/simiMV";
    // 视频相关视频 API (网易云)
    private final String RELATED_VIDEO_NC_API = "https://music.163.com/weapi/cloudvideo/v1/allvideo/rcmd";
    // 歌曲相关视频 API (网易云)
    private final String RELATED_MLOG_NC_API = "https://interface.music.163.com/eapi/mlog/rcmd/feed/list";
    // mlog id 转视频 id API (网易云)
    private final String MLOG_TO_VIDEO_NC_API = "https://music.163.com/weapi/mlog/video/convert/id";

    /**
     * 获取相关 MV (通过歌曲)
     *
     * @return
     */
    public CommonResult<NetMvInfo> getRelatedMvs(NetMusicInfo musicInfo, int page, int limit) {
        List<NetMvInfo> res = new ArrayList<>();
        int t;

        String id = musicInfo.getId();
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String mvInfoBody = SdkCommon.ncRequest(Method.POST, RELATED_MLOG_NC_API,
                        String.format("{\"id\":\"0\",\"type\":2,\"rcmdType\":20,\"limit\":500,\"extInfo\":\"{'songId':'%s'}\"}", id), options)
                .executeAsStr();
        JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
        JSONArray mvArray = mvInfoJson.getJSONObject("data").getJSONArray("feeds");
        t = mvArray.size();
        for (int i = (page - 1) * limit, len = Math.min(mvArray.size(), page * limit); i < len; i++) {
            JSONObject resource = mvArray.getJSONObject(i).getJSONObject("resource");
            JSONObject mlogBaseData = resource.getJSONObject("mlogBaseData");

            String mvId = mlogBaseData.getString("id");
            String mvName = mlogBaseData.getString("originalTitle");
            if (StringUtil.isEmpty(mvName)) mvName = mlogBaseData.getString("text");
            mvName = mvName.trim();
            String artistName = resource.getJSONObject("userProfile").getString("nickname");
            String creatorId = resource.getJSONObject("userProfile").getString("userId");
            String coverImgUrl = mlogBaseData.getString("coverUrl");
            Long playCount = resource.getJSONObject("mlogExtVO").getLong("playCount");
            Double duration = mlogBaseData.getDouble("duration") / 1000;
            String pubTime = TimeUtil.msToDate(mlogBaseData.getLong("pubTime"));

            NetMvInfo mvInfo = new NetMvInfo();
            mvInfo.setType(MvInfoType.MLOG);
            mvInfo.setId(mvId);
            mvInfo.setName(mvName);
            mvInfo.setArtist(artistName);
            mvInfo.setCreatorId(creatorId);
            mvInfo.setCoverImgUrl(coverImgUrl);
            mvInfo.setPlayCount(playCount);
            mvInfo.setDuration(duration);
            mvInfo.setPubTime(pubTime);
            SdkTasks.loadImage(mvInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractMvCover(coverImgUrl);
                mvInfo.setCoverImgThumb(coverImgThumb);
            });

            res.add(mvInfo);
        }

        return new CommonResult<>(res, t);
    }

    /**
     * 获取相似 MV (通过 MV)
     *
     * @return
     */
    public CommonResult<NetMvInfo> getSimilarMvs(NetMvInfo netMvInfo) {
        List<NetMvInfo> res = new ArrayList<>();
        int t;

        String id = netMvInfo.getId();
        boolean isVideo = netMvInfo.isVideo();
        boolean isMlog = netMvInfo.isMlog();
        // Mlog 需要先获取视频 id，并转为视频类型
        if (isMlog) {
            Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
            String body = SdkCommon.ncRequest(Method.POST, MLOG_TO_VIDEO_NC_API, String.format("{\"mlogId\":\"%s\"}", id), options)
                    .executeAsStr();
            id = JSONObject.parseObject(body).getString("data");
            netMvInfo.setId(id);
            netMvInfo.setType(MvInfoType.VIDEO);
        }
        // 视频
        if (isVideo) {
            Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
            String mvInfoBody = SdkCommon.ncRequest(Method.POST, RELATED_VIDEO_NC_API,
                            String.format("{\"id\":\"%s\",\"type\":%s}", id, RegexUtil.test("^\\d+$", id) ? 0 : 1), options)
                    .executeAsStr();
            JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
            JSONArray mvArray = mvInfoJson.getJSONArray("data");
            t = mvArray.size();
            for (int i = 0, len = mvArray.size(); i < len; i++) {
                JSONObject mvJson = mvArray.getJSONObject(i);

                String mvId = mvJson.getString("vid");
                String mvName = mvJson.getString("title").trim();
                ArtistCredits mvJsonCredits = SdkUtil.parseArtists(mvJson);
                String artistName = mvJsonCredits.names;
                String creatorId = mvJsonCredits.ids;
                String coverImgUrl = mvJson.getString("coverUrl");
                Long playCount = mvJson.getLong("playTime");
                Double duration = mvJson.getDouble("durationms") / 1000;

                NetMvInfo mvInfo = new NetMvInfo();
                mvInfo.setType(MvInfoType.VIDEO);
                mvInfo.setId(mvId);
                mvInfo.setName(mvName);
                mvInfo.setArtist(artistName);
                mvInfo.setCreatorId(creatorId);
                mvInfo.setCoverImgUrl(coverImgUrl);
                mvInfo.setPlayCount(playCount);
                mvInfo.setDuration(duration);
                SdkTasks.loadImage(mvInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractMvCover(coverImgUrl);
                    mvInfo.setCoverImgThumb(coverImgThumb);
                });

                res.add(mvInfo);
            }
        }
        // MV
        else {
            Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
            String mvInfoBody = SdkCommon.ncRequest(Method.POST, SIMILAR_MV_NC_API, String.format("{\"mvid\":\"%s\"}", id), options)
                    .executeAsStr();
            JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
            JSONArray mvArray = mvInfoJson.getJSONArray("mvs");
            t = mvArray.size();
            for (int i = 0, len = mvArray.size(); i < len; i++) {
                JSONObject mvJson = mvArray.getJSONObject(i);

                String mvId = mvJson.getString("id");
                String mvName = mvJson.getString("name").trim();
                ArtistCredits mvJsonCredits = SdkUtil.parseArtists(mvJson);
                String artistName = mvJsonCredits.names;
                String creatorId = mvJsonCredits.ids;
                String coverImgUrl = mvJson.getString("cover");
                Long playCount = mvJson.getLong("playCount");
                Double duration = mvJson.getDouble("duration") / 1000;

                NetMvInfo mvInfo = new NetMvInfo();
                mvInfo.setId(mvId);
                mvInfo.setName(mvName);
                mvInfo.setArtist(artistName);
                mvInfo.setCreatorId(creatorId);
                mvInfo.setCoverImgUrl(coverImgUrl);
                mvInfo.setPlayCount(playCount);
                mvInfo.setDuration(duration);
                SdkTasks.loadImage(mvInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractMvCover(coverImgUrl);
                    mvInfo.setCoverImgThumb(coverImgThumb);
                });

                res.add(mvInfo);
            }
        }

        return new CommonResult<>(res, t);
    }
}
