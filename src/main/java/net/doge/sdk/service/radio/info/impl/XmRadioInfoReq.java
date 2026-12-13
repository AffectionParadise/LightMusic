package net.doge.sdk.service.radio.info.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.playback.InvalidResourceException;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class XmRadioInfoReq {
    private static final class Holder {
        static final XmRadioInfoReq INSTANCE = new XmRadioInfoReq();
    }

    private XmRadioInfoReq() {
    }

    public static XmRadioInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 电台信息 API (喜马拉雅)
    private final String RADIO_DETAIL_XM_API = "https://www.ximalaya.com/revision/album/v1/simple";
    // 简短电台信息 API (喜马拉雅)
    private final String BRIEF_RADIO_DETAIL_XM_API = "https://www.ximalaya.com/tdk-web/seo/search/albumInfo";
    // 电台节目 API (喜马拉雅)
    private final String RADIO_PROGRAM_XM_API = "https://www.ximalaya.com/revision/album/v1/getTracksList";

    /**
     * 根据电台 id 获取电台
     */
    public CommonResult<NetRadioInfo> getRadioInfo(String id) {
        List<NetRadioInfo> res = new ArrayList<>();
        Integer t = 1;

        String radioInfoBody = buildRadioDetailRequest(id)
                .executeAsStr();
        JSONObject radioInfoJson = JSONObject.parseObject(radioInfoBody);
        JSONObject data = radioInfoJson.getJSONObject("data");
        if (data == null || data.getJSONObject("albumPageMainInfo") == null) return new CommonResult<>(res, 0);
        JSONObject radioJson = data.getJSONObject("albumPageMainInfo");

        String radioId = data.getString("albumId");
        String radioName = radioJson.getString("albumTitle");
//                String dj = radioJson.getString("nickname");
        String djId = radioJson.getString("anchorUid");
        Long playCount = radioJson.getLong("playCount");
//                Integer trackCount = radioJson.getIntValue("programCount");
        String coverImgThumbUrl = "https:" + radioJson.getString("cover");

        NetRadioInfo radioInfo = new NetRadioInfo();
        radioInfo.setSource(NetResourceSource.XM);
        radioInfo.setId(radioId);
        radioInfo.setName(radioName);
//                radioInfo.setDj(dj);
        radioInfo.setDjId(djId);
        radioInfo.setCoverImgThumbUrl(coverImgThumbUrl);
        radioInfo.setPlayCount(playCount);
//                radioInfo.setTrackCount(trackCount);
        SdkTasks.loadImage(() -> {
            BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
            radioInfo.setCoverImgThumb(coverImgThumb);
        });

        res.add(radioInfo);

        return new CommonResult<>(res, t);
    }

    /**
     * 根据电台 id 补全电台信息(包括封面图、描述)
     */
    public void fillRadioInfo(NetRadioInfo radioInfo) {
        String id = radioInfo.getId();
        if (!radioInfo.hasTrackCount()) {
            SdkTasks.request(() -> {
                Map<String, Object> params = new HashMap<>();
                params.put("albumId", id);
                String radioInfoBody = HttpRequest.get(BRIEF_RADIO_DETAIL_XM_API)
                        .queryParams(params)
                        .executeAsStr();
                JSONObject radioInfoJson = JSONObject.parseObject(radioInfoBody);
                JSONObject radioJson = radioInfoJson.getJSONObject("data");

                if (radioJson != null) radioInfo.setTrackCount(radioJson.getIntValue("trackCount"));
            });
        }
        String radioInfoBody = buildRadioDetailRequest(id)
                .executeAsStr();
        JSONObject radioInfoJson = JSONObject.parseObject(radioInfoBody);
        JSONObject data = radioInfoJson.getJSONObject("data");
        if (data == null || data.getJSONObject("albumPageMainInfo") == null) return;
        JSONObject radioJson = data.getJSONObject("albumPageMainInfo");

        String coverImgUrl = "https:" + radioJson.getString("cover");
        String tag = SdkUtil.parseTag(radioJson);
        String description = radioJson.getString("shortIntro");

        if (!radioInfo.hasCoverImgUrl()) radioInfo.setCoverImgUrl(coverImgUrl);
        SdkTasks.loadImage(() -> radioInfo.setCoverImg(SdkUtil.getImageFromUrl(coverImgUrl)));
        if (!radioInfo.hasTag()) radioInfo.setTag(tag);
        if (!radioInfo.hasDescription()) radioInfo.setDescription(description);
    }

    /**
     * 根据电台 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInRadio(NetRadioInfo radioInfo, int sortType, int page, int limit) {
        List<NetMusicInfo> res = new ArrayList<>();
        int total;

        String id = radioInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("albumId", id);
        params.put("sort", sortType);
        params.put("pageNum", page);
        params.put("pageSize", limit);
        String radioInfoBody = HttpRequest.get(RADIO_PROGRAM_XM_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject radioInfoJson = JSONObject.parseObject(radioInfoBody);
        JSONObject data = radioInfoJson.getJSONObject("data");
        if (radioInfoJson.getIntValue("ret") == 407)
            throw new InvalidResourceException("喜马拉雅节目列表要求访问验证", InvalidResourceException.Reason.SOURCE_VERIFICATION);
        if (data == null || data.getJSONArray("tracks") == null) return new CommonResult<>(res, 0);
        total = data.getIntValue("trackTotalCount");
        JSONArray songArray = data.getJSONArray("tracks");
        for (int i = 0, len = songArray.size(); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String songId = songJson.getString("trackId");
            String name = songJson.getString("title");
            String artist = songJson.getString("anchorName");
            String artistId = songJson.getString("anchorId");
            Double duration = songJson.getDouble("duration");
            String albumName = songJson.getString("albumTitle");
            String albumId = songJson.getString("albumId");
            String albumThumbUrl = TrackCover.first(songJson, "coverPath", "cover", "albumCoverPath", "coverSmall", "coverMiddle", "coverLarge");
            albumThumbUrl = TrackCover.fallback(albumThumbUrl, radioInfo.getCoverImgThumbUrl(), radioInfo.getCoverImgUrl());

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.XM);
            musicInfo.setId(songId);
            musicInfo.setName(name);
            musicInfo.setArtist(artist);
            musicInfo.setArtistId(artistId);
            musicInfo.setDuration(duration);
            musicInfo.setAlbumName(albumName);
            musicInfo.setAlbumId(albumId);
            musicInfo.setAlbumThumbUrl(albumThumbUrl);
            res.add(musicInfo);
        }

        return new CommonResult<>(res, total);
    }

    private HttpRequest buildRadioDetailRequest(String id) {
        Map<String, Object> params = new HashMap<>();
        params.put("albumId", id);
        return HttpRequest.get(RADIO_DETAIL_XM_API)
                .queryParams(params);
    }
}
