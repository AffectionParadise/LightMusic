package net.doge.sdk.service.music.info.impl.musicinfo;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.service.music.info.impl.musicinfo.lyric.kw.KwLyricReq;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;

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
        String albumThumbUrl = fillMetadata(musicInfo);
        TrackCover.load(musicInfo, albumThumbUrl);
    }

    // 嵌入播放器只需要元数据，避免为临时曲目重复下载封面。
    String fillMetadata(NetMusicInfo musicInfo) {
        String id = musicInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("mid", id);
        params.put("httpsStatus", 1);
        String songBody = SdkCommon.kwRequest(SONG_DETAIL_KW_API)
                .queryParams(params)
                .executeAsStrIfSuccessful();
        if (songBody == null) return null;
        JSONObject response = JSONObject.parseObject(songBody);
        JSONObject data = response == null ? null : response.getJSONObject("data");
        if (data == null) return null;

        if (!musicInfo.hasDuration()) {
            double duration = data.getDoubleValue("duration");
            musicInfo.setDuration(duration);
        }
        musicInfo.mergeArtistCredits(SdkUtil.parseArtists(data));
        String albumName = data.getString("album");
        if (!musicInfo.hasAlbumName()) musicInfo.setAlbumName(albumName);
        String albumId = data.getString("albumid");
        if (!musicInfo.hasAlbumId()) musicInfo.setAlbumId(albumId);
        return TrackCover.kuwo(data);
    }

    /**
     * 为 NetMusicInfo 填充歌词字符串（包括原文、翻译、罗马音），没有的部分填充 ""
     */
    public void fillLyric(NetMusicInfo musicInfo) {
        if (musicInfo.isLyricIntegrated()) return;
        KwLyricReq.getInstance().fillLyric(musicInfo);
    }
}
