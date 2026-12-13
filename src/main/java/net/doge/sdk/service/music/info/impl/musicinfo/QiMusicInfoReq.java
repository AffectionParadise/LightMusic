package net.doge.sdk.service.music.info.impl.musicinfo;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.text.StringUtil;

import java.util.Map;
import java.util.TreeMap;

public class QiMusicInfoReq {
    private static final class Holder {
        static final QiMusicInfoReq INSTANCE = new QiMusicInfoReq();
    }

    private QiMusicInfoReq() {
    }

    public static QiMusicInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲信息 API (千千)
    private final String SONG_DETAIL_QI_API = "https://music.91q.com/v1/song/info";
    // 歌曲 URL 获取 API (千千)
    private final String SONG_URL_QI_API = "https://music.91q.com/v1/song/tracklink";

    /**
     * 补充 NetMusicInfo 歌曲信息(包括 时长、专辑名称、封面图片、歌词)
     */
    public void fillMusicInfo(NetMusicInfo musicInfo) {
        String id = musicInfo.getId();
        Map<String, Object> params = new TreeMap<>();
        params.put("TSID", id);
        String songBody = SdkCommon.qiRequest(SONG_DETAIL_QI_API, params)
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(songBody).getJSONArray("data").getJSONObject(0);

        ArtistCredits credits = SdkUtil.parseArtists(data);
        musicInfo.mergeArtistCredits(credits);
        String albumName = data.getString("albumTitle");
        if (!musicInfo.hasAlbumName()) musicInfo.setAlbumName(albumName);
        String albumId = data.getString("albumAssetCode");
        if (!musicInfo.hasAlbumId()) musicInfo.setAlbumId(albumId);
        if (!musicInfo.hasDuration()) {
            double duration = data.getDoubleValue("duration");
            musicInfo.setDuration(duration);
        }
        String albumThumbUrl = TrackCover.first(data, "pic", "albumPic");
        TrackCover.load(musicInfo, albumThumbUrl);
    }

    /**
     * 为 NetMusicInfo 填充歌词字符串（包括原文、翻译、罗马音），没有的部分填充 ""
     */
    public void fillLyric(NetMusicInfo musicInfo) {
        if (musicInfo.isLyricIntegrated()) return;
        String id = musicInfo.getId();
        Map<String, Object> params = new TreeMap<>();
        params.put("TSID", id);
        String playUrlBody = SdkCommon.qiRequest(SONG_URL_QI_API, params)
                .executeAsStr();
        JSONObject urlJson = JSONObject.parseObject(playUrlBody);
        String lyricUrl = urlJson.getJSONObject("data").getString("lyric");
        String lyrics = StringUtil.notEmpty(lyricUrl) ? HttpRequest.get(lyricUrl).executeAsStr() : "";
        musicInfo.setLyric(lyrics);
        musicInfo.setTrans("");
        musicInfo.setRoma("");
    }
}
