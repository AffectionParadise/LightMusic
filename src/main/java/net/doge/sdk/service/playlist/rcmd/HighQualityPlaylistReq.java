package net.doge.sdk.service.playlist.rcmd;

import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagTable;
import net.doge.sdk.common.concurrent.MultiCommonResultCallableExecutor;
import net.doge.sdk.service.playlist.rcmd.impl.highqualityplaylist.*;

public class HighQualityPlaylistReq {
    private static final class Holder {
        static final HighQualityPlaylistReq INSTANCE = new HighQualityPlaylistReq();
    }

    private HighQualityPlaylistReq() {
    }

    public static HighQualityPlaylistReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 获取精品歌单 + 网友精选碟，分页
     */
    public CommonResult<NetPlaylistInfo> getHighQualityPlaylists(int src, String tag, int page, int limit) {
        MultiCommonResultCallableExecutor<NetPlaylistInfo> executor = new MultiCommonResultCallableExecutor<>();
        boolean defaultTag = TagTable.isDefault(tag);
        if (src == NetResourceSource.NC || src == NetResourceSource.ALL) {
            NcHighQualityPlaylistReq ncHighQualityPlaylistReq = NcHighQualityPlaylistReq.getInstance();
            executor.submit(() -> ncHighQualityPlaylistReq.getHighQualityPlaylists(tag, page, limit));
            executor.submit(() -> ncHighQualityPlaylistReq.getHotPickedPlaylists(tag, page, limit));
            executor.submit(() -> ncHighQualityPlaylistReq.getNewPickedPlaylists(tag, page, limit));
        }
        if (src == NetResourceSource.KG || src == NetResourceSource.ALL) {
            KgHighQualityPlaylistReq kgHighQualityPlaylistReq = KgHighQualityPlaylistReq.getInstance();
            executor.submit(() -> kgHighQualityPlaylistReq.getTopPlaylists(tag, page, limit));
            executor.submit(() -> kgHighQualityPlaylistReq.getTagPlaylists(tag, page, limit));
            executor.submit(() -> kgHighQualityPlaylistReq.getHotCollectedTagPlaylists(tag, page, limit));
            executor.submit(() -> kgHighQualityPlaylistReq.getUpTagPlaylists(tag, page, limit));
            if (defaultTag) executor.submit(() -> kgHighQualityPlaylistReq.getHotPlaylists(page, limit));
//            executor.submit(() -> kgHighQualityPlaylistReq.getIpPlaylists(page, limit));
        }
        if (src == NetResourceSource.QQ || src == NetResourceSource.ALL) {
            executor.submit(() -> QqHighQualityPlaylistReq.getInstance().getCatPlaylists(tag, page, limit));
        }
        if (src == NetResourceSource.KW || src == NetResourceSource.ALL) {
            KwHighQualityPlaylistReq kwHighQualityPlaylistReq = KwHighQualityPlaylistReq.getInstance();
            if (defaultTag) executor.submit(() -> kwHighQualityPlaylistReq.getHotPlaylists(page, limit));
            if (defaultTag) executor.submit(() -> kwHighQualityPlaylistReq.getDefaultPlaylists(page, limit));
            executor.submit(() -> kwHighQualityPlaylistReq.getCatPlaylists(tag, page, limit));
        }
        if (src == NetResourceSource.MG || src == NetResourceSource.ALL) {
            MgHighQualityPlaylistReq mgHighQualityPlaylistReq = MgHighQualityPlaylistReq.getInstance();
            if (defaultTag) executor.submit(() -> mgHighQualityPlaylistReq.getRecHotPlaylists(page, limit));
//            if (defaultTag) executor.submit(() -> mgHighQualityPlaylistReq.getRecommendPlaylists(page, limit));
            executor.submit(() -> mgHighQualityPlaylistReq.getCatPlaylists(tag, page));
        }
        if (src == NetResourceSource.QI || src == NetResourceSource.ALL) {
            executor.submit(() -> QiHighQualityPlaylistReq.getInstance().getCatPlaylists(tag, page, limit));
        }
        if (src == NetResourceSource.ME || src == NetResourceSource.ALL) {
            MeHighQualityPlaylistReq meHighQualityPlaylistReq = MeHighQualityPlaylistReq.getInstance();
            executor.submit(() -> meHighQualityPlaylistReq.getCatPlaylists(tag, page, limit));
            executor.submit(() -> meHighQualityPlaylistReq.getExpPlaylists(tag, page, limit));
        }
        if (src == NetResourceSource.FS || src == NetResourceSource.ALL) {
            executor.submit(() -> FsHighQualityPlaylistReq.getInstance().getHotPlaylists(tag, page, limit));
        }
        return executor.getResult();
    }
}
