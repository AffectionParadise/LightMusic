package net.doge.sdk.service.music.rcmd;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagTable;
import net.doge.sdk.common.concurrent.MultiCommonResultCallableExecutor;
import net.doge.sdk.service.music.rcmd.impl.newmusic.*;

public class NewMusicReq {
    private static final class Holder {
        static final NewMusicReq INSTANCE = new NewMusicReq();
    }

    private NewMusicReq() {
    }

    public static NewMusicReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 获取推荐歌曲 + 新歌速递
     */
    public CommonResult<NetMusicInfo> getNewMusic(int src, String tag, int page, int limit) {
        MultiCommonResultCallableExecutor<NetMusicInfo> executor = new MultiCommonResultCallableExecutor<>();
        boolean defaultTag = TagTable.isDefault(tag);
        if (src == NetResourceSource.NC || src == NetResourceSource.ALL) {
            NcNewMusicReq ncNewMusicReq = NcNewMusicReq.getInstance();
            if (defaultTag) executor.submit(() -> ncNewMusicReq.getRecommendNewSong(page, limit));
            executor.submit(() -> ncNewMusicReq.getFastNewSong(tag, page, limit));
            if (!defaultTag) executor.submit(() -> ncNewMusicReq.getStyleNewSong(tag, page, limit));
        }
        if (src == NetResourceSource.KG || src == NetResourceSource.ALL) {
            KgNewMusicReq kgNewMusicReq = KgNewMusicReq.getInstance();
            if (defaultTag) {
                executor.submit(() -> kgNewMusicReq.getEverydaySong(page, limit));
                executor.submit(() -> kgNewMusicReq.getHomeDiscoverSong(page, limit));
            }
            executor.submit(() -> kgNewMusicReq.getRecommendNewSong(tag, page, limit));
            executor.submit(() -> kgNewMusicReq.getStyleSong(tag, page, limit));
            executor.submit(() -> kgNewMusicReq.getThemePlaylistSong(tag, page, limit));
        }
        if (src == NetResourceSource.QQ || src == NetResourceSource.ALL) {
            executor.submit(() -> QqNewMusicReq.getInstance().getRecommendNewSong(tag, page, limit));
        }
        if (src == NetResourceSource.KW || src == NetResourceSource.ALL) {
            if (defaultTag) executor.submit(() -> KwNewMusicReq.getInstance().getRecommendNewSong(page, limit));
        }
        if (src == NetResourceSource.MG || src == NetResourceSource.ALL) {
            if (defaultTag) executor.submit(() -> MgNewMusicReq.getInstance().getRecommendNewSong(page, limit));
        }
        if (src == NetResourceSource.QI || src == NetResourceSource.ALL) {
            if (defaultTag) executor.submit(() -> QiNewMusicReq.getInstance().getRecommendNewSong(page, limit));
        }
        if (src == NetResourceSource.HF || src == NetResourceSource.ALL) {
            executor.submit(() -> HfNewMusicReq.getInstance().getRecommendNewSong(tag, page, limit));
        }
        if (src == NetResourceSource.GG || src == NetResourceSource.ALL) {
            executor.submit(() -> GgNewMusicReq.getInstance().getRecommendNewSong(tag, page, limit));
        }
        if (src == NetResourceSource.FS || src == NetResourceSource.ALL) {
            FsNewMusicReq fsNewMusicReq = FsNewMusicReq.getInstance();
            executor.submit(() -> fsNewMusicReq.getLatestYcSong(tag, page, limit));
            executor.submit(() -> fsNewMusicReq.getWebsiteRecYcSong(tag, page, limit));
            executor.submit(() -> fsNewMusicReq.getCandiRecYcSong(tag, page, limit));
            executor.submit(() -> fsNewMusicReq.getLatestFcSong(tag, page, limit));
            executor.submit(() -> fsNewMusicReq.getWebsiteRecFcSong(tag, page, limit));
            executor.submit(() -> fsNewMusicReq.getCandiRecFcSong(tag, page, limit));
            if (defaultTag) executor.submit(() -> fsNewMusicReq.getAllBzSong(page, limit));
        }
        return executor.getResult();
    }
}
