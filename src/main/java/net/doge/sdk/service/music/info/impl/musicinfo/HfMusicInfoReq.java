package net.doge.sdk.service.music.info.impl.musicinfo;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.log.LogUtil;
import net.doge.sdk.service.hf.HfPages;
import net.doge.sdk.service.hf.HfSong;
import net.doge.sdk.service.music.info.MusicInfoReq;
import net.doge.sdk.service.music.info.impl.musicurl.EmbeddedTrack;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.text.StringUtil;
import org.jsoup.nodes.Document;

import java.util.concurrent.CancellationException;

public class HfMusicInfoReq {
    private static final class Holder {
        static final HfMusicInfoReq INSTANCE = new HfMusicInfoReq();
    }

    private HfMusicInfoReq() {
    }

    public static HfMusicInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 只补充同一首曲目的文字、时长和封面，不把外部平台的歌手或专辑编号写入 HF。
    public void fillMusicInfo(NetMusicInfo musicInfo) {
        Document doc = HfPages.detail(musicInfo.getId());
        HfSong song = new HfSong(doc);
        NetMusicInfo track = EmbeddedTrack.find(doc);
        String cover = null;
        if (track != null && (!musicInfo.hasDuration() || !musicInfo.hasAlbumName())) {
            try {
                if (track.getSource() == NetResourceSource.KW) cover = KwMusicInfoReq.getInstance().fillMetadata(track);
                else NcMusicInfoReq.getInstance().fillMusicInfo(track);
            } catch (CancellationException cancelled) {
                throw cancelled;
            } catch (RuntimeException e) {
                // 上游元数据缺失不应阻断本页播放。
                LogUtil.info(e);
            }
        }
        String name = song.name;
        String artist = song.artist;
        String artistId = song.artistId;
        String albumThumbUrl = song.albumThumbUrl;
        if (track != null) {
            double duration = track.getDuration();
            String albumName = track.getAlbumName();
            if (!musicInfo.hasDuration() && duration > 0) musicInfo.setDuration(duration);
            if (!musicInfo.hasAlbumName() && track.hasAlbumName()) musicInfo.setAlbumName(albumName);
            if (albumThumbUrl == null) albumThumbUrl = cover != null ? cover : track.getAlbumThumbUrl();
        }
        if (!musicInfo.hasName() && StringUtil.notEmpty(name)) musicInfo.setName(name);
        if (StringUtil.notEmpty(artist)) {
            if (!musicInfo.hasArtist()) musicInfo.setArtist(artist);
            if (artist.equals(musicInfo.getArtist()) && StringUtil.notEmpty(artistId)) musicInfo.setArtistId(artistId);
        }
        TrackCover.load(musicInfo, albumThumbUrl, TrackCover.original(albumThumbUrl));
    }

    // 优先沿用嵌入曲目的时间轴，原平台未提供歌词时再读取 HF 正文。
    public void fillLyric(NetMusicInfo musicInfo) {
        if (musicInfo.isLyricIntegrated()) return;
        Document doc = HfPages.detail(musicInfo.getId());
        NetMusicInfo track = EmbeddedTrack.find(doc);
        if (track != null) {
            try {
                MusicInfoReq.getInstance().fillLyric(track);
            } catch (CancellationException cancelled) {
                throw cancelled;
            } catch (RuntimeException e) {
                LogUtil.info(e);
            }
        }
        boolean available = track != null && track.hasLyric();
        String lyric = available ? track.getLyric() : HfSong.lyrics(doc);
        String trans = available && track.hasTrans() ? track.getTrans() : "";
        String roma = available && track.hasRoma() ? track.getRoma() : "";

        musicInfo.setLyric(lyric);
        musicInfo.setTrans(trans);
        musicInfo.setRoma(roma);
    }
}
