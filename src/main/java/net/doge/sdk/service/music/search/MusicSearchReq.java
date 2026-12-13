package net.doge.sdk.service.music.search;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.search.MusicSearchType;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagTable;
import net.doge.sdk.common.concurrent.MultiCommonResultCallableExecutor;
import net.doge.sdk.service.music.search.impl.musicsearch.*;

public class MusicSearchReq {
    private static final class Holder {
        static final MusicSearchReq INSTANCE = new MusicSearchReq();
    }

    private MusicSearchReq() {
    }

    public static MusicSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据关键词获取歌曲
     */
    public CommonResult<NetMusicInfo> searchMusic(int src, int type, String subType, String keyword, int page, int limit) {
        MultiCommonResultCallableExecutor<NetMusicInfo> executor = MultiCommonResultCallableExecutor.search(src == NetResourceSource.ALL);
        boolean defaultTag = TagTable.isDefault(subType);
        switch (type) {
            // 歌词
            case MusicSearchType.LYRIC:
                if (src == NetResourceSource.NC || src == NetResourceSource.ALL)
                    executor.submit(() -> NcMusicSearchReq.getInstance().searchMusicByLyric(keyword, page, limit));
                if (src == NetResourceSource.KG || src == NetResourceSource.ALL)
                    executor.submit(() -> KgMusicSearchReq.getInstance().searchMusicByLyric(keyword, page, limit));
                if (src == NetResourceSource.QQ || src == NetResourceSource.ALL)
                    executor.submit(() -> QqMusicSearchReq.getInstance().searchMusicByLyric(keyword, page, limit));
                if (src == NetResourceSource.MG || src == NetResourceSource.ALL)
                    executor.submit(() -> MgMusicSearchReq.getInstance().searchMusicByLyric(keyword, page, limit));
                break;
            // 节目
            case MusicSearchType.PROGRAM:
                if (defaultTag) {
                    if (src == NetResourceSource.NC || src == NetResourceSource.ALL)
                        executor.submit(() -> NcMusicSearchReq.getInstance().searchVoice(keyword, page, limit));
                    if (src == NetResourceSource.XM || src == NetResourceSource.ALL)
                        executor.submit(() -> XmMusicSearchReq.getInstance().searchProgram(keyword, page, limit));
                }
                if (src == NetResourceSource.ME || src == NetResourceSource.ALL)
                    executor.submit(() -> MeMusicSearchReq.getInstance().searchProgram(subType, keyword, page, limit));
                break;
            // 常规
            case MusicSearchType.NORMAL:
            default:
                if (src == NetResourceSource.NC || src == NetResourceSource.ALL)
                    executor.submit(() -> NcMusicSearchReq.getInstance().searchMusic(keyword, page, limit));
                if (src == NetResourceSource.KG || src == NetResourceSource.ALL)
                    executor.submit(() -> KgMusicSearchReq.getInstance().searchMusic(keyword, page, limit));
                if (src == NetResourceSource.QQ || src == NetResourceSource.ALL)
                    executor.submit(() -> QqMusicSearchReq.getInstance().searchMusic(keyword, page, limit));
                if (src == NetResourceSource.KW || src == NetResourceSource.ALL)
                    executor.submit(() -> KwMusicSearchReq.getInstance().searchMusic(keyword, page, limit));
                if (src == NetResourceSource.MG || src == NetResourceSource.ALL)
                    executor.submit(() -> MgMusicSearchReq.getInstance().searchMusic(keyword, page, limit));
                if (src == NetResourceSource.QI || src == NetResourceSource.ALL)
                    executor.submit(() -> QiMusicSearchReq.getInstance().searchMusic(keyword, page, limit));
                if (src == NetResourceSource.HF || src == NetResourceSource.ALL)
                    executor.submit(() -> HfMusicSearchReq.getInstance().searchMusic(keyword, page, limit));
                if (src == NetResourceSource.GG || src == NetResourceSource.ALL)
                    executor.submit(() -> GgMusicSearchReq.getInstance().searchMusic(keyword, page, limit));
                if (src == NetResourceSource.FS || src == NetResourceSource.ALL)
                    executor.submit(() -> FsMusicSearchReq.getInstance().searchMusic(keyword, page, limit));
                if (src == NetResourceSource.QS || src == NetResourceSource.ALL)
                    executor.submit(() -> QsMusicSearchReq.getInstance().searchMusic(keyword, page, limit));
        }
        return executor.getResult();
    }
}
