package net.doge.sdk.service.music.info.impl.musicinfo;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.sdk.service.music.GgPage;
import net.doge.sdk.service.music.info.impl.musicurl.GgPlayer;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.text.StringUtil;
import org.jsoup.nodes.Document;

public class GgMusicInfoReq {
    private static final class Holder {
        static final GgMusicInfoReq INSTANCE = new GgMusicInfoReq();
    }

    private GgMusicInfoReq() {
    }

    public static GgMusicInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌名和歌手以播放器的元数据为准，发帖用户不是歌手。
    public void fillMusicInfo(NetMusicInfo musicInfo) {
        Document doc = GgPage.detail(musicInfo.getId());
        GgPlayer player = GgPlayer.resolve(doc);
        String name = player.name();
        String artist = player.artist();
        String albumThumbUrl = player.albumThumbUrl();
        if (StringUtil.isEmpty(name) || StringUtil.isEmpty(artist)) {
            NetMusicInfo headline = GgPage.headline(doc, musicInfo.getId());
            if (headline != null) {
                if (StringUtil.isEmpty(name)) name = headline.getName();
                if (StringUtil.isEmpty(artist)) artist = headline.getArtist();
            }
        }

        if (StringUtil.notEmpty(name)) musicInfo.setName(name);
        if (StringUtil.notEmpty(artist)) musicInfo.setArtist(artist);
        TrackCover.load(musicInfo, albumThumbUrl, TrackCover.original(albumThumbUrl));
    }

    // 歌词来自首帖，与歌曲能否解析出试听地址无关。
    public void fillLyric(NetMusicInfo musicInfo) {
        if (musicInfo.isLyricIntegrated()) return;
        Document doc = GgPage.detail(musicInfo.getId());
        String lyric = GgPage.lyrics(doc);

        musicInfo.setLyric(lyric);
        musicInfo.setTrans("");
        musicInfo.setRoma("");
    }
}
