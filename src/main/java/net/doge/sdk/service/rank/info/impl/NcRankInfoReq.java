package net.doge.sdk.service.rank.info.impl;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.sdk.service.playlist.info.PlaylistInfoReq;

public class NcRankInfoReq {
    private static final class Holder {
        static final NcRankInfoReq INSTANCE = new NcRankInfoReq();
    }

    private NcRankInfoReq() {
    }

    public static NcRankInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据榜单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInRank(String id, int source, int page, int limit) {
        return PlaylistInfoReq.getInstance().getMusicInfoInPlaylist(id, source, page, limit);
    }
}
