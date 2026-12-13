package net.doge.sdk.service.artist.menu.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.infra.http.constant.Method;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.MultiRunnableExecutor;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.core.time.TimeUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class NcArtistMenuReq {
    private static final class Holder {
        static final NcArtistMenuReq INSTANCE = new NcArtistMenuReq();
    }

    private NcArtistMenuReq() {
    }

    public static NcArtistMenuReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌手专辑 API (网易云)
    private final String ARTIST_ALBUMS_NC_API = "https://music.163.com/weapi/artist/albums/%s";
    // 歌手 MV API (网易云)
    private final String ARTIST_MVS_NC_API = "https://music.163.com/weapi/artist/mvs";
    // 歌手视频 API (网易云)
//    private final String ARTIST_VIDEOS_NC_API = SdkCommon.PREFIX + "/artist/video?id=%s&cursor=%s&size=%s";
    // 相似歌手 API (网易云)
    private final String SIMILAR_ARTIST_NC_API = "https://music.163.com/weapi/discovery/simiArtist";
    // 歌手粉丝 API (网易云)
    private final String ARTIST_FANS_NC_API = "https://music.163.com/weapi/artist/fans/get";
    // 歌手粉丝总数 API (网易云)
    private final String ARTIST_FANS_TOTAL_NC_API = "https://music.163.com/weapi/artist/follow/count/get";

    /**
     * 根据歌手 id 获取里面专辑的粗略信息，分页，返回 NetAlbumInfo
     */
    public CommonResult<NetAlbumInfo> getAlbumInfoInArtist(NetArtistInfo artistInfo, int page, int limit) {
        List<NetAlbumInfo> res = new ArrayList<>();
        int total;

        String id = artistInfo.getId();
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String albumInfoBody = SdkCommon.ncRequest(Method.POST, String.format(ARTIST_ALBUMS_NC_API, id),
                        String.format("{\"offset\":%s,\"limit\":%s,\"total\":true}", (page - 1) * limit, limit), options)
                .executeAsStr();
        JSONObject albumInfoJson = JSONObject.parseObject(albumInfoBody);
        total = albumInfoJson.getJSONObject("artist").getIntValue("albumSize");
        JSONArray albumArray = albumInfoJson.getJSONArray("hotAlbums");
        for (int i = 0, len = albumArray.size(); i < len; i++) {
            JSONObject albumJson = albumArray.getJSONObject(i);

            String albumId = albumJson.getString("id");
            String name = albumJson.getString("name");
            ArtistCredits albumJsonCredits = SdkUtil.parseArtists(albumJson);
            String artist = albumJsonCredits.names;
            String artistId = albumJsonCredits.ids;
            String publishTime = TimeUtil.msToDate(albumJson.getLong("publishTime"));
            Integer songNum = albumJson.getIntValue("size");
            String coverImgThumbUrl = albumJson.getString("picUrl");

            NetAlbumInfo albumInfo = new NetAlbumInfo();
            albumInfo.setId(albumId);
            albumInfo.setName(name);
            albumInfo.setArtist(artist);
            albumInfo.setArtistId(artistId);
            albumInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            albumInfo.setPublishTime(publishTime);
            albumInfo.setSongNum(songNum);
            SdkTasks.loadImage(albumInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                albumInfo.setCoverImgThumb(coverImgThumb);
            });
            res.add(albumInfo);
        }

        return new CommonResult<>(res, total);
    }

    /**
     * 根据歌手 id 获取里面 MV 的粗略信息，分页，返回 NetMvInfo
     */
    public CommonResult<NetMvInfo> getMvInfoInArtist(NetArtistInfo artistInfo, int page, int limit) {
        List<NetMvInfo> res = new ArrayList<>();
        int total;

        String id = artistInfo.getId();
        // 歌手 MV
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String mvInfoBody = SdkCommon.ncRequest(Method.POST, ARTIST_MVS_NC_API,
                        String.format("{\"artistId\":\"%s\",\"offset\":%s,\"limit\":%s,\"total\":true}", id, (page - 1) * limit, limit),
                        options)
                .executeAsStr();
        JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
        JSONArray mvArray = mvInfoJson.getJSONArray("mvs");
        total = artistInfo.getMvNum();
        for (int i = 0, len = mvArray.size(); i < len; i++) {
            JSONObject mvJson = mvArray.getJSONObject(i);

            String mvId = mvJson.getString("id");
            String mvName = mvJson.getString("name").trim();
            ArtistCredits mvCredits = SdkUtil.parseArtists(mvJson);
            String artistName = mvCredits.names;
            String creatorId = mvCredits.ids;
            Long playCount = mvJson.getLong("playCount");
            Double duration = mvJson.getDouble("duration") / 1000;
            String coverImgUrl = mvJson.getString("imgurl");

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
        // 歌手视频
//            Callable<CommonResult<NetMvInfo>> getArtistVideo = ()->{
//                List<NetMvInfo> res = new LinkedList<>();
//                int t = 0;
//
//                String mvInfoBody = HttpRequest.get(String.format(ARTIST_VIDEOS_NC_API, id, (page - 1) * limit, limit))
//                        .executeAsync()
//                        .body();
//                JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
//                JSONArray mvArray = mvInfoJson.getJSONObject("data").getJSONArray("records");
//                t = artistInfo.getMvNum();
//                for (int i = 0, len = mvArray.size(); i < len; i++) {
//                    JSONObject mvJson = mvArray.getJSONObject(i);
//
//                    String mvId = mvJson.getString("id");
//                    String mvName = mvJson.getString("name");
//                    String artistName = mvJson.getString("artistName");
//                    Long playCount = mvJson.getLong("playCount");
//                    Double duration = mvJson.getDouble("duration") / 1000;
//                    String coverImgUrl = mvJson.getString("imgurl");
//
//                    NetMvInfo mvInfo = new NetMvInfo();
//                    mvInfo.setId(mvId);
//                    mvInfo.setName(mvName.trim());
//                    mvInfo.setArtist(artistName);
//                    mvInfo.setCoverImgUrl(coverImgUrl);
//                    mvInfo.setPlayCount(playCount);
//                    mvInfo.setDuration(duration);
//                    SdkTasks.loadImage(() -> {
//                        BufferedImage coverImgThumb = SdkUtil.extractMvCover(coverImgUrl);
//                        mvInfo.setCoverImgThumb(coverImgThumb);
//                    });
//
//                    res.add(mvInfo);
//                }
//
//                return new CommonResult<>(res, t);
//            };

        return new CommonResult<>(res, total);
    }

    /**
     * 获取相似歌手 (通过歌手)
     *
     * @return
     */
    public CommonResult<NetArtistInfo> getSimilarArtists(NetArtistInfo netArtistInfo) {
        List<NetArtistInfo> res = new ArrayList<>();
        int t = 0;

        String id = netArtistInfo.getId();
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String artistInfoBody = SdkCommon.ncRequest(Method.POST, SIMILAR_ARTIST_NC_API, String.format("{\"artistid\":\"%s\"}", id), options)
                .executeAsStr();
        JSONObject artistInfoJson = JSONObject.parseObject(artistInfoBody);
        JSONArray artistArray = artistInfoJson.getJSONArray("artists");
        if (JsonUtil.notEmpty(artistArray)) {
            t = artistArray.size();
            for (int i = 0, len = artistArray.size(); i < len; i++) {
                JSONObject artistJson = artistArray.getJSONObject(i);

                String artistId = artistJson.getString("id");
                String artistName = artistJson.getString("name");
                Integer songNum = artistJson.getIntValue("musicSize");
                Integer albumNum = artistJson.getIntValue("albumSize");
//                Integer mvNum = artistJson.getIntValue("mvSize");
                String coverImgThumbUrl = artistJson.getString("img1v1Url");

                NetArtistInfo artistInfo = new NetArtistInfo();
                artistInfo.setId(artistId);
                artistInfo.setName(artistName);
                artistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                artistInfo.setSongNum(songNum);
                artistInfo.setAlbumNum(albumNum);
//                artistInfo.setMvNum(mvNum);
                SdkTasks.loadImage(artistInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    artistInfo.setCoverImgThumb(coverImgThumb);
                });
                res.add(artistInfo);
            }
        }

        return new CommonResult<>(res, t);
    }

    /**
     * 获取歌手粉丝
     *
     * @return
     */
    public CommonResult<NetUserInfo> getArtistFans(NetArtistInfo artistInfo, int page, int limit) {
        List<NetUserInfo> res = new ArrayList<>();
        AtomicInteger t = new AtomicInteger(0);

        String id = artistInfo.getId();
        Runnable getFans = () -> {
            Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
            String userInfoBody = SdkCommon.ncRequest(Method.POST, ARTIST_FANS_NC_API,
                            String.format("{\"id\":\"%s\",\"offset\":%s,\"limit\":%s}", id, (page - 1) * limit, limit), options)
                    .executeAsStr();
            JSONObject userInfoJson = JSONObject.parseObject(userInfoBody);
            JSONArray userArray = userInfoJson.getJSONArray("data");
            for (int i = 0, len = userArray.size(); i < len; i++) {
                JSONObject userJson = userArray.getJSONObject(i).getJSONObject("userProfile");

                String userId = userJson.getString("userId");
                String userName = userJson.getString("nickname");
                Integer gen = userJson.getIntValue("gender");
                String gender = gen == 0 ? "保密" : gen == 1 ? "♂ 男" : "♀ 女";
                String avatarThumbUrl = userJson.getString("avatarUrl");
//                    Integer follow = userJson.getIntValue("follows");
//                    Integer fan = userJson.getIntValue("followeds");
//                    Integer playlistCount = userJson.getIntValue("playlistCount");

                NetUserInfo userInfo = new NetUserInfo();
                userInfo.setId(userId);
                userInfo.setName(userName);
                userInfo.setGender(gender);
                userInfo.setAvatarThumbUrl(avatarThumbUrl);
//                    userInfo.setFollow(follow);
//                    userInfo.setFan(fan);
//                    userInfo.setPlaylistCount(playlistCount);
                SdkTasks.loadImage(userInfo, () -> {
                    BufferedImage avatarThumb = SdkUtil.extractCover(avatarThumbUrl);
                    userInfo.setAvatarThumb(avatarThumb);
                });

                res.add(userInfo);
            }
        };
        Runnable getFansCnt = () -> {
            Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
            String tBody = SdkCommon.ncRequest(Method.POST, ARTIST_FANS_TOTAL_NC_API, String.format("{\"id\":\"%s\"}", id), options)
                    .executeAsStr();
            t.set(JSONObject.parseObject(tBody).getJSONObject("data").getIntValue("fansCnt"));
        };

        MultiRunnableExecutor executor = new MultiRunnableExecutor();
        executor.submit(getFans);
        executor.submit(getFansCnt);
        executor.await();

        return new CommonResult<>(res, t.get());
    }
}
