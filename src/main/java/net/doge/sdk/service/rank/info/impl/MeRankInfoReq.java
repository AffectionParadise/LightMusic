package net.doge.sdk.service.rank.info.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.text.HtmlUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MeRankInfoReq {
    private static final class Holder {
        static final MeRankInfoReq INSTANCE = new MeRankInfoReq();
    }

    private MeRankInfoReq() {
    }

    public static MeRankInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 榜单信息 API (猫耳)
    private final String RANK_DETAIL_ME_API = "https://www.missevan.com/sound/soundalllist";

    /**
     * 根据榜单 id 补全榜单信息(包括封面图)
     */
    public void fillRankInfo(NetRankInfo rankInfo) {
        String id = rankInfo.getId();
        String rankInfoBody = buildRankDetailRequest(id)
                .executeAsStr();
        JSONObject rankInfoJson = JSONObject.parseObject(rankInfoBody);
        JSONObject data = rankInfoJson.getJSONObject("info").getJSONObject("album");

        String description = HtmlUtil.strip(data.getString("intro"));

        SdkTasks.loadImage(() -> rankInfo.setCoverImg(SdkUtil.getImageFromUrl(rankInfo.getCoverImgUrl())));
        rankInfo.setDescription(description);
    }

    /**
     * 根据榜单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInRank(String id, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        String rankInfoBody = buildRankDetailRequest(id)
                .executeAsStr();
        JSONObject rankInfoJson = JSONObject.parseObject(rankInfoBody);
        JSONObject data = rankInfoJson.getJSONObject("info");
        JSONArray songArray = data.getJSONArray("sounds");
        total = songArray.size();
        for (int i = (page - 1) * limit, len = Math.min(page * limit, songArray.size()); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String songId = songJson.getString("id");
            String name = songJson.getString("soundstr");
            String artist = songJson.getString("username");
            String artistId = songJson.getString("user_id");
            Double duration = songJson.getDouble("duration") / 1000;
            String albumThumbUrl = TrackCover.first(songJson, "front_cover", "cover");

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.ME);
            musicInfo.setId(songId);
            musicInfo.setName(name);
            musicInfo.setArtist(artist);
            musicInfo.setArtistId(artistId);
            musicInfo.setAlbumThumbUrl(albumThumbUrl);
            musicInfo.setDuration(duration);

            res.add(musicInfo);
        }

        return new CommonResult<>(res, total);
    }

    private HttpRequest buildRankDetailRequest(String id) {
        Map<String, Object> params = new HashMap<>();
        params.put("albumid", id);
        return HttpRequest.get(RANK_DETAIL_ME_API)
                .queryParams(params);
    }
}
