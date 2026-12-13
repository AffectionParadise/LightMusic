package net.doge.sdk.service.music.info.impl.musicinfo;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.infra.image.ImageConstants;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.service.music.info.impl.musicinfo.lyric.qq.QqLyricReq;
import net.doge.sdk.util.SdkUtil;

import java.awt.image.BufferedImage;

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
        JSONObject album = trackInfo.getJSONObject("album");

        if (!musicInfo.hasDuration()) musicInfo.setDuration(trackInfo.getDouble("interval"));
        if (!musicInfo.hasArtist()) musicInfo.setArtist(SdkUtil.parseArtist(trackInfo));
        if (!musicInfo.hasArtistId()) musicInfo.setArtistId(SdkUtil.parseArtistId(trackInfo));
        if (!musicInfo.hasAlbumName()) musicInfo.setAlbumName(album.getString("name"));
        if (!musicInfo.hasAlbumId()) musicInfo.setAlbumId(album.getString("mid"));
        if (!musicInfo.hasAlbumImage()) {
            SdkTasks.loadImage(() -> {
                // QQ 的歌曲专辑图片需要额外请求接口获得！
                BufferedImage albumImage = SdkUtil.getImageFromUrl(String.format(SdkCommon.SONG_IMG_QQ_API, album.getString("mid")));
                // 有的歌曲没有专辑，先找备份专辑图片，如果还没有就将歌手的图片作为封面
                if (albumImage == ImageConstants.DEFAULT_IMG)
                    albumImage = SdkUtil.getImageFromUrl(String.format(SdkCommon.SONG_IMG_QQ_API, album.getString("pmid")));
                if (albumImage == ImageConstants.DEFAULT_IMG)
                    albumImage = SdkUtil.getImageFromUrl(String.format(SdkCommon.ARTIST_IMG_QQ_API, SdkUtil.parseArtistId(trackInfo)));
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
        QqLyricReq.getInstance().fillLyric(musicInfo);
    }
}
