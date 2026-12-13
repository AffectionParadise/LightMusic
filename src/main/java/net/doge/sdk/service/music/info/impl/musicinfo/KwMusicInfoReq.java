package net.doge.sdk.service.music.info.impl.musicinfo;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpResponse;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.service.music.info.impl.musicinfo.lyric.kw.KwLyricReq;
import net.doge.sdk.util.SdkUtil;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

public class KwMusicInfoReq {
    private static final class Holder {
        static final KwMusicInfoReq INSTANCE = new KwMusicInfoReq();
    }

    private KwMusicInfoReq() {
    }

    public static KwMusicInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲信息 API (酷我)
    private final String SONG_DETAIL_KW_API = "https://kuwo.cn/api/www/music/musicInfo";

    /**
     * 补充 NetMusicInfo 歌曲信息(包括 时长、专辑名称、封面图片、歌词)
     */
    public void fillMusicInfo(NetMusicInfo musicInfo) {
        String id = musicInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("mid", id);
        params.put("httpsStatus", 1);
        HttpResponse resp = SdkCommon.kwRequest(SONG_DETAIL_KW_API)
                .queryParams(params)
                .execute();
        if (!resp.isSuccessful()) return;
        String songBody = resp.body();
        JSONObject data = JSONObject.parseObject(songBody).getJSONObject("data");

        if (!musicInfo.hasDuration()) musicInfo.setDuration(data.getDouble("duration"));
        if (!musicInfo.hasArtist()) musicInfo.setArtist(data.getString("artist").replace("&", "、"));
        if (!musicInfo.hasArtistId()) musicInfo.setArtistId(data.getString("artistid"));
        if (!musicInfo.hasAlbumName()) musicInfo.setAlbumName(data.getString("album"));
        if (!musicInfo.hasAlbumId()) musicInfo.setAlbumId(data.getString("albumid"));
        if (!musicInfo.hasAlbumImage()) {
            SdkTasks.loadImage(() -> {
                BufferedImage albumImage = SdkUtil.getImageFromUrl(data.getString("pic"));
                musicInfo.cacheAlbumImage(albumImage);
                musicInfo.callback();
            });
        }
    }

    /**
     * 为 NetMusicInfo 填充歌词字符串（包括原文、翻译、罗马音），没有的部分填充 ""
     */
    public void fillLyric(NetMusicInfo musicInfo) {
        if (musicInfo.isLyricIntegrated()) return;
        KwLyricReq.getInstance().fillLyric(musicInfo);
    }
}
