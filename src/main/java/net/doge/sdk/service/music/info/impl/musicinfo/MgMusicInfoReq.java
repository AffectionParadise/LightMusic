package net.doge.sdk.service.music.info.impl.musicinfo;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.service.music.info.impl.musicinfo.lyric.mg.MgLyricReq;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.media.DurationUtil;

import java.util.HashMap;
import java.util.Map;

public class MgMusicInfoReq {
    private static final class Holder {
        static final MgMusicInfoReq INSTANCE = new MgMusicInfoReq();
    }

    private MgMusicInfoReq() {
    }

    public static MgMusicInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲信息 API (咪咕) (下面那个接口能获取无版权音乐的信息)
//    private final String SONG_DETAIL_MG_API = "https://music.migu.cn/v3/api/music/audioPlayer/songs?copyrightId=%s";
    private final String SONG_DETAIL_MG_API = "https://c.musicapp.migu.cn/MIGUM2.0/v1.0/content/resourceinfo.do";

    /**
     * 补充 NetMusicInfo 歌曲时长
     */
    public void fillDuration(NetMusicInfo musicInfo) {
        String songId = musicInfo.getId();
        String songBody = buildSongDetailRequest(songId)
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(songBody).getJSONArray("resource").getJSONObject(0);
        if (!musicInfo.hasDuration()) {
            double duration = DurationUtil.toSeconds(data.getString("length"));
            musicInfo.setDuration(duration);
        }
    }

    /**
     * 补充 NetMusicInfo 歌曲信息(包括 时长、专辑名称、封面图片、歌词)
     */
    public void fillMusicInfo(NetMusicInfo musicInfo) {
        String id = musicInfo.getId();
        String songBody = buildSongDetailRequest(id)
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(songBody).getJSONArray("resource").getJSONObject(0);

        ArtistCredits credits = SdkUtil.parseArtists(data);
        musicInfo.mergeArtistCredits(credits);
        String albumName = data.getString("album");
        if (!musicInfo.hasAlbumName()) musicInfo.setAlbumName(albumName);
        String albumId = data.getString("albumId");
        if (!musicInfo.hasAlbumId()) musicInfo.setAlbumId(albumId);
        if (!musicInfo.hasDuration()) {
            double duration = DurationUtil.toSeconds(data.getString("length"));
            musicInfo.setDuration(duration);
        }
        String albumThumbUrl = TrackCover.migu(data);
        TrackCover.load(musicInfo, albumThumbUrl);
    }

    /**
     * 为 NetMusicInfo 填充歌词字符串（包括原文、翻译、罗马音），没有的部分填充 ""
     */
    public void fillLyric(NetMusicInfo musicInfo) {
        if (musicInfo.isLyricIntegrated()) return;
        MgLyricReq.getInstance().fillLyric(musicInfo);
    }

    private HttpRequest buildSongDetailRequest(String songId) {
        Map<String, Object> params = new HashMap<>();
        params.put("copyrightId", songId);
        params.put("resourceType", 2);
        return HttpRequest.get(SONG_DETAIL_MG_API)
                .queryParams(params);
    }
}
