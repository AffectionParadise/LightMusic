package net.doge.sdk.service.music.info.impl.musicinfo;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.constant.Method;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;
import net.doge.sdk.service.music.info.impl.musicinfo.lyric.nc.NcLyricReq;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.Map;

public class NcMusicInfoReq {
    private static final class Holder {
        static final NcMusicInfoReq INSTANCE = new NcMusicInfoReq();
    }

    private NcMusicInfoReq() {
    }

    public static NcMusicInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲信息 API (网易云)
    private final String SONG_DETAIL_NC_API = "https://music.163.com/api/v3/song/detail";
    // 节目信息 API (网易云)
    private final String PROGRAM_DETAIL_NC_API = "https://music.163.com/api/dj/program/detail";

    /**
     * 补充 NetMusicInfo 歌曲信息(包括 时长、专辑名称、封面图片、歌词)
     */
    public void fillMusicInfo(NetMusicInfo musicInfo) {
        String id = musicInfo.getId();
        boolean isProgram = musicInfo.isProgram();
        if (isProgram) {
            Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
            String songBody = SdkCommon.ncRequest(Method.POST, PROGRAM_DETAIL_NC_API, String.format("{\"id\":\"%s\"}", musicInfo.getProgramId()), options)
                    .executeAsStr();
            JSONObject songJson = JSONObject.parseObject(songBody).getJSONObject("program");
            JSONObject dj = songJson.getJSONObject("dj");

            if (!musicInfo.hasDuration()) musicInfo.setDuration(songJson.getDouble("duration") / 1000);
            if (!musicInfo.hasArtist()) musicInfo.setArtist(dj.getString("nickname"));
            if (!musicInfo.hasArtistId()) musicInfo.setArtistId(dj.getString("userId"));
            if (!musicInfo.hasAlbumName())
                musicInfo.setAlbumName(songJson.getJSONObject("radio").getString("name"));
            if (!musicInfo.hasAlbumId()) musicInfo.setAlbumId(songJson.getJSONObject("radio").getString("id"));
            if (!musicInfo.hasAlbumImage()) {
                SdkTasks.loadImage(() -> {
                    BufferedImage albumImage = SdkUtil.getImageFromUrl(songJson.getString("coverUrl"));
                    musicInfo.cacheAlbumImage(albumImage);
                    musicInfo.callback();
                });
            }
        } else {
            Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
            String songBody = SdkCommon.ncRequest(Method.POST, SONG_DETAIL_NC_API, String.format("{\"c\":\"[{'id':'%s'}]\"}", id), options)
                    .executeAsStr();
            JSONArray array = JSONObject.parseObject(songBody).getJSONArray("songs");
            if (JsonUtil.isEmpty(array)) return;
            JSONObject songJson = array.getJSONObject(0);
            JSONObject albumJson = songJson.getJSONObject("al");

            if (!musicInfo.hasDuration()) musicInfo.setDuration(songJson.getDouble("dt") / 1000);
            if (!musicInfo.hasArtist()) musicInfo.setArtist(SdkUtil.parseArtist(songJson));
            if (!musicInfo.hasArtistId()) musicInfo.setArtistId(SdkUtil.parseArtistId(songJson));
            if (!musicInfo.hasAlbumName()) musicInfo.setAlbumName(albumJson.getString("name"));
            if (!musicInfo.hasAlbumId()) musicInfo.setAlbumId(albumJson.getString("id"));
            if (!musicInfo.hasAlbumImage()) {
                SdkTasks.loadImage(() -> {
                    BufferedImage albumImage = SdkUtil.getImageFromUrl(albumJson.getString("picUrl"));
                    musicInfo.cacheAlbumImage(albumImage);
                    musicInfo.callback();
                });
            }
        }
    }

    /**
     * 为 NetMusicInfo 填充歌词字符串（包括原文、翻译、罗马音），没有的部分填充 ""
     */
    public void fillLyric(NetMusicInfo musicInfo) {
        if (musicInfo.isLyricIntegrated()) return;
        NcLyricReq.getInstance().fillLyric(musicInfo);
    }
}
