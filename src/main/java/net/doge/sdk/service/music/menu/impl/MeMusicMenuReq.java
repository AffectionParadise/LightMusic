package net.doge.sdk.service.music.menu.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MeMusicMenuReq {
    private static final class Holder {
        static final MeMusicMenuReq INSTANCE = new MeMusicMenuReq();
    }

    private MeMusicMenuReq() {
    }

    public static MeMusicMenuReq getInstance() {
        return Holder.INSTANCE;
    }

    // 相似歌曲 API (猫耳)
    private final String SIMILAR_SONG_ME_API = "https://www.missevan.com/sound/getsoundlike";
    // 歌曲推荐电台 API (猫耳)
    private final String SONG_REC_RADIO_ME_API = "https://www.missevan.com/sound/getsoundlike";

    /**
     * 获取相似歌曲
     *
     * @return
     */
    public CommonResult<NetMusicInfo> getSimilarSongs(NetMusicInfo netMusicInfo) {
        List<NetMusicInfo> res = new ArrayList<>();
        int t;

        String id = netMusicInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("sound_id", id);
        params.put("type", 15);
        String musicInfoBody = HttpRequest.get(SIMILAR_SONG_ME_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject musicInfoJson = JSONObject.parseObject(musicInfoBody);
        JSONArray songArray = musicInfoJson.getJSONObject("info").getJSONArray("sounds");
        t = songArray.size();
        for (int i = 0, len = songArray.size(); i < len; i++) {
            JSONObject songJson = songArray.getJSONObject(i);

            String songId = songJson.getString("id");
            String songName = songJson.getString("soundstr");
            String albumThumbUrl = TrackCover.first(songJson, "front_cover", "cover");

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.ME);
            musicInfo.setId(songId);
            musicInfo.setName(songName);
            musicInfo.setAlbumThumbUrl(albumThumbUrl);

            res.add(musicInfo);
        }

        return new CommonResult<>(res, t);
    }

    /**
     * 获取推荐电台
     *
     * @return
     */
    public CommonResult<NetRadioInfo> getRecRadios(NetMusicInfo musicInfo) {
        List<NetRadioInfo> res = new ArrayList<>();
        int t;

        String id = musicInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("sound_id", id);
        params.put("type", 15);
        String radioInfoBody = HttpRequest.get(SONG_REC_RADIO_ME_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject radioInfoJson = JSONObject.parseObject(radioInfoBody);
        JSONObject data = radioInfoJson.getJSONObject("info");
        JSONArray radioArray = data.getJSONArray("dramas");
        t = radioArray.size();
        for (int i = 0, len = radioArray.size(); i < len; i++) {
            JSONObject radioJson = radioArray.getJSONObject(i);

            String radioId = radioJson.getString("id");
            String radioName = radioJson.getString("name");
            String coverImgThumbUrl = radioJson.getString("front_cover");
            Long playCount = radioJson.getLong("view_count");

            NetRadioInfo radioInfo = new NetRadioInfo();
            radioInfo.setSource(NetResourceSource.ME);
            radioInfo.setId(radioId);
            radioInfo.setName(radioName);
            radioInfo.setPlayCount(playCount);
            radioInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            SdkTasks.loadImage(radioInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                radioInfo.setCoverImgThumb(coverImgThumb);
            });

            res.add(radioInfo);
        }

        return new CommonResult<>(res, t);
    }
}
