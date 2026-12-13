package net.doge.sdk.service.music.info;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.service.music.info.impl.musicinfo.*;

public class MusicInfoReq {
    private static final class Holder {
        static final MusicInfoReq INSTANCE = new MusicInfoReq();
    }

    private MusicInfoReq() {
    }

    public static MusicInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 补充 NetMusicInfo 歌曲时长
     */
    public void fillDuration(NetMusicInfo musicInfo) {
        int source = musicInfo.getSource();
        switch (source) {
            case NetResourceSource.MG:
                MgMusicInfoReq.getInstance().fillDuration(musicInfo);
                break;
        }
    }

    /**
     * 补充 NetMusicInfo 歌曲信息(包括 时长、专辑名称、封面图片、歌词)
     */
    public void fillMusicInfo(NetMusicInfo musicInfo) {
        // 歌曲信息是完整的
        if (musicInfo.isIntegrated()) return;
        int source = musicInfo.getSource();
        switch (source) {
            case NetResourceSource.NC:
                NcMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
            case NetResourceSource.KG:
                KgMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
            case NetResourceSource.QQ:
                QqMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
            case NetResourceSource.KW:
                KwMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
            case NetResourceSource.MG:
                MgMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
            case NetResourceSource.QI:
                QiMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
            case NetResourceSource.HF:
                HfMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
            case NetResourceSource.GG:
                GgMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
            case NetResourceSource.FS:
                FsMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
            case NetResourceSource.XM:
                XmMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
            case NetResourceSource.ME:
                MeMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
            case NetResourceSource.BI:
                BiMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
            case NetResourceSource.FA:
                FaMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
            case NetResourceSource.LZ:
                LzMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
            case NetResourceSource.QS:
                QsMusicInfoReq.getInstance().fillMusicInfo(musicInfo);
                break;
        }
    }

    /**
     * 为 NetMusicInfo 填充歌词字符串（包括原文、翻译、罗马音），没有的部分填充 ""
     */
    public void fillLyric(NetMusicInfo musicInfo) {
        // 歌词完整
        if (musicInfo.isLyricIntegrated()) return;
        int source = musicInfo.getSource();
        switch (source) {
            case NetResourceSource.NC:
                NcMusicInfoReq.getInstance().fillLyric(musicInfo);
                break;
            case NetResourceSource.KG:
                KgMusicInfoReq.getInstance().fillLyric(musicInfo);
                break;
            case NetResourceSource.QQ:
                QqMusicInfoReq.getInstance().fillLyric(musicInfo);
                break;
            case NetResourceSource.KW:
                KwMusicInfoReq.getInstance().fillLyric(musicInfo);
                break;
            case NetResourceSource.MG:
                MgMusicInfoReq.getInstance().fillLyric(musicInfo);
                break;
            case NetResourceSource.QI:
                QiMusicInfoReq.getInstance().fillLyric(musicInfo);
                break;
            case NetResourceSource.HF:
                HfMusicInfoReq.getInstance().fillLyric(musicInfo);
                break;
            case NetResourceSource.GG:
                GgMusicInfoReq.getInstance().fillLyric(musicInfo);
                break;
            case NetResourceSource.FS:
                FsMusicInfoReq.getInstance().fillLyric(musicInfo);
                break;
            case NetResourceSource.ME:
                MeMusicInfoReq.getInstance().fillLyric(musicInfo);
                break;
            case NetResourceSource.BI:
                BiMusicInfoReq.getInstance().fillLyric(musicInfo);
                break;
            case NetResourceSource.FA:
                FaMusicInfoReq.getInstance().fillLyric(musicInfo);
                break;
            case NetResourceSource.LZ:
                LzMusicInfoReq.getInstance().fillLyric(musicInfo);
                break;
            case NetResourceSource.QS:
                QsMusicInfoReq.getInstance().fillLyric(musicInfo);
                break;
            default:
                musicInfo.setLyric("");
                musicInfo.setTrans("");
                musicInfo.setRoma("");
                break;
        }
    }
}
