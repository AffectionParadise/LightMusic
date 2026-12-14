package net.doge.sdk.service.playlist.menu.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.infra.http.constant.Method;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.RegexUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NcPlaylistMenuReq {
    private static final class Holder {
        static final NcPlaylistMenuReq INSTANCE = new NcPlaylistMenuReq();
    }

    private NcPlaylistMenuReq() {
    }

    public static NcPlaylistMenuReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌单相似歌单 API (网易云)
    private final String SIMILAR_PLAYLIST_NC_API = "https://music.163.com/playlist";
    // 歌单收藏者 API (网易云)
    private final String PLAYLIST_SUBSCRIBERS_NC_API = "https://music.163.com/weapi/playlist/subscribers";

    /**
     * 获取相关歌单（通过歌单）
     *
     * @return
     */
    public CommonResult<NetPlaylistInfo> getSimilarPlaylists(NetPlaylistInfo netPlaylistInfo) {
        List<NetPlaylistInfo> res = new ArrayList<>();
        int t;

        String id = netPlaylistInfo.getId();
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapiPC();
        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        String playlistInfoBody = SdkCommon.ncRequest(Method.GET, SIMILAR_PLAYLIST_NC_API, "{}", options)
                .queryParams(params)
                .executeAsStr();
        Document doc = Jsoup.parse(playlistInfoBody);
        Elements playlistArray = doc.select(".m-rctlist.f-cb li");
        t = playlistArray.size();
        for (int i = 0, len = playlistArray.size(); i < len; i++) {
            Element playlist = playlistArray.get(i);
            Elements a = playlist.select(".f-thide a");
            Elements ca = playlist.select("a.nm.nm.f-thide.s-fc3");
            Elements img = playlist.select(".cver.u-cover.u-cover-3 img");

            String playlistId = RegexUtil.getGroup1("/playlist\\?id=(\\d+)", a.attr("href"));
            String playlistName = a.text();
            String creator = ca.text();
            String creatorId = RegexUtil.getGroup1("/user/home\\?id=(\\d+)", ca.attr("href"));
            String coverImgThumbUrl = img.attr("src").replaceFirst("param=\\d+y\\d+", "param=500y500");

            NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
            playlistInfo.setId(playlistId);
            playlistInfo.setName(playlistName);
            playlistInfo.setCreator(creator);
            playlistInfo.setCreatorId(creatorId);
            playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            SdkTasks.loadImage(playlistInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                playlistInfo.setCoverImgThumb(coverImgThumb);
            });

            res.add(playlistInfo);
        }

        return new CommonResult<>(res, t);
    }

    /**
     * 获取歌单收藏者
     *
     * @return
     */
    public CommonResult<NetUserInfo> getPlaylistSubscribers(NetPlaylistInfo playlistInfo, int page, int limit) {
        List<NetUserInfo> res = new ArrayList<>();
        int t;

        String id = playlistInfo.getId();
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String userInfoBody = SdkCommon.ncRequest(Method.POST, PLAYLIST_SUBSCRIBERS_NC_API,
                        String.format("{\"id\":\"%s\",\"offset\":%s,\"limit\":%s}", id, (page - 1) * limit, limit), options)
                .executeAsStr();
        JSONObject userInfoJson = JSONObject.parseObject(userInfoBody);
        JSONArray userArray = userInfoJson.getJSONArray("subscribers");
        t = userInfoJson.getIntValue("total");
        for (int i = 0, len = userArray.size(); i < len; i++) {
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
