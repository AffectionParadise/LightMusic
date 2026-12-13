package net.doge.sdk.service.music.info.impl.musicinfo;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.service.music.info.impl.musicinfo.lyric.qq.QqLyricReq;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;


public class QqMusicInfoReq {
    private static final class Holder {
        static final QqMusicInfoReq INSTANCE = new QqMusicInfoReq();
    }

    private QqMusicInfoReq() {
    }

    public static QqMusicInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 补充 NetMusicInfo 歌曲信息(包括 时长、专辑名称、封面图片、歌词)
     */
    public void fillMusicInfo(NetMusicInfo musicInfo) {
        String id = musicInfo.getId();
        String songBody = HttpRequest.post(SdkCommon.MAIN_QQ_API)
                .jsonBody(String.format("{\"songinfo\":{\"method\":\"get_song_detail_yqq\",\"module\":\"music.pf_song_detail_svr\",\"param\":{\"song_mid\":\"%s\"}}}", id))
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(songBody).getJSONObject("songinfo").getJSONObject("data");
        JSONObject trackInfo = data.getJSONObject("track_info");
        JSONObject album = SdkUtil.optionalObject(trackInfo, "album");

        if (!musicInfo.hasDuration()) {
            double duration = trackInfo.getDoubleValue("interval");
            musicInfo.setDuration(duration);
        }
        ArtistCredits credits = SdkUtil.parseArtists(trackInfo);
        musicInfo.mergeArtistCredits(credits);
        String albumName = album.getString("name");
        if (!musicInfo.hasAlbumName()) musicInfo.setAlbumName(albumName);
        String albumId = album.getString("mid");
        if (!musicInfo.hasAlbumId()) musicInfo.setAlbumId(albumId);
        String albumThumbUrl = TrackCover.qq(trackInfo, albumId);
        // 优先使用专辑原图，缺少专辑时再尝试备用专辑和歌手图片。
        String originalUrl = TrackCover.qqOriginal(albumId);
        String alternateUrl = TrackCover.qqOriginal(album.getString("pmid"));
        String artistId = credits.firstId();
        String artistUrl = artistId.isEmpty() ? null : String.format(SdkCommon.ARTIST_IMG_QQ_API, artistId);
        TrackCover.load(musicInfo, albumThumbUrl, originalUrl, alternateUrl, artistUrl);
    }

    /**
     * 为 NetMusicInfo 填充歌词字符串（包括原文、翻译、罗马音），没有的部分填充 ""
     */
    public void fillLyric(NetMusicInfo musicInfo) {
        if (musicInfo.isLyricIntegrated()) return;
        QqLyricReq.getInstance().fillLyric(musicInfo);
    }
}
